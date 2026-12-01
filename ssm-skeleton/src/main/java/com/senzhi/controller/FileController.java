package com.senzhi.controller;

import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizFile;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizFileMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

/** 文件上传 Controller —— 识图/知音/样本上传共用 */
@RestController
@RequestMapping("/api/file")
public class FileController extends BaseController {

    @Autowired private BizFileMapper fileMapper;

    @Value("${upload.store.path:D:/senzhi/uploads/}")
    private String uploadPath;

    @PostMapping("/upload")
    public Result<Integer> upload(@RequestParam("file") MultipartFile file,
                                  @RequestParam(required = false) String bizType,
                                  HttpServletRequest req) throws IOException {
        SysUser user = SessionUtil.requireUser(req);

        if (file.isEmpty()) return Result.badRequest("文件不能为空");
        String origName = file.getOriginalFilename();
        String ext = origName != null && origName.contains(".") ? origName.substring(origName.lastIndexOf(".")).toLowerCase() : "";
        long size = file.getSize();
        if (size > 50 * 1024 * 1024) return Result.badRequest("文件超过 50MB");

        String mediaType;
        if (ext.matches("\\.(jpg|jpeg|png|gif|bmp)$")) mediaType = "IMAGE";
        else if (ext.matches("\\.(wav|mp3|ogg)$")) mediaType = "AUDIO";
        else mediaType = "OTHER";

        File dir = new File(uploadPath + mediaType.toLowerCase() + "/");
        if (!dir.exists()) dir.mkdirs();
        String storedName = UUID.randomUUID().toString().replace("-","") + ext;
        File dest = new File(dir, storedName);
        file.transferTo(dest);

        BizFile f = new BizFile();
        f.setOriginalName(origName);
        f.setStoredPath(dest.getAbsolutePath());
        f.setFileType(mediaType);
        f.setMimeType(file.getContentType());
        f.setFileSize(size);
        f.setUploaderId(user.getUserId());
        f.setCreatedAt(LocalDateTime.now());
        fileMapper.insert(f);
        return Result.ok("上传成功", f.getFileId());
    }
}
