package com.senzhi.entity;

import java.time.LocalDateTime;

/** 单位实体 —— 对应 org_organization 表 */
// 用途：入驻单位（保护区、科研院所、企业）的档案，是数据归属与权限隔离的边界。
// 注意：无展示扩展字段，所有字段均对应 org_organization 表列。
// 作者：森知团队
public class OrgOrganization {
    // 单位主键，自增
    private Integer orgId;
    // 单位名称
    private String  name;
    // 单位简介（最长 500 字）
    private String  description;
    // 联系人姓名
    private String  contactName;
    // 联系电话（字符串，含区号/手机号）
    private String  contactPhone;
    // 状态：1 启用 / 0 停用
    private Integer status;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;

    public OrgOrganization() {}

    public Integer getOrgId()               { return orgId; }
    public void setOrgId(Integer orgId)     { this.orgId = orgId; }
    public String getName()                 { return name; }
    public void setName(String name)        { this.name = name; }
    public String getDescription()          { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getContactName()          { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getContactPhone()         { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public Integer getStatus()              { return status; }
    public void setStatus(Integer status)   { this.status = status; }
    public LocalDateTime getCreatedAt()     { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Integer getDeletedFlag()         { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
}
