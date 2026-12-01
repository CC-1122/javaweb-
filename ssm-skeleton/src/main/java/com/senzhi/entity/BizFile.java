package com.senzhi.entity;

import java.time.LocalDateTime;

/** 文件存储实体 —— 对应 biz_file 表 */
public class BizFile {
    private Integer fileId;
    private String  originalName;
    private String  storedPath;
    private String  fileType;
    private String  mimeType;
    private Long    fileSize;
    private Integer uploaderId;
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
