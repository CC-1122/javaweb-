package com.senzhi.entity;

import java.time.LocalDateTime;

/** 识别任务实体 —— 对应 identify_task 表 */
public class IdentifyTask {
    private Integer taskId;
    private Integer submitterId;
    private String  mediaType;
    private String  subType;
    private Integer fileId;
    private String  invokeMode;
    private String  status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String  errorMsg;
    private LocalDateTime createdAt;

    public IdentifyTask() {}

    public Long getElapsedMillis() {
        if (startedAt == null || finishedAt == null) return null;
        return java.time.Duration.between(startedAt, finishedAt).toMillis();
    }

    public Integer getTaskId()                { return taskId; }
    public void setTaskId(Integer taskId)    { this.taskId = taskId; }
    public Integer getSubmitterId()           { return submitterId; }
    public void setSubmitterId(Integer submitterId) { this.submitterId = submitterId; }
    public String getMediaType()              { return mediaType; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }
    public String getSubType()                { return subType; }
    public void setSubType(String subType)   { this.subType = subType; }
    public Integer getFileId()                { return fileId; }
    public void setFileId(Integer fileId)    { this.fileId = fileId; }
    public String getInvokeMode()             { return invokeMode; }
    public void setInvokeMode(String invokeMode) { this.invokeMode = invokeMode; }
    public String getStatus()                 { return status; }
    public void setStatus(String status)     { this.status = status; }
    public LocalDateTime getStartedAt()       { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getFinishedAt()       { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public String getErrorMsg()               { return errorMsg; }
    public void setErrorMsg(String errorMsg)  { this.errorMsg = errorMsg; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
