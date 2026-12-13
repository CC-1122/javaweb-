package com.senzhi.entity;

import java.time.LocalDateTime;

/**
 * 用户实体 —— 对应 sys_user 表
 * 命名与数据库一致，MyBatis 驼峰映射自动生效
 */
// 用途：登录账号与个人资料，是整个平台的身份主体。
// 注意：roles 为展示扩展字段（由 Service 层查询用户角色后填充），其余字段均对应 sys_user 表列。
// 作者：森知团队
public class SysUser {
    // 用户主键，自增
    private Integer userId;
    // 登录名（唯一）
    private String  username;
    // 密码散列值（BCrypt 或 MD5+盐），严禁存明文
    private String  passwordHash;
    // 真实姓名
    private String  realName;
    // 电子邮箱
    private String  email;
    // 手机号（字符串，避免丢失前导 0）
    private String  phone;
    // 头像图片地址（URL 或上传后的相对路径）
    private String  avatarUrl;
    // 个人简介（最长 500 字）
    private String  bio;
    // 账号状态：1 启用 / 0 禁用
    private Integer status;
    // 最近一次登录时间，从未登录时为空
    private LocalDateTime lastLoginAt;
    // 注册时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 资料最后更新时间（LocalDateTime）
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
