package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务计划快照 —— 对应 field_task_plan_snapshot 表 */
public class FieldTaskPlanSnapshot {
    private Integer snapshotId;
    private Integer taskId;
    private Integer planVersion;
    private Integer areaId;
    private Integer subAreaId;
    private String  boundaryType;
    private String  boundaryJson;
    private String  subAreaBoundaryJson;
    private BigDecimal centerLng;
    private BigDecimal centerLat;
    private String  scopeType;
    private String  scopeJson;
    private String  execMethod;
    private String  surveyGoal;
    private String  materialReq;
    private Integer pointCount;
    private Integer publishedBy;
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
