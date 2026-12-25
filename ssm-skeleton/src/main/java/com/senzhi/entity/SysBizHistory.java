package com.senzhi.entity;

import java.time.LocalDateTime;

/** 业务状态变更历史实体 —— 对应 sys_biz_history 表 */
// 用途：业务对象状态流转的流水账（任务、问题、帖子等），用于展示“操作轨迹”。
// 注意：无展示扩展字段，所有字段均对应 sys_biz_history 表列。
// 作者：森知团队
public class SysBizHistory {
    // 历史记录主键，自增（bigint）
    private Long    historyId;
    // 业务对象类型（如 TASK / QUESTION / POST / OBSERVATION）
    private String  targetType;
    // 业务对象主键，指向由 targetType 指定的那张表
    private Integer targetId;
    // 变更前状态值（保留原始英文枚举，如 DRAFT）
    private String  oldStatus;
    // 变更后状态值（保留原始英文枚举，如 IN_PROGRESS）
    private String  newStatus;
    // 操作人 ID，对应 sys_user.user_id
    private Integer operatorId;
    // 实际操作身份 ID（同一账号可切换身份操作）
    private Integer identityId;
    // 变更原因/备注
    private String  reason;
    // 变更时间（LocalDateTime）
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
