"""Local inference service for the five IdentifyController task types."""
import hashlib
import io
import json
import logging
import math
import os
from functools import lru_cache
from pathlib import Path
from wsgiref.simple_server import make_server


class InputError(Exception):
    pass


def image_from(data):
    from PIL import Image, ImageOps
    image = Image.open(data)
    if image.width * image.height > 32_000_000:
        raise InputError("图片像素过多，请缩小后重试")
    return ImageOps.exif_transpose(image).convert("RGB")


@lru_cache(maxsize=1)
def bioclip():
    import open_clip
    directory = os.environ.get("SENZHI_BIOCLIP_DIR")
    name = "local-dir:" + directory if directory else "hf-hub:imageomics/bioclip"
    model, _, transform = open_clip.create_model_and_transforms(name)
    return model.eval(), transform, open_clip.get_tokenizer(name)


def ranked(names, probabilities):
    # The final prompt describes background. Scores are relative to these prompts.
    ids = list(names)
    order = probabilities.argsort(descending=True).tolist()
    if order[0] == len(ids):
        return [{"annotation": {"message": "未找到合适的库内候选"}}]
    return [{"speciesId": int(ids[i]), "score": float(probabilities[i])}
            for i in order[:3] if i != len(ids) and probabilities[i] > probabilities[-1]]


@lru_cache(maxsize=1)
def subject_labels():
    model, _, tokenize = bioclip()
    groups = [
        ["a bird", "a mammal", "a reptile", "an amphibian", "a fish", "an insect", "a spider", "an animal"],
        ["a plant", "a tree", "a flower", "a leaf", "a fruit", "grass", "a fern", "moss"],
        ["background scenery", "a landscape", "a building", "an inanimate object"],
    ]
    return [model.encode_text(tokenize(["a photo of " + label for label in group]), normalize=True)
            for group in groups]


def media_directory():
    root = Path(__file__).resolve().parent.parent
    source = root / "src/main/resources/static/media"
    return source if source.is_dir() else root / "classes/static/media"


@lru_cache(maxsize=1)
def reference_catalog():
    return json.loads((media_directory() / "reference-images.json").read_text(encoding="utf8"))


def catalog_name(name):
    return {"Streptopelia chinensis": "Spilopelia chinensis"}.get(name, name)


@lru_cache(maxsize=256)
def image_vector(filename):
    model, transform, _ = bioclip()
    with (media_directory() / "reference-library" / filename).open("rb") as stream:
        pixels = transform(image_from(stream)).unsqueeze(0)
    return model.encode_image(pixels, normalize=True)


def reference_similarities(query):
    import torch
    catalog = reference_catalog()

    def best(photos):
        vectors = torch.cat([image_vector(photo) for photo in photos])
        return (query @ vectors.T).max()

    species = {category: {name: best(photos) for name, photos in entries.items() if photos}
               for category, entries in catalog["species"].items()}
    return species, best(catalog["scenes"])


@lru_cache(maxsize=16)
def species_prompts(names):
    model, _, tokenize = bioclip()
    return model.encode_text(tokenize(["a photo of " + name for name in names]), normalize=True)


def classify_photo(data, names, task):
    import torch
    image = image_from(data)
    model, transform, _ = bioclip()
    selected = "PLANT" if task == "/PLANT" else "ANIMAL"
    other = "ANIMAL" if selected == "PLANT" else "PLANT"
    with torch.inference_mode():
        query = model.encode_image(transform(image).unsqueeze(0), normalize=True)
        scale = model.logit_scale.exp()
        references, scene = reference_similarities(query)
        best = {category: max(scores.values(), default=-1.0) for category, scores in references.items()}
        winner = max(best, key=best.get)
        if scene >= 0.55 and scene - best[winner] >= 0.06:
            return "BioCLIP", [{"annotation": {"message": "照片以背景为主，未找到合适的库内候选"}}]
        # Compare image-to-image cosine scores only with other image scores.
        clear_reference = best[winner] >= 0.55 and best[winner] - max(min(best.values()), scene) >= 0.06
        if clear_reference:
            switch = winner != selected
        else:
            animal, plant, background = [(query @ group.T).max() for group in subject_labels()]
            category_scores = {"ANIMAL": animal, "PLANT": plant}
            for category in category_scores:
                labels = set(references[category])
                if category == selected:
                    labels.update(names.values())
                if labels:
                    specific = (query @ species_prompts(tuple(sorted(labels))).T).max()
                    category_scores[category] = torch.maximum(category_scores[category], specific)
            switch = (category_scores[other] - max(category_scores[selected], background)) * scale > math.log(3)
        if switch:
            label = "动物" if other == "ANIMAL" else "植物"
            return "BioCLIP", [{"annotation": {"suggestedType": other,
                                "message": f"这张照片的主体可能是{label}，建议切换到{label}识别。"}}]

        eligible = {catalog_name(name) for name in names.values()}
        if clear_reference:
            closest = max(references[selected], key=references[selected].get)
            if closest not in eligible and best[selected] >= 0.9:
                return "BioCLIP", [{"annotation": {"message": "最接近的参考照所属物种尚未列入当前图鉴候选"}}]
        labels = species_prompts(tuple(names.values()) + ("background scenery",))
        scores = (scale * query @ labels.T)[0].softmax(dim=0)
        positions, similarities = [], []
        for i, name in enumerate(names.values()):
            similarity = references[selected].get(catalog_name(name))
            if similarity is not None:
                positions.append(i)
                similarities.append(similarity)
        if positions:
            positions.append(len(names))
            similarities.append(scene)
            visual = (scale * torch.stack(similarities)).softmax(dim=0)
            # A clear match can outrank text-only species. Otherwise preserve their text evidence.
            visual_priority = clear_reference and max(similarities[:-1]) == best[selected]
            mass = 1.0 if visual_priority else scores[positions].sum()
            if visual_priority:
                scores *= 0.4
            else:
                scores[positions] *= 0.4
            scores[positions] += 0.6 * mass * visual
    return "BioCLIP", ranked(names, scores)


@lru_cache(maxsize=1)
def clap():
    from transformers import ClapModel, ClapProcessor
    name = os.environ.get("SENZHI_CLAP_DIR", "laion/clap-htsat-unfused")
    return ClapModel.from_pretrained(name).eval(), ClapProcessor.from_pretrained(name)


COMMON_NAMES = {
    "Pica pica": "Eurasian magpie", "Passer montanus": "Eurasian tree sparrow",
    "Aquila chrysaetos": "golden eagle", "Cyanopica cyanus": "azure-winged magpie",
    "Pycnonotus sinensis": "light-vented bulbul", "Spilopelia chinensis": "spotted dove",
    "Streptopelia chinensis": "spotted dove", "Anas platyrhynchos": "mallard duck",
    "Corvus macrorhynchos": "large-billed crow", "Urocissa erythroryncha": "red-billed blue magpie",
    "Hirundo rustica": "barn swallow", "Eophona migratoria": "Chinese grosbeak",
    "Phasianus colchicus": "common pheasant", "Upupa epops": "Eurasian hoopoe",
    "Alcedo atthis": "common kingfisher", "Nycticorax nycticorax": "black-crowned night heron",
    "Lepus tolai": "Tolai hare", "Mustela sibirica": "Siberian weasel",
}


def classify_audio(data, names):
    import numpy as np
    import soundfile as sf
    import torch
    from scipy.signal import resample_poly
    with sf.SoundFile(data) as audio:
        hz = audio.samplerate
        if not 8000 <= hz <= 192000 or audio.channels > 8 or not len(audio):
            raise InputError("录音采样率、声道数或时长不受支持")
        info = {"format": audio.format, "duration": round(len(audio) / hz, 2),
                "sampleRate": hz, "channels": audio.channels, "bytes": data.getbuffer().nbytes}
        # Sample up to six ten-second windows spread over the whole recording.
        starts = np.linspace(0, max(0, len(audio) - hz * 10),
                             min(6, math.ceil(len(audio) / (hz * 10))), dtype=int)
        clips = []
        factor = math.gcd(48000, hz)
        for start in starts:
            audio.seek(int(start))
            samples = audio.read(hz * 10, dtype="float32", always_2d=True).mean(axis=1)
            if np.max(np.abs(samples)) > 0.0001:
                clips.append(resample_poly(samples, 48000 // factor, hz // factor))
    if not clips:
        return "CLAP", [{"annotation": {"audio": info, "message": "录音接近静音，请检查录音音量后重试。"}}]
    model, processor = clap()
    prompts = ["the sound of a " + COMMON_NAMES.get(name, name) for name in names.values()]
    prompts.append("background noise, wind, music or human speech")
    inputs = processor.tokenizer(prompts, padding=True, return_tensors="pt")
    inputs.update(processor.feature_extractor(clips, sampling_rate=48000, return_tensors="pt"))
    with torch.inference_mode():
        scores = model(**inputs).logits_per_audio.softmax(dim=-1).mean(dim=0)
    rows = ranked(names, scores)
    annotation = rows[0].setdefault("annotation", {})
    annotation["audio"] = info
    if "speciesId" in rows[0]:
        annotation["message"] = (f"CLAP 分析了 {len(clips)} 个有效音频片段，将声音特征与图鉴动物的"
                                 "叫声描述及背景噪声进行比较。分值表示候选间的相对匹配程度。")
    else:
        annotation["message"] = "背景声音的匹配分值最高，请选用动物叫声更清晰的录音。"
    return "CLAP", rows


@lru_cache(maxsize=1)
def detector():
    from ultralytics import YOLO
    weights = os.environ.get("SENZHI_YOLO_WEIGHTS")
    if not weights:
        cache = Path.home() / ".cache" / "senzhi"
        cache.mkdir(parents=True, exist_ok=True)
        weights = str(cache / "yolo11n.pt")
    return YOLO(weights)


def count_birds(data):
    model = detector()
    targets = {s.strip() for s in os.environ.get("SENZHI_COUNT_LABELS", "bird").split(",")}
    classes = [i for i, label in model.names.items() if label in targets]
    if not classes:
        raise InputError("计数权重中没有配置的目标类别")
    prediction = model.predict(image_from(data), classes=classes, imgsz=960, verbose=False, save=False)[0]
    boxes = []
    for x, y, x2, y2 in prediction.boxes.xyxyn.tolist():
        boxes.append(dict(x=x, y=y, width=x2-x, height=y2-y))
    return "YOLO", [{"annotation": {"count": len(boxes), "boxes": boxes}}]


@lru_cache(maxsize=256)
def photo_digest(path, modified):
    return hashlib.sha256(path.read_bytes()).digest()


def match_details(ref, message):
    library = media_directory() / "reference-library"
    details = {"message": message}
    if ref.is_relative_to(library):
        details["reference"] = ref.relative_to(library).as_posix()
    return details


def identify_individual(data, names):
    import cv2
    import numpy as np
    gallery = os.environ.get("SENZHI_INDIVIDUAL_GALLERY")
    refs = []
    by_name = {catalog_name(name): key for key, name in names.items()}
    for individual, entry in reference_catalog()["individuals"].items():
        species = by_name.get(entry["species"])
        if species:
            refs.extend((species, individual, media_directory() / "reference-library" / photo)
                        for photo in entry["photos"])
    if gallery and Path(gallery).is_dir():
        for ref in Path(gallery).glob("*/*/*"):
            species, individual = ref.parent.parent.name, ref.parent.name
            if species in names and len(individual) <= 64 and ref.suffix.lower() in {".jpg", ".jpeg", ".png"}:
                refs.append((species, individual, ref))
    digest = hashlib.sha256(data.getbuffer()).digest()
    for species, individual, ref in refs:
        if digest == photo_digest(ref, ref.stat().st_mtime_ns):
            return "SHA-256", [{"speciesId": int(species), "individualId": individual,
                                "annotation": match_details(ref, "上传文件与参考照片的内容摘要一致。")}]
    for group in [*reference_catalog()["species"]["PLANT"].values(), reference_catalog()["scenes"]]:
        for photo in group:
            ref = media_directory() / "reference-library" / photo
            if digest == photo_digest(ref, ref.stat().st_mtime_ns):
                return "SHA-256", [{"annotation": {"message": f"已找到参考照片 {ref.name}，该照片登记为植物或场景，请选择动物照片进行个体比对。"}}]
    if not refs:
        raise InputError("参考库中没有与当前动物物种关联的已登记个体")
    sift = cv2.SIFT_create(nfeatures=1800)
    def features(image):
        # Restrict keypoints to one animal to avoid matching a shared background.
        model = detector()
        animal_classes = [i for i, label in model.names.items() if label in
                          {"bird", "cat", "dog", "horse", "sheep", "cow", "elephant", "bear", "zebra", "giraffe"}]
        boxes = model.predict(image, classes=animal_classes, verbose=False)[0].boxes
        if len(boxes) != 1:
            return [], None
        image = image.crop(tuple(boxes.xyxy[0].tolist()))
        image.thumbnail((1200, 1200))
        return sift.detectAndCompute(np.asarray(image.convert("L")), None)

    points, query = features(image_from(data))
    method = "YOLO+SIFT-RANSAC"
    if query is None:
        return method, [{"annotation": {"message": "请上传主体清晰、只包含一只动物的照片"}}]
    matches = {}
    for species, individual, ref in refs:
        with ref.open("rb") as stream:
            keypoints, desc = features(image_from(stream))
        if desc is None or len(desc) < 2:
            continue
        pairs = cv2.BFMatcher().knnMatch(query, desc, k=2)
        good = [pair[0] for pair in pairs if len(pair) == 2 and pair[0].distance < 0.72 * pair[1].distance]
        if len(good) < 12:
            continue
        src = np.float32([points[m.queryIdx].pt for m in good])
        dst = np.float32([keypoints[m.trainIdx].pt for m in good])
        _, mask = cv2.findHomography(src, dst, cv2.RANSAC, 4.0)
        count = int(mask.sum()) if mask is not None else 0
        if count >= 12 and count >= 0.5 * len(good):
            key = (int(species), individual)
            if key not in matches or count > matches[key][0]:
                matches[key] = (count, ref)
    rows = [{"speciesId": species, "individualId": individual,
             "annotation": match_details(ref, f"检测到 {count} 个位置关系一致的特征点，请对照斑纹和个体标记核实。")}
            for (species, individual), (count, ref) in sorted(matches.items(), key=lambda item: -item[1][0])[:3]]
    return method, rows or [{"annotation": {"message": "与参考照片一致的局部特征不足，请尝试使用角度相近、斑纹清晰的照片。"}}]


def application(env, respond):
    if env["REQUEST_METHOD"] != "POST" or env.get("CONTENT_TYPE") != "application/octet-stream":
        respond("400 Bad Request", [])
        return [b""]
    try:
        size = int(env.get("CONTENT_LENGTH") or 0)
        if not 0 < size <= 51 * 1024 * 1024:
            raise InputError("识别附件大小无效")
        stream = env["wsgi.input"]
        header = stream.readline(min(size, 1024 * 1024))
        if not header.endswith(b"\n"):
            raise InputError("物种列表过大或格式无效")
        names = json.loads(header)
        data = io.BytesIO(stream.read(size - len(header)))
        task = env["PATH_INFO"]
        if task != "/DRONE_COUNT" and not names:
            raise InputError("当前类别暂无已审核且带学名的物种")
        if task in ("/PLANT", "/ANIMAL"):
            model, rows = classify_photo(data, names, task)
        elif task == "/BIRD_VOICE":
            model, rows = classify_audio(data, names)
        elif task == "/DRONE_COUNT":
            model, rows = count_birds(data)
        elif task == "/INDIVIDUAL":
            model, rows = identify_individual(data, names)
        else:
            raise InputError("未知识别类型")
        body = {"model": model, "results": rows}
    except InputError as exc:
        body = {"error": str(exc)}
    except Exception:
        logging.exception("Inference failed")
        body = {"error": "推理失败，请检查媒体格式、模型依赖和权重"}
    respond("200 OK", [("Content-Type", "application/json")])
    return [json.dumps(body, allow_nan=False).encode()]


if __name__ == "__main__":
    with make_server("127.0.0.1", int(os.environ.get("SENZHI_MODEL_PORT", "18765")), application) as server:
        server.serve_forever()
