package com.senzhi.entity;

/** 角色实体 —— 对应 sys_role 表 */
public class SysRole {
    private Integer roleId;
    private String  roleCode;
    private String  roleName;
    private String  description;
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
