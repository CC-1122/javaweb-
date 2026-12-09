package com.senzhi.entity;

import java.time.LocalDateTime;

/** 任务成果验收记录 —— 对应 field_task_acceptance 表 */
public class FieldTaskAcceptance {
    private Integer acceptanceId;
    private Integer taskId;
    private Integer planVersion;
    private String  result;
    private String  reason;
    private Integer operatorId;
    private Integer requiredPoints;
    private Integer visitedPoints;
    private Integer approvedExceptions;
    private Integer materialOk;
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
