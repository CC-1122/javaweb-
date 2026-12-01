package com.senzhi.entity;

import java.time.LocalDateTime;

/** 单位实体 —— 对应 org_organization 表 */
public class OrgOrganization {
    private Integer orgId;
    private String  name;
    private String  description;
    private String  contactName;
    private String  contactPhone;
    private Integer status;
    private LocalDateTime createdAt;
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
