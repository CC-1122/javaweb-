package com.senzhi.entity;

import java.time.LocalDateTime;

/** 单位成员实体 —— 对应 org_member 表 */
// 用途：单位（org_organization）与用户（sys_user）的成员关系，含职责与在岗状态。
// 注意：realName、username 为展示扩展字段（JOIN sys_user 得到），其余字段均对应 org_member 表列。
// 作者：森知团队
public class OrgMember {
    // 展示扩展字段：成员真实姓名，由查询 JOIN sys_user 填充，非表字段
    private String realName;
    // 展示扩展字段：成员登录名，由查询 JOIN sys_user 填充，非表字段
    private String username;
    // 成员记录主键，自增
    private Integer id;
    // 所属单位 ID，对应 org_organization.org_id
    private Integer orgId;
    // 成员用户 ID，对应 sys_user.user_id（同一单位内唯一）
    private Integer userId;
    // 职责：管理者 / 作业人员
    private String  duty;
    // 状态：1 在岗/启用 / 0 已移出/停用
    private Integer status;
    // 加入单位的时间（LocalDateTime）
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
