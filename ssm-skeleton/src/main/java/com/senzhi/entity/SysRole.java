package com.senzhi.entity;

/** 角色实体 —— 对应 sys_role 表 */
// 用途：系统角色定义，权限与数据范围的载体。
// 注意：无展示扩展字段，所有字段均对应 sys_role 表列。
// 作者：森知团队
public class SysRole {
    // 角色主键，自增
    private Integer roleId;
    // 角色编码（唯一）：SUPER_ADMIN（超管）/ ADMIN（管理员）/ EXPERT（专家）/ WORKER（作业人员）/ MGR（单位管理者）/ USER（普通用户）
    private String  roleCode;
    // 角色显示名称，如“作业人员”
    private String  roleName;
    // 角色说明
    private String  description;
    // 是否超级管理员角色：1 是 / 0 否
    private Integer isSuper;

    public Integer getRoleId()    { return roleId; }
    public void setRoleId(Integer roleId) { this.roleId = roleId; }
    public String getRoleCode()   { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName()   { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getDescription(){ return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getIsSuper()   { return isSuper; }
    public void setIsSuper(Integer isSuper) { this.isSuper = isSuper; }
}
