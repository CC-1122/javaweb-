package com.senzhi.entity;

import java.time.LocalDateTime;

/** 文件存储实体 —— 对应 biz_file 表 */
// 用途：统一存放平台上所有上传文件（图片/音频/文档）的元数据，其他表通过 file_id 引用。
// 注意：无展示扩展字段，所有字段均对应 biz_file 表列。
// 作者：森知团队
public class BizFile {
    // 文件主键，自增；其他业务表用 file_id 指向本条记录
    private Integer fileId;
    // 用户上传时的原始文件名（含扩展名），用于下载时还原名称
    private String  originalName;
    // 文件在服务器上的存储路径，读取/下载时据此定位磁盘文件
    private String  storedPath;
    // 文件大类：IMAGE（图片）/ AUDIO（音频）/ DOC（文档）/ OTHER（其他）
    private String  fileType;
    // 文件 MIME 类型，如 image/jpeg、audio/mpeg，供浏览器正确渲染
    private String  mimeType;
    // 文件大小，单位：字节（byte）
    private Long    fileSize;
    // 上传人 ID，对应 sys_user.user_id
    private Integer uploaderId;
    // 上传时间（LocalDateTime）
    private LocalDateTime createdAt;

    public BizFile() {}

    public Integer getFileId()                 { return fileId; }
    public void setFileId(Integer fileId)      { this.fileId = fileId; }
    public String getOriginalName()             { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getStoredPath()              { return storedPath; }
    public void setStoredPath(String storedPath) { this.storedPath = storedPath; }
    public String getFileType()                { return fileType; }
    public void setFileType(String fileType)   { this.fileType = fileType; }
    public String getMimeType()                { return mimeType; }
    public void setMimeType(String mimeType)   { this.mimeType = mimeType; }
    public Long getFileSize()                  { return fileSize; }
    public void setFileSize(Long fileSize)     { this.fileSize = fileSize; }
    public Integer getUploaderId()             { return uploaderId; }
    public void setUploaderId(Integer uploaderId) { this.uploaderId = uploaderId; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
