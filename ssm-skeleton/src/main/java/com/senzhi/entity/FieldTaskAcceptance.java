package com.senzhi.entity;

import java.time.LocalDateTime;

/** 任务成果验收记录 —— 对应 field_task_acceptance 表 */
// 用途：任务完成后由负责人/管理员做的成果验收，记录是否通过及统计指标。
// 注意：无展示扩展字段，所有字段均对应 field_task_acceptance 表列。
// 作者：森知团队
public class FieldTaskAcceptance {
    // 验收记录主键，自增
    private Integer acceptanceId;
    // 被验收任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 验收所针对的计划版本号（与快照版本对齐）
    private Integer planVersion;
    // 验收结论：PASS（通过）/ REJECT（不通过）
    private String  result;
    // 验收意见/不通过原因
    private String  reason;
    // 验收操作人 ID，对应 sys_user.user_id
    private Integer operatorId;
    // 计划必到点数（快照统计），单位：个
    private Integer requiredPoints;
    // 实际到达点数，单位：个
    private Integer visitedPoints;
    // 已批准的例外数（定位补位、漏点说明等），单位：个
    private Integer approvedExceptions;
    // 材料是否达标：1 达标 / 0 不达标
    private Integer materialOk;
    // 验收时间（LocalDateTime）
    private LocalDateTime createdAt;

    public FieldTaskAcceptance() {}

    public Integer getAcceptanceId()                   { return acceptanceId; }
    public void setAcceptanceId(Integer acceptanceId)  { this.acceptanceId = acceptanceId; }
    public Integer getTaskId()                         { return taskId; }
    public void setTaskId(Integer taskId)              { this.taskId = taskId; }
    public Integer getPlanVersion()                    { return planVersion; }
    public void setPlanVersion(Integer planVersion)    { this.planVersion = planVersion; }
    public String getResult()                          { return result; }
    public void setResult(String result)               { this.result = result; }
    public String getReason()                          { return reason; }
    public void setReason(String reason)               { this.reason = reason; }
    public Integer getOperatorId()                     { return operatorId; }
    public void setOperatorId(Integer operatorId)      { this.operatorId = operatorId; }
    public Integer getRequiredPoints()                 { return requiredPoints; }
    public void setRequiredPoints(Integer requiredPoints) { this.requiredPoints = requiredPoints; }
    public Integer getVisitedPoints()                  { return visitedPoints; }
    public void setVisitedPoints(Integer visitedPoints) { this.visitedPoints = visitedPoints; }
    public Integer getApprovedExceptions()             { return approvedExceptions; }
    public void setApprovedExceptions(Integer v)       { this.approvedExceptions = v; }
    public Integer getMaterialOk()                     { return materialOk; }
    public void setMaterialOk(Integer materialOk)      { this.materialOk = materialOk; }
    public LocalDateTime getCreatedAt()                { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)  { this.createdAt = createdAt; }
}
