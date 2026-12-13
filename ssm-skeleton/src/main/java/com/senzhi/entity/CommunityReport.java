package com.senzhi.entity;

import java.time.LocalDateTime;

/** 内容举报实体 —— 对应 community_report 表 */
// 用途：用户对社区帖子/评论的举报工单。
// 注意：无展示扩展字段，所有字段均对应 community_report 表列。
// 作者：森知团队
public class CommunityReport {
    // 举报记录主键，自增
    private Integer reportId;
    // 举报对象类型：POST（帖子）/ COMMENT（评论）
    private String  targetType;
    // 举报对象主键，指向由 targetType 指定的那张表
    private Integer targetId;
    // 举报人 ID，对应 sys_user.user_id
    private Integer reporterId;
    // 举报理由（最长 500 字）
    private String  reason;
    // 处理状态：0 处理中 / 1 已处理
    private Integer status;
    // 处理人 ID，对应 sys_user.user_id
    private Integer handlerId;
    // 处理结果说明（如“已删除”“已警告”）
    private String  handleResult;
    // 处理完成时间，未处理时为空
    private LocalDateTime handledAt;
    // 举报时间（LocalDateTime）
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
