package com.senzhi.entity;

import java.time.LocalDateTime;

/** 野外调查任务实体 —— 对应 field_task 表 */
public class FieldTask {
    private Integer taskId;
    private Integer projectId;
    private Integer areaId;
    private Integer subAreaId;
    private String  taskNo;
    private String  name;
    private String  execMethod;
    private Integer targetId;
    private String  surveyGoal;
    private Integer priority;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer leaderId;
    private Integer executorId;
    private String  scopeType;
    private String  scopeJson;
    private Integer planVersion;
    private String  materialReq;
    private String  status;
    private String  cancelReason;
    private Integer deletedFlag;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public FieldTask() {}

    public Integer getTaskId()                  { return taskId; }
    public void setTaskId(Integer taskId)      { this.taskId = taskId; }
    public Integer getProjectId()               { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }
    public Integer getAreaId()                  { return areaId; }
    public void setAreaId(Integer areaId)      { this.areaId = areaId; }
    public Integer getSubAreaId()               { return subAreaId; }
    public void setSubAreaId(Integer subAreaId) { this.subAreaId = subAreaId; }
    public String getTaskNo()                   { return taskNo; }
    public void setTaskNo(String taskNo)        { this.taskNo = taskNo; }
    public String getName()                     { return name; }
    public void setName(String name)            { this.name = name; }
    public String getExecMethod()               { return execMethod; }
    public void setExecMethod(String execMethod) { this.execMethod = execMethod; }
    public Integer getTargetId()                { return targetId; }
    public void setTargetId(Integer targetId)   { this.targetId = targetId; }
    public String getSurveyGoal()               { return surveyGoal; }
    public void setSurveyGoal(String surveyGoal) { this.surveyGoal = surveyGoal; }
    public Integer getPriority()                { return priority; }
    public void setPriority(Integer priority)   { this.priority = priority; }
    public LocalDateTime getStartTime()         { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime()           { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Integer getLeaderId()                { return leaderId; }
    public void setLeaderId(Integer leaderId)   { this.leaderId = leaderId; }
    public Integer getExecutorId()              { return executorId; }
    public void setExecutorId(Integer executorId) { this.executorId = executorId; }
    public String getScopeType()                { return scopeType; }
    public void setScopeType(String scopeType)  { this.scopeType = scopeType; }
    public String getScopeJson()                { return scopeJson; }
    public void setScopeJson(String scopeJson)  { this.scopeJson = scopeJson; }
    public Integer getPlanVersion()             { return planVersion; }
    public void setPlanVersion(Integer planVersion) { this.planVersion = planVersion; }
    public String getMaterialReq()              { return materialReq; }
    public void setMaterialReq(String materialReq) { this.materialReq = materialReq; }
    public String getStatus()                   { return status; }
    public void setStatus(String status)        { this.status = status; }
    public String getCancelReason()             { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public Integer getDeletedFlag()             { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()         { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
