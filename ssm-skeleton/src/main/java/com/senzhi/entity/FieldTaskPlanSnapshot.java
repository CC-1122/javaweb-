package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务计划快照 —— 对应 field_task_plan_snapshot 表 */
// 用途：任务计划发布时的一份不可变快照（边界、范围、执行方式、计划点数量），用于事后核对执行依据。
// 注意：无展示扩展字段，所有字段均对应 field_task_plan_snapshot 表列。
// 作者：森知团队
public class FieldTaskPlanSnapshot {
    // 快照主键，自增
    private Integer snapshotId;
    // 所属任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 该快照对应的计划版本号
    private Integer planVersion;
    // 作业区 ID，对应 field_work_area.area_id
    private Integer areaId;
    // 作业区分区 ID，可空
    private Integer subAreaId;
    // 作业区边界类型：POLYGON（多边形）/ CIRCLE（圆）/ RECT（矩形）
    private String  boundaryType;
    // 发布时锁定的作业区边界 JSON
    private String  boundaryJson;
    // 发布时锁定的分区边界 JSON
    private String  subAreaBoundaryJson;
    // 作业区中心点经度（WGS84 十进制度）
    private BigDecimal centerLng;
    // 作业区中心点纬度（WGS84 十进制度）
    private BigDecimal centerLat;
    // 范围类型：FULL_AREA / SUB_AREA / CUSTOM
    private String  scopeType;
    // 自定义范围边界 JSON（scopeType=CUSTOM 时使用）
    private String  scopeJson;
    // 执行方式快照：GROUND（地面人工）/ DRONE（无人机）
    private String  execMethod;
    // 快照下来的调查目标描述
    private String  surveyGoal;
    // 快照下来的材料要求
    private String  materialReq;
    // 本快照包含的计划点数量，单位：个
    private Integer pointCount;
    // 计划发布人 ID，对应 sys_user.user_id
    private Integer publishedBy;
    // 计划发布时间（LocalDateTime）
    private LocalDateTime publishedAt;

    public FieldTaskPlanSnapshot() {}

    public Integer getSnapshotId()                     { return snapshotId; }
    public void setSnapshotId(Integer snapshotId)      { this.snapshotId = snapshotId; }
    public Integer getTaskId()                         { return taskId; }
    public void setTaskId(Integer taskId)              { this.taskId = taskId; }
    public Integer getPlanVersion()                    { return planVersion; }
    public void setPlanVersion(Integer planVersion)    { this.planVersion = planVersion; }
    public Integer getAreaId()                         { return areaId; }
    public void setAreaId(Integer areaId)              { this.areaId = areaId; }
    public Integer getSubAreaId()                      { return subAreaId; }
    public void setSubAreaId(Integer subAreaId)        { this.subAreaId = subAreaId; }
    public String getBoundaryType()                    { return boundaryType; }
    public void setBoundaryType(String boundaryType)   { this.boundaryType = boundaryType; }
    public String getBoundaryJson()                    { return boundaryJson; }
    public void setBoundaryJson(String boundaryJson)   { this.boundaryJson = boundaryJson; }
    public String getSubAreaBoundaryJson()             { return subAreaBoundaryJson; }
    public void setSubAreaBoundaryJson(String v)       { this.subAreaBoundaryJson = v; }
    public BigDecimal getCenterLng()                   { return centerLng; }
    public void setCenterLng(BigDecimal centerLng)     { this.centerLng = centerLng; }
    public BigDecimal getCenterLat()                   { return centerLat; }
    public void setCenterLat(BigDecimal centerLat)     { this.centerLat = centerLat; }
    public String getScopeType()                       { return scopeType; }
    public void setScopeType(String scopeType)         { this.scopeType = scopeType; }
    public String getScopeJson()                       { return scopeJson; }
    public void setScopeJson(String scopeJson)         { this.scopeJson = scopeJson; }
    public String getExecMethod()                      { return execMethod; }
    public void setExecMethod(String execMethod)       { this.execMethod = execMethod; }
    public String getSurveyGoal()                      { return surveyGoal; }
    public void setSurveyGoal(String surveyGoal)       { this.surveyGoal = surveyGoal; }
    public String getMaterialReq()                     { return materialReq; }
    public void setMaterialReq(String materialReq)     { this.materialReq = materialReq; }
    public Integer getPointCount()                     { return pointCount; }
    public void setPointCount(Integer pointCount)      { this.pointCount = pointCount; }
    public Integer getPublishedBy()                    { return publishedBy; }
    public void setPublishedBy(Integer publishedBy)    { this.publishedBy = publishedBy; }
    public LocalDateTime getPublishedAt()              { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
}
