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
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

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

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public Result<?> uploadTooLarge() {
        return Result.fail(413, "上传超过大小限制，单个文件最多 50 MB");
    }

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

    private boolean at(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) return false;
        }
        return true;
    }

    private boolean text(byte[] data, int offset, String value) {
        byte[] expected = value.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        for (int i = 0; i < expected.length; i++) if (data[offset + i] != expected[i]) return false;
        return true;
    }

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
