package com.senzhi.entity;

import java.time.LocalDateTime;

/**
 * 用户实体 —— 对应 sys_user 表
 * 命名与数据库一致，MyBatis 驼峰映射自动生效
 */
public class SysUser {
    private Integer userId;
    private String  username;
    private String  passwordHash;
    private String  realName;
    private String  email;
    private String  phone;
    private String  avatarUrl;
    private String  bio;
    private Integer status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 是否有某角色（在 Service 层填充 roles 字段）
    private java.util.List<SysRole> roles;

    public Integer getUserId()   { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getUsername()  { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRealName()  { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getEmail()     { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone()     { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getBio()       { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public Integer getStatus()   { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public java.util.List<SysRole> getRoles() { return roles; }
    public void setRoles(java.util.List<SysRole> roles) { this.roles = roles; }
}
