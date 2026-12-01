package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 作业区实体 —— 对应 field_work_area 表 */
public class FieldWorkArea {
    private Integer areaId;
    private Integer orgId;
    private String  name;
    private String  type;
    private String  habitat;
    private String  adminDiv;
    private BigDecimal centerLng;
    private BigDecimal centerLat;
    private String  boundaryType;
    private String  boundaryJson;
    private Integer versionNo;
    private Integer status;
    private Integer creatorId;
    private Integer deletedFlag;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public FieldWorkArea() {}

    public Integer getAreaId()                 { return areaId; }
    public void setAreaId(Integer areaId)      { this.areaId = areaId; }
    public Integer getOrgId()                  { return orgId; }
    public void setOrgId(Integer orgId)        { this.orgId = orgId; }
    public String getName()                    { return name; }
    public void setName(String name)           { this.name = name; }
    public String getType()                    { return type; }
    public void setType(String type)           { this.type = type; }
    public String getHabitat()                 { return habitat; }
    public void setHabitat(String habitat)     { this.habitat = habitat; }
    public String getAdminDiv()                { return adminDiv; }
    public void setAdminDiv(String adminDiv)   { this.adminDiv = adminDiv; }
    public BigDecimal getCenterLng()           { return centerLng; }
    public void setCenterLng(BigDecimal centerLng) { this.centerLng = centerLng; }
    public BigDecimal getCenterLat()           { return centerLat; }
    public void setCenterLat(BigDecimal centerLat) { this.centerLat = centerLat; }
    public String getBoundaryType()            { return boundaryType; }
    public void setBoundaryType(String boundaryType) { this.boundaryType = boundaryType; }
    public String getBoundaryJson()            { return boundaryJson; }
    public void setBoundaryJson(String boundaryJson) { this.boundaryJson = boundaryJson; }
    public Integer getVersionNo()              { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }
    public Integer getStatus()                 { return status; }
    public void setStatus(Integer status)      { this.status = status; }
    public Integer getCreatorId()              { return creatorId; }
    public void setCreatorId(Integer creatorId) { this.creatorId = creatorId; }
    public Integer getDeletedFlag()            { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()         { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
