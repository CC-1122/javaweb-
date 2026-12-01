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
    private Integer speciesId;
    private String  tentativeName;
    private LocalDate obsDate;
    private Integer quantity;
    private String  habitat;
    private String  behavior;
    private BigDecimal lng;
    private BigDecimal lat;
    private String  locSource;
    private BigDecimal locPrecision;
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
