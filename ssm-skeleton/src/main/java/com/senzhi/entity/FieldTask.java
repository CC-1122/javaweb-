package com.senzhi.entity;

import java.time.LocalDateTime;

/** 野外调查任务实体 —— 对应 field_task 表 */
// 用途：野外调查任务（一次可执行的外业作业），是执行、采集与验收的核心对象。
// 注意：无展示扩展字段，所有字段均对应 field_task 表列。
// 作者：森知团队
public class FieldTask {
    // 任务主键，自增
    private Integer taskId;
    // 所属项目 ID，对应 field_project.project_id
    private Integer projectId;
    // 作业区 ID，对应 field_work_area.area_id
    private Integer areaId;
    // 作业区分区 ID，可空
    private Integer subAreaId;
    // 任务编号（唯一业务单号）
    private String  taskNo;
    // 任务名称
    private String  name;
    // 执行方式：GROUND（地面人工）/ DRONE（无人机）
    private String  execMethod;
    // 目标物种 ID（biz_species.species_id）；NULL 表示以“待鉴定”为目的
    private Integer targetId;
    // 调查目标描述（最长 500 字）
    private String  surveyGoal;
    // 优先级：1 高 / 2 中 / 3 低
    private Integer priority;
    // 计划开始时间（LocalDateTime）
    private LocalDateTime startTime;
    // 计划结束时间（LocalDateTime）
    private LocalDateTime endTime;
    // 任务负责人 ID，对应 sys_user.user_id
    private Integer leaderId;
    // 执行人 ID，对应 sys_user.user_id
    private Integer executorId;
    // 范围类型：FULL_AREA（整个作业区）/ SUB_AREA（指定分区）/ CUSTOM（自定义边界）
    private String  scopeType;
    // 自定义范围边界 JSON（scopeType=CUSTOM 时使用）
    private String  scopeJson;
    // 计划版本号，发布或调整计划时 +1；观察记录用它校验是否基于最新计划
    private Integer planVersion;
    // 材料要求（需携带的设备/耗材说明）
    private String  materialReq;
    // 状态：DRAFT（草稿）/ TO_ACCEPT（待接单）/ TO_START（待开始）/ IN_PROGRESS（进行中）/ TO_ACCEPTANCE（待验收）/ NEED_FIX（需整改）/ COMPLETED（已完成）/ CANCELLED（已取消）
    private String  status;
    // 取消原因（status=CANCELLED 时填写）
    private String  cancelReason;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 最后更新时间（LocalDateTime）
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
