package com.senzhi.entity;

import java.math.BigDecimal;

/** 样线与样点实体 —— 对应 field_survey_site 表 */
// 用途：野外任务下的样线、样点与无人机起降点定义，是执行与验收的考核单元。
// 注意：无展示扩展字段，所有字段均对应 field_survey_site 表列。
// 作者：森知团队
public class FieldSurveySite {
    // 样线/样点主键，自增
    private Integer siteId;
    // 所属任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 父节点 ID：样点的父节点为其所属样线；样线本身为 NULL
    private Integer parentId;
    // 名称（如“样线1”“样点1-1”）
    private String  name;
    // 类型：TRANSECT_LINE（样线）/ SAMPLE_POINT（样点）/ TAKEOFF（无人机起降点）
    private String  siteType;
    // 中心点经度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lng;
    // 中心点纬度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lat;
    // 到达判定半径，单位：米（默认 30，进入该范围即视为到达）
    private Integer radiusM;
    // 该点最低照片数要求，单位：张
    private Integer minPhoto;
    // 是否必到：1 必到 / 0 选做
    private Integer required;
    // 调查顺序号，值越小越先执行
    private Integer surveyOrder;
    // 备注说明
    private String  note;

    public FieldSurveySite() {}

    public Integer getSiteId()                   { return siteId; }
    public void setSiteId(Integer siteId)        { this.siteId = siteId; }
    public Integer getTaskId()                  { return taskId; }
    public void setTaskId(Integer taskId)        { this.taskId = taskId; }
    public Integer getParentId()                 { return parentId; }
    public void setParentId(Integer parentId)    { this.parentId = parentId; }
    public String getName()                      { return name; }
    public void setName(String name)             { this.name = name; }
    public String getSiteType()                  { return siteType; }
    public void setSiteType(String siteType)     { this.siteType = siteType; }
    public BigDecimal getLng()                   { return lng; }
    public void setLng(BigDecimal lng)           { this.lng = lng; }
    public BigDecimal getLat()                   { return lat; }
    public void setLat(BigDecimal lat)           { this.lat = lat; }
    public Integer getRadiusM()                  { return radiusM; }
    public void setRadiusM(Integer radiusM)      { this.radiusM = radiusM; }
    public Integer getMinPhoto()                { return minPhoto; }
    public void setMinPhoto(Integer minPhoto)    { this.minPhoto = minPhoto; }
    public Integer getRequired()                 { return required; }
    public void setRequired(Integer required)    { this.required = required; }
    public Integer getSurveyOrder()              { return surveyOrder; }
    public void setSurveyOrder(Integer surveyOrder) { this.surveyOrder = surveyOrder; }
    public String getNote()                      { return note; }
    public void setNote(String note)              { this.note = note; }
}
