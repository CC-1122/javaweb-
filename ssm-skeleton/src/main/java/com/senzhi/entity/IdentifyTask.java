package com.senzhi.entity;

import java.time.LocalDateTime;

/** 识别任务实体 —— 对应 identify_task 表 */
// 用途：一次图片/音频识别请求的任务头，结果明细在 identify_result 中。
// 注意：无展示扩展字段，所有字段均对应 identify_task 表列。
// 作者：森知团队
public class IdentifyTask {
    // 识别任务主键，自增
    private Integer taskId;
    // 提交人 ID，对应 sys_user.user_id
    private Integer submitterId;
    // 媒体类型：IMAGE（图片）/ AUDIO（音频）
    private String  mediaType;
    // 识别子类型：PLANT（植物）/ ANIMAL（动物）/ INDIVIDUAL（个体识别）/ DRONE_COUNT（无人机计数）/ BIRD_VOICE（鸟声识别）
    private String  subType;
    // 待识别文件 ID，对应 biz_file.file_id
    private Integer fileId;
    // 调用模式：MOCK（本地模拟）/ API（调用外部算法接口）
    private String  invokeMode;
    // 状态：PENDING（排队中）/ PROCESSING（识别中）/ SUCCESS（成功）/ FAILED（失败）
    private String  status;
    // 开始识别时间，未开始为空
    private LocalDateTime startedAt;
    // 识别结束时间，未结束为空
    private LocalDateTime finishedAt;
    // 失败原因（status=FAILED 时填写）
    private String  errorMsg;
    // 提交时间（LocalDateTime）
    private LocalDateTime createdAt;

    public IdentifyTask() {}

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
