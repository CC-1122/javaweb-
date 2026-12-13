package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 观察记录实体 —— 对应 biz_observation 表 */
// 用途：一条野外观察记录（物种 + 时间 + 地点 + 数量），是平台最核心的业务数据。
// 注意：无展示扩展字段，所有字段均对应 biz_observation 表列；列表页展示用 ObservationView。
// 作者：森知团队
public class BizObservation {
    // 观察记录主键，自增
    private Integer obsId;
    // 记录人（观察者）ID，对应 sys_user.user_id
    private Integer observerId;
    // 数据归属单位 ID，对应 org_organization.org_id，可空
    private Integer orgId;
    // 关联的野外任务 ID，对应 field_task.task_id；非任务采集时为 NULL
    private Integer taskId;
    // 作业区 ID，对应 field_work_area.area_id
    private Integer areaId;
    // 作业区分区 ID，对应 field_sub_area.sub_area_id
    private Integer subAreaId;
    // 走查点（样线/样点）ID，对应 field_survey_site.site_id
    private Integer siteId;
    /** 提交时任务的计划版本，用于核对是否基于最新计划采集 */
    private Integer taskVersion;
    // 物种 ID，对应 biz_species.species_id；为空表示尚未鉴定（待鉴定）
    private Integer speciesId;
    // 暂定名：鉴定前由记录人填写的临时中文名
    private String  tentativeName;
    // 观察日期（LocalDate，格式 yyyy-MM-dd）
    private LocalDate obsDate;
    // 观察到的个体数量，单位：只/株
    private Integer quantity;
    // 生境描述，如“常绿阔叶林林下”
    private String  habitat;
    // 行为描述，如“觅食”“鸣叫”“停栖”
    private String  behavior;
    // 实测经度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lng;
    // 实测纬度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal lat;
    /** 定位原始经度（手工补位前设备返回的坐标） */
    private BigDecimal rawLng;
    /** 定位原始纬度（手工补位前设备返回的坐标） */
    private BigDecimal rawLat;
    // 定位来源：GPS（设备定位）/ MAP（地图选点）/ MANUAL（手工填写）/ MOCK（演示用假坐标）
    private String  locSource;
    // 定位精度，单位：米（设备返回的 accuracy）
    private BigDecimal locPrecision;
    /** 手工补位原因，补位时必须填写 */
    private String  manualReason;
    /** 补位审批状态：0 无补位 / 1 待审批 / 2 已通过 / 3 已驳回 */
    private Integer fixStatus;
    // 备注/补充描述文本
    private String  description;
    // 数据公开范围：PRIVATE（仅本人）/ ORG（本单位可见）/ PUBLIC（公开）
    private String  publicScope;
    // 审核状态：0 待核实 / 1 已核实 / 2 已驳回
    private Integer auditStatus;
    // 逻辑删除标记：0 正常 / 1 已删除（查询时需过滤）
    private Integer deletedFlag;
    // 记录创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 记录最后更新时间（LocalDateTime）
    private LocalDateTime updatedAt;

    public BizObservation() {}

    public Integer getObsId()                 { return obsId; }
    public void setObsId(Integer obsId)      { this.obsId = obsId; }
    public Integer getObserverId()            { return observerId; }
    public void setObserverId(Integer observerId) { this.observerId = observerId; }
    public Integer getOrgId()                 { return orgId; }
    public void setOrgId(Integer orgId)      { this.orgId = orgId; }
    public Integer getTaskId()                { return taskId; }
    public void setTaskId(Integer taskId)    { this.taskId = taskId; }
    public Integer getAreaId()                { return areaId; }
    public void setAreaId(Integer areaId)    { this.areaId = areaId; }
    public Integer getSubAreaId()             { return subAreaId; }
    public void setSubAreaId(Integer subAreaId) { this.subAreaId = subAreaId; }
    public Integer getSiteId()                { return siteId; }
    public void setSiteId(Integer siteId)    { this.siteId = siteId; }
    public Integer getTaskVersion()            { return taskVersion; }
    public void setTaskVersion(Integer taskVersion) { this.taskVersion = taskVersion; }
    public Integer getSpeciesId()              { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public String getTentativeName()          { return tentativeName; }
    public void setTentativeName(String tentativeName) { this.tentativeName = tentativeName; }
    public LocalDate getObsDate()             { return obsDate; }
    public void setObsDate(LocalDate obsDate) { this.obsDate = obsDate; }
    public Integer getQuantity()              { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getHabitat()                { return habitat; }
    public void setHabitat(String habitat)    { this.habitat = habitat; }
    public String getBehavior()               { return behavior; }
    public void setBehavior(String behavior)  { this.behavior = behavior; }
    public BigDecimal getLng()                { return lng; }
    public void setLng(BigDecimal lng)        { this.lng = lng; }
    public BigDecimal getLat()                { return lat; }
    public void setLat(BigDecimal lat)        { this.lat = lat; }
    public BigDecimal getRawLng()              { return rawLng; }
    public void setRawLng(BigDecimal rawLng)   { this.rawLng = rawLng; }
    public BigDecimal getRawLat()              { return rawLat; }
    public void setRawLat(BigDecimal rawLat)   { this.rawLat = rawLat; }
    public String getManualReason()            { return manualReason; }
    public void setManualReason(String manualReason) { this.manualReason = manualReason; }
    public Integer getFixStatus()               { return fixStatus; }
    public void setFixStatus(Integer fixStatus) { this.fixStatus = fixStatus; }
    public String getLocSource()              { return locSource; }
    public void setLocSource(String locSource) { this.locSource = locSource; }
    public BigDecimal getLocPrecision()       { return locPrecision; }
    public void setLocPrecision(BigDecimal locPrecision) { this.locPrecision = locPrecision; }
    public String getDescription()            { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPublicScope()            { return publicScope; }
    public void setPublicScope(String publicScope) { this.publicScope = publicScope; }
    public Integer getAuditStatus()           { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public Integer getDeletedFlag()            { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()       { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
