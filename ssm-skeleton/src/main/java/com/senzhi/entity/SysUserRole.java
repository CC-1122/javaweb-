package com.senzhi.entity;

import java.time.LocalDateTime;

/** 用户角色关联实体 —— 对应 sys_user_role 表 */
// 用途：用户与角色的多对多关联，授权一次插入一条。
// 注意：无展示扩展字段，所有字段均对应 sys_user_role 表列。
// 作者：森知团队
public class SysUserRole {
    // 关联记录主键，自增
    private Integer id;
    // 被授权用户 ID，对应 sys_user.user_id
    private Integer userId;
    // 授予的角色 ID，对应 sys_role.role_id
    private Integer roleId;
    // 授权人 ID，对应 sys_user.user_id
    private Integer assignedBy;
    // 授权时间（LocalDateTime）
    private LocalDateTime assignedAt;

    public SysUserRole() {}

    public Integer getId()          { return id; }
    public void setId(Integer id)   { this.id = id; }
    public Integer getUserId()     { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public Integer getRoleId()     { return roleId; }
    public void setRoleId(Integer roleId) { this.roleId = roleId; }
    public Integer getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Integer assignedBy) { this.assignedBy = assignedBy; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
}
