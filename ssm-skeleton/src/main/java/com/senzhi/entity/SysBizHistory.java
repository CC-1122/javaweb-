package com.senzhi.entity;

import java.time.LocalDateTime;

/** 业务状态变更历史实体 —— 对应 sys_biz_history 表 */
public class SysBizHistory {
    private Long    historyId;
    private String  targetType;
    private Integer targetId;
    private String  oldStatus;
    private String  newStatus;
    private Integer operatorId;
    private Integer identityId;
    private String  reason;
    private LocalDateTime createdAt;

    public SysBizHistory() {}

    public Long getHistoryId()                { return historyId; }
    public void setHistoryId(Long historyId)  { this.historyId = historyId; }
    public String getTargetType()              { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()               { return targetId; }
    public void setTargetId(Integer targetId) { this.targetId = targetId; }
    public String getOldStatus()               { return oldStatus; }
    public void setOldStatus(String oldStatus) { this.oldStatus = oldStatus; }
    public String getNewStatus()               { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
    public Integer getOperatorId()             { return operatorId; }
    public void setOperatorId(Integer operatorId) { this.operatorId = operatorId; }
    public Integer getIdentityId()             { return identityId; }
    public void setIdentityId(Integer identityId) { this.identityId = identityId; }
    public String getReason()                  { return reason; }
    public void setReason(String reason)       { this.reason = reason; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
