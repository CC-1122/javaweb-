package com.senzhi.entity;

import java.time.LocalDateTime;

/** 作业区分区实体 —— 对应 field_sub_area 表 */
// 用途：作业区（field_work_area）内部再划分的调查分区，边界可版本化。
// 注意：无展示扩展字段，所有字段均对应 field_sub_area 表列。
// 作者：森知团队
public class FieldSubArea {
    // 分区主键，自增
    private Integer subAreaId;
    // 所属作业区 ID，对应 field_work_area.area_id
    private Integer areaId;
    // 分区名称
    private String  name;
    // 分区边界 JSON（顶点数组或圆心+半径），用于地图绘制与判点
    private String  boundaryJson;
    // 边界版本号，从 1 开始，每次修改边界 +1
    private Integer versionNo;
    // 状态：1 启用 / 0 停用
    private Integer status;
    // 创建时间（LocalDateTime）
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
