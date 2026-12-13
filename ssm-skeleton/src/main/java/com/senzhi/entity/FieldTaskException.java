package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务例外/手工补位审批 —— 对应 field_task_exception 表 */
// 用途：外业执行中的例外申请（定位补位、漏点说明等）及其审批结果。
// 注意：无展示扩展字段，所有字段均对应 field_task_exception 表列。
// 作者：森知团队
public class FieldTaskException {
    // 例外记录主键，自增
    private Integer exceptionId;
    // 所属任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 关联的计划点 ID，对应 field_task_plan_point / field_survey_site
    private Integer siteId;
    // 提交例外的执行人 ID，对应 sys_user.user_id
    private Integer executorId;
    // 例外类型：LOCATION_REPAIR（定位补位）/ MISSED_POINT（漏点说明）/ OTHER（其他）
    private String  exceptionType;
    // 申请原因（补位时必填，最长 500 字）
    private String  reason;
    // 设备原始定位经度（补位前，WGS84 十进制度）
    private BigDecimal originalLng;
    // 设备原始定位纬度（补位前，WGS84 十进制度）
    private BigDecimal originalLat;
    // 人工修正后的经度（WGS84 十进制度）
    private BigDecimal correctedLng;
    // 人工修正后的纬度（WGS84 十进制度）
    private BigDecimal correctedLat;
    // 审批状态：PENDING（待审批）/ APPROVED（已通过）/ REJECTED（已驳回）
    private String  status;
    // 审批人 ID，对应 sys_user.user_id
    private Integer approverId;
    // 审批意见
    private String  approveReason;
    // 提交时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 审批时间，未审批时为空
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
