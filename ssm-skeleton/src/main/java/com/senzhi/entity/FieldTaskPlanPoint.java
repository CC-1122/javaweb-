package com.senzhi.entity;

import java.math.BigDecimal;

/** 快照计划点/样线 —— 对应 field_task_plan_point 表 */
// 用途：任务计划快照中的计划点/样线副本，发布计划时从 field_survey_site 复制而来，保证执行期间计划不被改动。
// 注意：无展示扩展字段，所有字段均对应 field_task_plan_point 表列。
// 作者：森知团队
public class FieldTaskPlanPoint {
    // 计划点主键，自增
    private Integer planPointId;
    // 所属计划快照 ID，对应 field_task_plan_snapshot.snapshot_id
    private Integer snapshotId;
    // 来源样点 ID，对应 field_survey_site.site_id（复制来源）
    private Integer siteId;
    // 所属样线（快照内的 plan_point_id）；样线本身为 NULL
    private Integer parentId;
    // 名称（如“样线1”“样点1-1”）
    private String  name;
    // 类型：TRANSECT_LINE（样线）/ SAMPLE_POINT（样点）/ TAKEOFF（无人机起降点）
    private String  siteType;
    // 经度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lng;
    // 纬度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lat;
    // 到达判定半径，单位：米
    private Integer radiusM;
    // 最低照片数要求，单位：张
    private Integer minPhoto;
    // 是否必到：1 必到 / 0 选做
    private Integer required;
    // 调查顺序号，值越小越先
    private Integer surveyOrder;
    // 备注说明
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
