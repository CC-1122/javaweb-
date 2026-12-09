package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务例外/手工补位审批 —— 对应 field_task_exception 表 */
public class FieldTaskException {
    private Integer exceptionId;
    private Integer taskId;
    private Integer siteId;
    private Integer executorId;
    private String  exceptionType;
    private String  reason;
    private BigDecimal originalLng;
    private BigDecimal originalLat;
    private BigDecimal correctedLng;
    private BigDecimal correctedLat;
    private String  status;
    private Integer approverId;
    private String  approveReason;
    private LocalDateTime createdAt;
    private LocalDateTime approvedAt;

    public FieldTaskException() {}

    public Integer getExceptionId()                    { return exceptionId; }
    public void setExceptionId(Integer exceptionId)    { this.exceptionId = exceptionId; }
    public Integer getTaskId()                         { return taskId; }
    public void setTaskId(Integer taskId)              { this.taskId = taskId; }
    public Integer getSiteId()                         { return siteId; }
    public void setSiteId(Integer siteId)              { this.siteId = siteId; }
    public Integer getExecutorId()                     { return executorId; }
    public void setExecutorId(Integer executorId)      { this.executorId = executorId; }
    public String getExceptionType()                   { return exceptionType; }
    public void setExceptionType(String exceptionType) { this.exceptionType = exceptionType; }
    public String getReason()                          { return reason; }
    public void setReason(String reason)               { this.reason = reason; }
    public BigDecimal getOriginalLng()                 { return originalLng; }
    public void setOriginalLng(BigDecimal originalLng) { this.originalLng = originalLng; }
    public BigDecimal getOriginalLat()                 { return originalLat; }
    public void setOriginalLat(BigDecimal originalLat) { this.originalLat = originalLat; }
    public BigDecimal getCorrectedLng()                { return correctedLng; }
    public void setCorrectedLng(BigDecimal correctedLng) { this.correctedLng = correctedLng; }
    public BigDecimal getCorrectedLat()                { return correctedLat; }
    public void setCorrectedLat(BigDecimal correctedLat) { this.correctedLat = correctedLat; }
    public String getStatus()                          { return status; }
    public void setStatus(String status)               { this.status = status; }
    public Integer getApproverId()                     { return approverId; }
    public void setApproverId(Integer approverId)      { this.approverId = approverId; }
    public String getApproveReason()                   { return approveReason; }
    public void setApproveReason(String approveReason) { this.approveReason = approveReason; }
    public LocalDateTime getCreatedAt()                { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)  { this.createdAt = createdAt; }
    public LocalDateTime getApprovedAt()               { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
}
