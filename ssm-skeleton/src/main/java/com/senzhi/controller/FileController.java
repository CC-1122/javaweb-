package com.senzhi.controller;

import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizFile;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizFileMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传控制器 —— 供识图、知音（听声识鸟）、样本上传等场景共用，统一落盘并登记到 biz_file 表。
 * <p>调用链：前端上传组件（FormData）→ 本类 → BizFileMapper.insert → biz_file 表；文件本体写到 upload.store.path 配置的本地目录
 * （默认 D:/senzhi/uploads/ 下的 image、audio、doc 子目录）。</p>
 * <p>权限：未加 @RequireRole，但方法内用 SessionUtil.requireUser(req) 要求必须登录，游客上传会被拒绝。</p>
 * <p>作者：森知团队</p>
 */
/** 文件上传 Controller —— 识图/知音/样本上传共用 */
@RestController
@RequestMapping("/api/file")
public class FileController extends BaseController {

    private static final long MAX_SIZE = 50L * 1024L * 1024L;

    /** 允许的扩展名（与任务书“图片/音频为主，可含文档”一致） */
    private static final Set<String> IMAGE_EXT = new HashSet<String>(
            Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".bmp"));
    private static final Set<String> AUDIO_EXT = new HashSet<String>(
            Arrays.asList(".wav", ".mp3", ".ogg"));
    private static final Set<String> DOC_EXT = new HashSet<String>(
            Arrays.asList(".pdf", ".doc", ".docx"));

    @Autowired private BizFileMapper fileMapper;

    @Value("${upload.store.path:D:/senzhi/uploads/}")
    private String uploadPath;

    /**
     * POST /api/file/upload 上传一个文件（图片/音频/文档），校验通过后保存到磁盘并登记数据库记录。
     * <p>校验顺序：非空 → 文件名合法且不超过 200 字符 → 大小不超过 50MB → 扩展名在白名单内 → 文件头特征与扩展名一致（防改扩展名伪装）。</p>
     * @param file 上传的文件（表单字段名 file，MultipartFile）
     * @param bizType 业务类型标记，可选（例如 sample、identify），当前仅作为入参保留，未写入数据库
     * @param req 当前请求，用于从 Session 取登录用户作为 uploaderId
     * @return Result.data 为新建的 fileId（Integer），前端拿到后用该 ID 关联样本/任务；校验失败时返回 400 及原因文案
     * @throws BusinessException 500 上传目录创建失败或磁盘写入失败
     */
    @PostMapping("/upload")
    public Result<Integer> upload(@RequestParam("file") MultipartFile file,
                                  @RequestParam(required = false) String bizType,
                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);

        if (file == null || file.isEmpty()) {
            return Result.badRequest("文件不能为空");
        }
        String origName = file.getOriginalFilename();
        if (origName == null || origName.lastIndexOf('.') < 0) {
            return Result.badRequest("文件名不合法");
        }
        if (origName.length() > 200) {
            return Result.badRequest("文件名过长");
        }
        if (file.getSize() > MAX_SIZE) {
            return Result.badRequest("文件超过 50MB");
        }

        String ext = origName.substring(origName.lastIndexOf('.')).toLowerCase();
        if (!ext.matches("^\\.[a-z0-9]{1,8}$")) {
            return Result.badRequest("文件类型不合法");
        }

        String mediaType;
        if (IMAGE_EXT.contains(ext)) {
            mediaType = "IMAGE";
        } else if (AUDIO_EXT.contains(ext)) {
            mediaType = "AUDIO";
        } else if (DOC_EXT.contains(ext)) {
            mediaType = "DOC";
        } else {
            return Result.badRequest("不支持的文件类型：" + ext
                    + "（允许 jpg/png/gif/bmp、wav/mp3/ogg、pdf/doc/docx）");
        }
        if (!matchesSignature(ext, file)) {
            return Result.badRequest("文件内容与扩展名不一致，已拒绝上传");
        }

        File dir = new File(uploadPath + mediaType.toLowerCase() + "/");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException(500, "上传目录创建失败：" + dir.getAbsolutePath());
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dest = new File(dir, storedName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            throw new BusinessException(500, "文件保存失败：" + e.getMessage());
        }

        BizFile f = new BizFile();
        f.setOriginalName(origName);
        f.setStoredPath(dest.getAbsolutePath());
        f.setFileType(mediaType);
        f.setMimeType(mimeForExtension(ext));
        f.setFileSize(file.getSize());
        f.setUploaderId(user.getUserId());
        f.setCreatedAt(LocalDateTime.now());
        fileMapper.insert(f);
        return Result.ok("上传成功", f.getFileId());
    }

    /** 私有辅助：读文件前 16 字节，按扩展名比对 JPEG/PNG/GIF/BMP/WAV/OGG/MP3/PDF/DOC/DOCX 的文件头，防止伪造扩展名。 */
    private boolean matchesSignature(String ext, MultipartFile file) {
        byte[] header = new byte[16];
        int length;
        try (InputStream input = file.getInputStream()) {
            length = input.read(header);
        } catch (IOException e) {
            return false;
        }
        if (length < 4) return false;
        if (".jpg".equals(ext) || ".jpeg".equals(ext)) return at(header, 0, 0xFF, 0xD8, 0xFF);
        if (".png".equals(ext)) return at(header, 0, 0x89, 0x50, 0x4E, 0x47);
        if (".gif".equals(ext)) return text(header, 0, "GIF8");
        if (".bmp".equals(ext)) return text(header, 0, "BM");
        if (".wav".equals(ext)) return text(header, 0, "RIFF") && text(header, 8, "WAVE");
        if (".ogg".equals(ext)) return text(header, 0, "OggS");
        if (".mp3".equals(ext)) return text(header, 0, "ID3")
                || ((header[0] & 0xFF) == 0xFF && (header[1] & 0xE0) == 0xE0);
        if (".pdf".equals(ext)) return text(header, 0, "%PDF");
        if (".doc".equals(ext)) return at(header, 0, 0xD0, 0xCF, 0x11, 0xE0);
        if (".docx".equals(ext)) return at(header, 0, 0x50, 0x4B, 0x03, 0x04);
        return false;
    }

    /** 私有辅助：从指定偏移比较字节序列。 */
    private boolean at(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) return false;
        }
        return true;
    }

    /** 私有辅助：从指定偏移比较 ASCII 字符串。 */
    private boolean text(byte[] data, int offset, String value) {
        byte[] expected = value.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        for (int i = 0; i < expected.length; i++) if (data[offset + i] != expected[i]) return false;
        return true;
    }

    /** 私有辅助：按扩展名给出对应的 MIME 类型，写入 biz_file.mime_type。 */
    private String mimeForExtension(String ext) {
        if (".jpg".equals(ext) || ".jpeg".equals(ext)) return "image/jpeg";
        if (".png".equals(ext)) return "image/png";
        if (".gif".equals(ext)) return "image/gif";
        if (".bmp".equals(ext)) return "image/bmp";
        if (".wav".equals(ext)) return "audio/wav";
        if (".mp3".equals(ext)) return "audio/mpeg";
        if (".ogg".equals(ext)) return "audio/ogg";
        if (".pdf".equals(ext)) return "application/pdf";
        if (".doc".equals(ext)) return "application/msword";
        return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    }
}
