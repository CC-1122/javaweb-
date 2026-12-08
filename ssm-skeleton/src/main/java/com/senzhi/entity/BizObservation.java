package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 观察记录实体 —— 对应 biz_observation 表 */
public class BizObservation {
    private Integer obsId;
    private Integer observerId;
    private Integer orgId;
    private Integer taskId;
    private Integer areaId;
    private Integer subAreaId;
    private Integer siteId;
    /** 提交时任务的计划版本，用于核对是否基于最新计划采集 */
    private Integer taskVersion;
    private Integer speciesId;
    private String  tentativeName;
    private LocalDate obsDate;
    private Integer quantity;
    private String  habitat;
    private String  behavior;
    private BigDecimal lng;
    private BigDecimal lat;
    /** 定位原始经度（手工补位前设备返回的坐标） */
    private BigDecimal rawLng;
    /** 定位原始纬度（手工补位前设备返回的坐标） */
    private BigDecimal rawLat;
    private String  locSource;
    private BigDecimal locPrecision;
    /** 手工补位原因，补位时必须填写 */
    private String  manualReason;
    /** 补位审批状态：0 无补位 / 1 待审批 / 2 已通过 / 3 已驳回 */
    private Integer fixStatus;
    private String  description;
    private String  publicScope;
    private Integer auditStatus;
    private Integer deletedFlag;
    private LocalDateTime createdAt;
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
