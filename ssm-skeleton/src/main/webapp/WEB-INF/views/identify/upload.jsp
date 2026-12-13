<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：识图知音（多模态识别上传页）
    路由：GET /page/identify/upload、GET /page/identify/voice（均返回本视图，PageController）
    数据：无服务端属性；URL 参数 type 指定默认识别类型
    交互：选/拖文件 → POST /api/file/upload → POST /api/identify/submit；可申请专家复核、转为观察记录
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>识图知音 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：左上传区 + 右识别结果区 --%>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading">
        <div><span class="eyebrow">MULTIMODAL IDENTIFICATION</span><h1>识图知音</h1><p>上传真实文件并保存任务，识别、观察和专家结论分别留痕。</p></div>
        <div class="heading-actions"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/identify/list"><i data-lucide="history"></i>识别历史</a></div>
    </div>
    <%-- 两栏布局：识别表单 / 识别结果 --%>
    <div class="identify-layout">
        <%-- 左栏：选择任务类型、上传媒体、开始识别 --%>
        <section class="identify-form">
            <h2>1. 选择任务与媒体</h2>
            <div class="task-types" role="tablist" aria-label="识别任务类型">
                <button class="task-type" data-type="PLANT" type="button"><i data-lucide="leaf"></i>植物识别</button>
                <button class="task-type active" data-type="ANIMAL" type="button"><i data-lucide="paw-print"></i>动物识别</button>
                <button class="task-type" data-type="INDIVIDUAL" type="button"><i data-lucide="scan-face"></i>个体比对</button>
                <button class="task-type" data-type="DRONE_COUNT" type="button"><i data-lucide="plane"></i>目标计数</button>
                <button class="task-type" data-type="BIRD_VOICE" type="button"><i data-lucide="audio-lines"></i>声音辨识</button>
            </div>
            <div class="upload-zone" id="uploadZone" role="button" tabindex="0" aria-label="选择或拖拽上传文件">
                <input id="fileInput" type="file" accept="image/jpeg,image/png,image/gif,image/bmp"/>
                <div id="uploadContent">
                    <span class="upload-icon"><i data-lucide="upload-cloud"></i></span>
                    <h3>点击选择或拖拽文件到这里</h3>
                    <p id="uploadHint">JPG、PNG、GIF、BMP，单个文件不超过 50MB</p>
                </div>
                <div id="mediaPreview" hidden></div>
            </div>
            <div class="upload-file-row" id="fileMeta" hidden><span id="fileName"></span><button class="btn btn-sm btn-link" type="button" id="clearFile">重新选择</button></div>
            <div id="listenPanel" hidden style="margin:10px 0">
                <audio id="listenAudio" controls preload="metadata" style="display:block;width:100%;height:54px;margin-top:8px"></audio>
            </div>
            <button class="btn-app identify-submit" id="submitButton" type="button" disabled><i data-lucide="scan-search"></i><span>2. 上传并开始识别</span></button>
            <div class="field-error" id="uploadError" role="alert"></div>
            <div class="notice-box"><i data-lucide="info"></i><span id="modelHint"></span></div>
        </section>
        <%-- 右栏：识别结果（脚本渲染候选、分值、操作按钮） --%>
        <section class="identify-results" aria-live="polite">
            <h2>识别结果</h2>
            <div id="resultBox"><div class="result-placeholder"><div><i data-lucide="scan-line"></i><p>完成上传后，候选物种和分值将在这里显示</p></div></div></div>
        </section>
    </div>
</main>

<%-- 弹层：申请专家复核（填写观察背景） --%>
<div class="app-modal-mask" id="reviewModal">
    <form class="app-modal" id="reviewForm">
        <div class="app-modal-head"><h2>申请专家复核</h2><button type="button" data-close="reviewModal" aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body">
            <input type="hidden" id="reviewResultId"/>
            <div class="notice-box info"><i data-lucide="badge-check"></i><span>专家结论将单独保存，不覆盖机器候选和置信度。</span></div>
            <div class="field" style="margin-top:16px"><label for="reviewBackground">观察背景</label><textarea id="reviewBackground" maxlength="2000" placeholder="请补充观察时间、生境、关键特征或不放心之处"></textarea></div>
            <div class="field-error" id="reviewError"></div>
            <button class="btn-app" type="submit"><i data-lucide="send"></i>提交复核申请</button>
        </div>
    </form>
</div>

<%-- 弹层：把识别结果保存为观察记录（日期、坐标、生境） --%>
<div class="app-modal-mask" id="observationModal">
    <form class="app-modal" id="observationForm">
        <div class="app-modal-head"><h2>保存为观察记录</h2><button type="button" data-close="observationModal" aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body">
            <input type="hidden" id="observationResultId"/><input type="hidden" id="locSource" value="MANUAL"/>
            <div class="row g-3">
                <div class="col-md-6"><div class="field"><label for="obsDate">观察日期</label><input id="obsDate" type="date" required/></div></div>
                <div class="col-md-6"><div class="field"><label>位置坐标系</label><input value="WGS84 十进制度" readonly/></div></div>
                <div class="col-md-6"><div class="field"><label for="obsLng">经度 longitude</label><input id="obsLng" type="number" min="-180" max="180" step="0.000001" required placeholder="-180 至 180"/></div></div>
                <div class="col-md-6"><div class="field"><label for="obsLat">纬度 latitude</label><input id="obsLat" type="number" min="-90" max="90" step="0.000001" required placeholder="-90 至 90"/></div></div>
            </div>
            <button class="btn-app secondary" id="gpsButton" type="button"><i data-lucide="locate-fixed"></i>使用当前 GPS</button>
            <span class="field-hint" id="gpsStatus">也可手工填写位置，保存来源为手工输入。</span>
            <input type="hidden" id="locPrecision"/>
            <div class="field" style="margin-top:16px"><label for="obsHabitat">生境</label><input id="obsHabitat" maxlength="120" placeholder="例如：城市公园、阔叶林缘"/></div>
            <div class="field"><label for="obsDescription">观察说明</label><textarea id="obsDescription" maxlength="2000" placeholder="数量、行为、形态特征及其他补充"></textarea></div>
            <div class="notice-box"><i data-lucide="images"></i><span>保存观察时，本次媒体会关联为可追溯样本；同一附件不会重复计数。</span></div>
            <div class="field-error" id="observationError"></div>
            <button class="btn-app" type="submit"><i data-lucide="save"></i>保存观察与样本</button>
        </div>
    </form>
</div>

<%-- 公共识别结果渲染脚本（被本页与 identify/list.jsp、expert/workbench.jsp 复用） --%>
<script src="${pageContext.request.contextPath}/static/js/identify-view.js?v=mock3"></script>
<%-- 内联脚本：文件选择/校验/预览、上传识别、复核与转观察 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '';
    var subType = 'ANIMAL', selectedFile = null, previewUrl = null, currentData = null, converted = {};
    var imageExtensions = ['jpg','jpeg','png','gif','bmp'], audioExtensions = ['wav','mp3','ogg'];
    var uploadZone = document.getElementById('uploadZone'), fileInput = document.getElementById('fileInput');
    var uploading = false;
    var queryType = new URLSearchParams(location.search).get('type');
    if (['PLANT','ANIMAL','INDIVIDUAL','DRONE_COUNT','BIRD_VOICE'].indexOf(queryType) >= 0) subType = queryType;

    function iconRefresh() { if (window.lucide) window.lucide.createIcons(); }
    function isAudio() { return subType === 'BIRD_VOICE'; }
    function extension(name) { var i = name.lastIndexOf('.'); return i < 0 ? '' : name.substring(i + 1).toLowerCase(); }
    function bytes(size) { return size > 1048576 ? (size / 1048576).toFixed(1) + ' MB' : Math.ceil(size / 1024) + ' KB'; }
    function setType(type, keepPhoto) {
        if (uploading) return;
        subType = type;
        document.getElementById('modelHint').textContent = '模拟识别（MOCK）会保存上传文件，候选、分值和标注仅用于演示。';
        document.querySelectorAll('.task-type').forEach(function (b) { b.classList.toggle('active', b.dataset.type === type); });
        fileInput.accept = isAudio() ? 'audio/wav,audio/mpeg,audio/ogg,.wav,.mp3,.ogg' : 'image/jpeg,image/png,image/gif,image/bmp';
        document.getElementById('uploadHint').textContent = isAudio() ? 'WAV、MP3、OGG，可试听，单个文件不超过 50MB' : 'JPG、PNG、GIF、BMP，单个文件不超过 50MB';
        if (keepPhoto === true) resetResults();
        else clearSelection();
    }
    var player = document.getElementById('listenAudio');
    function resetPlayer() {
        player.pause();
        player.removeAttribute('src');
        player.load();
        document.getElementById('listenPanel').hidden = true;
        uploadZone.hidden = false;
    }
    function clearSelection() {
        if (uploading) return;
        selectedFile = null; fileInput.value = '';
        resetPlayer();
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = null;
        document.getElementById('fileMeta').hidden = true;
        document.getElementById('submitButton').disabled = true;
        document.getElementById('uploadError').textContent = '';
        document.getElementById('uploadContent').hidden = false;
        var preview = document.getElementById('mediaPreview');
        preview.replaceChildren();
        preview.hidden = true;
        resetResults();
    }
    function resetResults() {
        currentData = null; converted = {};
        document.getElementById('resultBox').innerHTML = '<div class="result-placeholder"><div><i data-lucide="scan-line"></i><p>完成识别后，结果将在这里显示</p></div></div>';
        iconRefresh();
    }
    function chooseFile(file) {
        if (!file || uploading) return;
        var allowed = isAudio() ? audioExtensions : imageExtensions;
        var error = document.getElementById('uploadError');
        if (allowed.indexOf(extension(file.name)) < 0) { clearSelection(); error.textContent = '文件格式与当前任务不匹配'; return; }
        if (file.size <= 0 || file.size > 50 * 1024 * 1024) { clearSelection(); error.textContent = '文件不能为空且不能超过 50MB'; return; }
        resetResults();
        selectedFile = file; error.textContent = '';
        resetPlayer();
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = URL.createObjectURL(file);
        document.getElementById('uploadContent').hidden = true;
        var content = document.getElementById('mediaPreview'); content.hidden = false; content.replaceChildren();
        if (isAudio()) {
            uploadZone.hidden = true;
            document.getElementById('listenPanel').hidden = false;
            var audio = player;
            audio.onloadedmetadata = function () {
                if (selectedFile === file && Number.isFinite(audio.duration)) {
                    document.getElementById('fileName').textContent = file.name + ' · ' + extension(file.name).toUpperCase() +
                        ' · ' + bytes(file.size) + ' · ' + audio.duration.toFixed(2) + ' 秒';
                }
            };
            audio.src = previewUrl;
        } else {
            var img = document.createElement('img'); img.src = previewUrl; img.alt = '待识别图片预览'; img.className = 'upload-preview'; content.appendChild(img);
        }
        document.getElementById('fileName').textContent = file.name + ' · ' + bytes(file.size);
        document.getElementById('fileMeta').hidden = false;
        document.getElementById('submitButton').disabled = false;
    }
    function uploadAndIdentify(existingFileId) {
        if (!selectedFile || uploading) return;
        uploading = true;
        var submittedType = subType, submittedMedia = isAudio() ? 'AUDIO' : 'IMAGE';
        var button = document.getElementById('submitButton'), error = document.getElementById('uploadError');
        button.disabled = true; button.querySelector('span').textContent = '正在上传文件...'; error.textContent = '';
        document.getElementById('resultBox').innerHTML = '<div class="loading-state"><i data-lucide="loader-circle"></i> 正在保存媒体并生成模拟结果...</div>'; iconRefresh();
        var data = new FormData(); data.append('file', selectedFile); data.append('bizType', 'IDENTIFY');
        var upload = typeof existingFileId === 'number' ? Promise.resolve({code: 0, data: existingFileId})
            : fetch(ctx + '/api/file/upload', { method: 'POST', body: data, headers: { 'X-Requested-With': 'XMLHttpRequest' } })
                .then(function (r) { return r.json(); });
        upload.then(function (result) {
                if (result.code !== 0) throw new Error(result.msg || '文件上传失败');
                button.querySelector('span').textContent = '正在识别...';
                return Senzhi.api('/api/identify/submit', { method: 'POST', data: { mediaType: submittedMedia, subType: submittedType, fileId: result.data } });
            }).then(function (data) {
                currentData = data; renderResults(data); Senzhi.toast('识别任务已完成');
            }).catch(function (e) {
                error.textContent = e.message;
                document.getElementById('resultBox').innerHTML = '<div class="notice-box error"><i data-lucide="circle-alert"></i><span></span></div>';
                document.querySelector('#resultBox .notice-box span').textContent = e.message; iconRefresh();
            }).finally(function () { uploading = false; button.disabled = !selectedFile; button.querySelector('span').textContent = '上传并开始识别'; });
    }
    function renderResults(data) {
        var box = document.getElementById('resultBox'); box.innerHTML = '';
        var note = document.createElement('div'); note.className = 'notice-box'; note.textContent = data.note || '识别结果';
        var taskInfo = document.createElement('p'); taskInfo.className = 'text-muted'; taskInfo.textContent = '任务 #' + data.task.taskId + ' · ' + Senzhi.dateText(data.task.finishedAt || data.task.createdAt);
        var isCount = data.task.subType === 'DRONE_COUNT';
        box.appendChild(note);
        box.appendChild(taskInfo);
        (data.results || []).forEach(function (result) {
            var annotation;
            try { annotation = JSON.parse(result.annotJson || '{}'); } catch (ignore) { annotation = null; }
            var suggestedType = annotation && annotation.suggestedType;
            if ((data.task.subType === 'PLANT' && suggestedType === 'ANIMAL') ||
                (data.task.subType === 'ANIMAL' && suggestedType === 'PLANT')) {
                note.textContent = annotation.message;
                var switchButton = document.createElement('button');
                switchButton.type = 'button'; switchButton.className = 'btn-app';
                switchButton.textContent = suggestedType === 'PLANT' ? '切换到植物识别' : '切换到动物识别';
                switchButton.onclick = function () {
                    setType(suggestedType, true);
                    uploadAndIdentify(data.task.fileId);
                };
                box.appendChild(switchButton);
                return;
            }
            var item = document.createElement('article'); item.className = 'candidate';
            if (!isCount && result.speciesId) {
                var top = document.createElement('div'); top.className = 'candidate-top';
                var rank = document.createElement('span'); rank.className = 'candidate-rank'; rank.textContent = result.rankNum;
                var name = document.createElement('div'); name.className = 'candidate-name';
                var h3 = document.createElement('h3'); h3.textContent = result.speciesName || '待鉴定';
                var latin = document.createElement('span'); latin.className = 'latin'; latin.textContent = result.latinName || '';
                name.appendChild(h3); name.appendChild(latin);
                var score = document.createElement('strong'); score.textContent = result.score == null ? '' : '候选分值 ' + (Number(result.score) * 100).toFixed(1) + '%';
                top.appendChild(rank); top.appendChild(name); top.appendChild(score); item.appendChild(top);
                var track = document.createElement('div'); track.className = 'score-track';
                var fill = document.createElement('span'); fill.style.width = Math.min(100, Number(result.score || 0) * 100) + '%'; track.appendChild(fill); if (result.score != null) item.appendChild(track);
            }
            if (isCount && result.source === 'MOCK') {
                var count = document.createElement('div');
                count.className = 'drone-count';
                var number = document.createElement('strong');
                number.textContent = annotation && annotation.count != null ? annotation.count : result.individualId || '0';
                count.append(number, '模拟目标计数');
                item.appendChild(count);
            } else {
                IdentifyView.appendResult(item, data.task, result);
            }
            var status = document.createElement('span'); status.className = 'status-pill ' + (result.reviewStatus === 'PENDING' ? 'pending' : '');
            status.textContent = result.reviewStatus === 'COMPLETED' ? '专家已复核' : result.reviewStatus === 'PENDING' ? '等待专家复核' : result.source === 'MOCK' ? '模拟结果 · MOCK' : '机器建议 · ' + result.source;
            item.appendChild(status);
            var actions = document.createElement('div'); actions.className = 'candidate-actions';
            if (result.speciesId) {
                var detail = document.createElement('a'); detail.className = 'btn-app secondary'; detail.href = ctx + '/page/species/detail?speciesId=' + result.speciesId; detail.textContent = '查看物种档案'; actions.appendChild(detail);
            }
            var convert = document.createElement('button'); convert.type = 'button'; convert.className = 'btn-app'; var savedId = result.observationId || converted[result.resultId];
            convert.textContent = savedId ? '已保存观察 #' + savedId : '转为观察记录';
            convert.disabled = !!savedId;
            convert.addEventListener('click', function () { openObservation(result.resultId); }); if (result.speciesId) actions.appendChild(convert);
            var review = document.createElement('button'); review.type = 'button'; review.className = 'btn-app secondary'; review.textContent = result.reviewStatus === 'PENDING' ? '复核申请已提交' : result.reviewStatus === 'COMPLETED' ? '已复核，请在识别历史查看' : '请专家复核'; review.disabled = result.reviewStatus !== 'NOT_REQUESTED';
            review.addEventListener('click', function () { openReview(result.resultId); }); actions.appendChild(review);
            item.appendChild(actions); box.appendChild(item);
        });
    }
    function openModal(id) { document.getElementById(id).classList.add('show'); }
    var gpsRequest = 0;
    function closeModal(id) {
        if (id === 'observationModal') gpsRequest++;
        document.getElementById(id).classList.remove('show');
    }
    function openReview(id) {
        var field = document.getElementById('reviewResultId');
        if (field.value !== String(id)) document.getElementById('reviewForm').reset();
        field.value = id;
        document.getElementById('reviewError').textContent = '';
        openModal('reviewModal');
    }
    function manualLocation() {
        gpsRequest++;
        document.getElementById('locSource').value = 'MANUAL';
        document.getElementById('locPrecision').value = '';
        document.getElementById('gpsStatus').textContent = '也可手工填写位置，保存来源为手工输入。';
    }
    document.getElementById('obsLng').addEventListener('input', manualLocation);
    document.getElementById('obsLat').addEventListener('input', manualLocation);
    function openObservation(id) {
        var field = document.getElementById('observationResultId');
        if (field.value === String(id)) {
            openModal('observationModal');
            return;
        }
        document.getElementById('observationForm').reset();
        manualLocation();
        field.value = id;
        var today = new Date();
        var month = ('0' + (today.getMonth() + 1)).slice(-2);
        var day = ('0' + today.getDate()).slice(-2);
        document.getElementById('obsDate').value = today.getFullYear() + '-' + month + '-' + day;
        document.getElementById('observationError').textContent = ''; openModal('observationModal');
    }

    document.querySelectorAll('.task-type').forEach(function (b) { b.addEventListener('click', function () { setType(b.dataset.type); }); });
    uploadZone.addEventListener('click', function () { fileInput.click(); });
    uploadZone.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); fileInput.click(); } });
    fileInput.addEventListener('change', function () { chooseFile(fileInput.files[0]); });
    uploadZone.addEventListener('dragover', function (e) { e.preventDefault(); uploadZone.classList.add('dragging'); });
    uploadZone.addEventListener('dragleave', function () { uploadZone.classList.remove('dragging'); });
    uploadZone.addEventListener('drop', function (e) { e.preventDefault(); uploadZone.classList.remove('dragging'); chooseFile(e.dataTransfer.files[0]); });
    document.getElementById('clearFile').addEventListener('click', function (e) { e.stopPropagation(); clearSelection(); });
    document.getElementById('submitButton').addEventListener('click', uploadAndIdentify);
    document.querySelectorAll('[data-close]').forEach(function (b) { b.addEventListener('click', function () { closeModal(b.dataset.close); }); });
    document.querySelectorAll('.app-modal-mask').forEach(function (mask) { mask.addEventListener('click', function (e) { if (e.target === mask) closeModal(mask.id); }); });

    document.getElementById('reviewForm').addEventListener('submit', function (e) {
        e.preventDefault();
        var id = document.getElementById('reviewResultId').value;
        Senzhi.api('/api/identify/result/' + id + '/request-verification', { method: 'POST', data: { background: document.getElementById('reviewBackground').value } })
            .then(function () {
                closeModal('reviewModal'); Senzhi.toast('复核申请已提交');
                (currentData.results || []).forEach(function (r) { if (String(r.resultId) === String(id)) r.reviewStatus = 'PENDING'; }); renderResults(currentData);
            }).catch(function (e2) { document.getElementById('reviewError').textContent = e2.message; });
    });
    document.getElementById('gpsButton').addEventListener('click', function () {
        var status = document.getElementById('gpsStatus');
        if (!navigator.geolocation) { status.textContent = '当前环境不支持定位，请手工输入'; return; }
        status.textContent = '正在请求设备定位...';
        var request = ++gpsRequest;
        navigator.geolocation.getCurrentPosition(function (position) {
            if (request !== gpsRequest) return;
            document.getElementById('obsLng').value = position.coords.longitude.toFixed(6);
            document.getElementById('obsLat').value = position.coords.latitude.toFixed(6);
            document.getElementById('locPrecision').value = position.coords.accuracy || '';
            document.getElementById('locSource').value = 'GPS';
            status.textContent = 'GPS 定位成功，精度约 ' + Math.round(position.coords.accuracy || 0) + ' 米';
        }, function (error) {
            if (request === gpsRequest) status.textContent = '定位失败：' + error.message + '。可保留草稿并手工输入。';
        }, { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 });
    });
    document.getElementById('observationForm').addEventListener('submit', function (e) {
        e.preventDefault();
        var id = document.getElementById('observationResultId').value;
        var data = { resultId: id, obsDate: document.getElementById('obsDate').value, lng: document.getElementById('obsLng').value, lat: document.getElementById('obsLat').value,
            habitat: document.getElementById('obsHabitat').value, description: document.getElementById('obsDescription').value,
            locSource: document.getElementById('locSource').value, locPrecision: document.getElementById('locPrecision').value };
        var submit = this.querySelector('[type=submit]');
        if (submit.disabled) return;
        submit.disabled = true;
        Senzhi.api('/api/identify/convert-observation', { method: 'POST', data: data }).then(function (obsId) {
            converted[id] = obsId; closeModal('observationModal'); Senzhi.toast('观察记录与媒体样本已保存'); renderResults(currentData);
        }).catch(function (e2) { document.getElementById('observationError').textContent = e2.message; }).finally(function () { submit.disabled = false; });
    });
    setType(subType);
});
</script>
</body>
</html>
