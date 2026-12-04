package com.senzhi.entity;

import java.time.LocalDateTime;

/** 专家认证资料实体 —— 对应 expert_profile 表 */
public class ExpertProfile {
    private String realName;
    private String username;
    private Integer expertId;
    private Integer userId;
    private String  fieldDirection;
    private String  bio;
    private Integer certFileId;
    private Integer auditStatus;
    private String  auditComment;
    private Integer auditorId;
    private LocalDateTime auditedAt;
    private LocalDateTime createdAt;

    public ExpertProfile() {}

    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Integer getExpertId()              { return expertId; }
    public void setExpertId(Integer expertId) { this.expertId = expertId; }
    public Integer getUserId()                { return userId; }
    public void setUserId(Integer userId)     { this.userId = userId; }
    public String getFieldDirection()         { return fieldDirection; }
    public void setFieldDirection(String fieldDirection) { this.fieldDirection = fieldDirection; }
    public String getBio()                    { return bio; }
    public void setBio(String bio)            { this.bio = bio; }
    public Integer getCertFileId()            { return certFileId; }
    public void setCertFileId(Integer certFileId) { this.certFileId = certFileId; }
    public Integer getAuditStatus()           { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public String getAuditComment()           { return auditComment; }
    public void setAuditComment(String auditComment) { this.auditComment = auditComment; }
    public Integer getAuditorId()             { return auditorId; }
    public void setAuditorId(Integer auditorId) { this.auditorId = auditorId; }
    public LocalDateTime getAuditedAt()       { return auditedAt; }
    public void setAuditedAt(LocalDateTime auditedAt) { this.auditedAt = auditedAt; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
