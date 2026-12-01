package com.senzhi.entity;

import java.time.LocalDateTime;

/** 内容举报实体 —— 对应 community_report 表 */
public class CommunityReport {
    private Integer reportId;
    private String  targetType;
    private Integer targetId;
    private Integer reporterId;
    private String  reason;
    private Integer status;
    private Integer handlerId;
    private String  handleResult;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;

    public CommunityReport() {}

    public Integer getReportId()               { return reportId; }
    public void setReportId(Integer reportId) { this.reportId = reportId; }
    public String getTargetType()              { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()               { return targetId; }
    public void setTargetId(Integer targetId) { this.targetId = targetId; }
    public Integer getReporterId()             { return reporterId; }
    public void setReporterId(Integer reporterId) { this.reporterId = reporterId; }
    public String getReason()                  { return reason; }
    public void setReason(String reason)       { this.reason = reason; }
    public Integer getStatus()                 { return status; }
    public void setStatus(Integer status)      { this.status = status; }
    public Integer getHandlerId()              { return handlerId; }
    public void setHandlerId(Integer handlerId) { this.handlerId = handlerId; }
    public String getHandleResult()            { return handleResult; }
    public void setHandleResult(String handleResult) { this.handleResult = handleResult; }
    public LocalDateTime getHandledAt()        { return handledAt; }
    public void setHandledAt(LocalDateTime handledAt) { this.handledAt = handledAt; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
