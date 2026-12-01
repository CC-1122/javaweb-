package com.senzhi.entity;

import java.time.LocalDateTime;

/** 用户角色关联实体 —— 对应 sys_user_role 表 */
public class SysUserRole {
    private Integer id;
    private Integer userId;
    private Integer roleId;
    private Integer assignedBy;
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
