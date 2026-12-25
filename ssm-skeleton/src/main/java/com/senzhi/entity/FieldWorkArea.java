package com.senzhi.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 作业区实体 —— 对应 field_work_area 表 */
// 用途：一次野外作业的地理范围（多边形/圆/矩形），任务与观察均归属到作业区。
// 注意：无展示扩展字段，所有字段均对应 field_work_area 表列。
// 作者：森知团队
public class FieldWorkArea {
    // 作业区主键，自增
    private Integer areaId;
    // 所属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 作业区名称
    private String  name;
    // 作业区类型（自定义分类，如“保护区”“湿地公园”）
    private String  type;
    // 生境类型，如“常绿阔叶林”
    private String  habitat;
    // 行政区划，如“浙江省杭州市西湖区”
    private String  adminDiv;
    // 中心点经度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal centerLng;
    // 中心点纬度（WGS84 十进制度，保留 8 位小数）
    private BigDecimal centerLat;
    // 边界类型：POLYGON（多边形）/ CIRCLE（圆）/ RECT（矩形）
    private String  boundaryType;
    // 边界 JSON（顶点数组，或圆心+半径）
    private String  boundaryJson;
    // 边界版本号，从 1 开始，每次修改边界 +1
    private Integer versionNo;
    // 状态：1 启用 / 0 停用
    private Integer status;
    // 创建人 ID，对应 sys_user.user_id
    private Integer creatorId;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 最后更新时间（LocalDateTime）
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
