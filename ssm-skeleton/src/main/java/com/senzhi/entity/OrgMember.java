package com.senzhi.entity;

import java.time.LocalDateTime;

/** 单位成员实体 —— 对应 org_member 表 */
public class OrgMember {
    private String realName;
    private String username;
    private Integer id;
    private Integer orgId;
    private Integer userId;
    private String  duty;
    private Integer status;
    private LocalDateTime joinedAt;

    public OrgMember() {}

    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Integer getId()              { return id; }
    public void setId(Integer id)       { this.id = id; }
    public Integer getOrgId()           { return orgId; }
    public void setOrgId(Integer orgId) { this.orgId = orgId; }
    public Integer getUserId()          { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getDuty()             { return duty; }
    public void setDuty(String duty)    { this.duty = duty; }
    public Integer getStatus()          { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getJoinedAt()  { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
}
