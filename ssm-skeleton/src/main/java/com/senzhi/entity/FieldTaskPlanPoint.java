package com.senzhi.entity;

import java.math.BigDecimal;

/** 快照计划点/样线 —— 对应 field_task_plan_point 表 */
public class FieldTaskPlanPoint {
    private Integer planPointId;
    private Integer snapshotId;
    private Integer siteId;
    private Integer parentId;
    private String  name;
    private String  siteType;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer radiusM;
    private Integer minPhoto;
    private Integer required;
    private Integer surveyOrder;
    private String  note;

    public FieldTaskPlanPoint() {}

    public Integer getPlanPointId()                    { return planPointId; }
    public void setPlanPointId(Integer planPointId)    { this.planPointId = planPointId; }
    public Integer getSnapshotId()                     { return snapshotId; }
    public void setSnapshotId(Integer snapshotId)      { this.snapshotId = snapshotId; }
    public Integer getSiteId()                         { return siteId; }
    public void setSiteId(Integer siteId)              { this.siteId = siteId; }
    public Integer getParentId()                       { return parentId; }
    public void setParentId(Integer parentId)          { this.parentId = parentId; }
    public String getName()                            { return name; }
    public void setName(String name)                   { this.name = name; }
    public String getSiteType()                        { return siteType; }
    public void setSiteType(String siteType)           { this.siteType = siteType; }
    public BigDecimal getLng()                         { return lng; }
    public void setLng(BigDecimal lng)                 { this.lng = lng; }
    public BigDecimal getLat()                         { return lat; }
    public void setLat(BigDecimal lat)                 { this.lat = lat; }
    public Integer getRadiusM()                        { return radiusM; }
    public void setRadiusM(Integer radiusM)            { this.radiusM = radiusM; }
    public Integer getMinPhoto()                       { return minPhoto; }
    public void setMinPhoto(Integer minPhoto)          { this.minPhoto = minPhoto; }
    public Integer getRequired()                       { return required; }
    public void setRequired(Integer required)          { this.required = required; }
    public Integer getSurveyOrder()                    { return surveyOrder; }
    public void setSurveyOrder(Integer surveyOrder)    { this.surveyOrder = surveyOrder; }
    public String getNote()                            { return note; }
    public void setNote(String note)                   { this.note = note; }
}
