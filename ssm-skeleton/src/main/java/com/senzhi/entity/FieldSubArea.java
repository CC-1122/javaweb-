package com.senzhi.entity;

import java.time.LocalDateTime;

/** 作业区分区实体 —— 对应 field_sub_area 表 */
public class FieldSubArea {
    private Integer subAreaId;
    private Integer areaId;
    private String  name;
    private String  boundaryJson;
    private Integer versionNo;
    private Integer status;
    private LocalDateTime createdAt;

    public FieldSubArea() {}

    public Integer getSubAreaId()                 { return subAreaId; }
    public void setSubAreaId(Integer subAreaId)  { this.subAreaId = subAreaId; }
    public Integer getAreaId()                    { return areaId; }
    public void setAreaId(Integer areaId)        { this.areaId = areaId; }
    public String getName()                       { return name; }
    public void setName(String name)              { this.name = name; }
    public String getBoundaryJson()               { return boundaryJson; }
    public void setBoundaryJson(String boundaryJson) { this.boundaryJson = boundaryJson; }
    public Integer getVersionNo()                { return versionNo; }
    public void setVersionNo(Integer versionNo)  { this.versionNo = versionNo; }
    public Integer getStatus()                   { return status; }
    public void setStatus(Integer status)        { this.status = status; }
    public LocalDateTime getCreatedAt()           { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
