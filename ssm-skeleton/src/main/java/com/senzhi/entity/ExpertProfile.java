package com.senzhi.entity;

import java.time.LocalDateTime;

/** 专家认证资料实体 —— 对应 expert_profile 表 */
// 用途：专家认证申请与审核结果，一条用户最多一条专家资料。
// 注意：realName、username 为展示扩展字段（JOIN sys_user 得到），其余字段均对应 expert_profile 表列。
// 作者：森知团队
public class ExpertProfile {
    // 展示扩展字段：专家真实姓名，由查询 JOIN sys_user 填充，非表字段
    private String realName;
    // 展示扩展字段：专家登录名，由查询 JOIN sys_user 填充，非表字段
    private String username;
    // 专家资料主键，自增
    private Integer expertId;
    // 关联的登录账号 ID，对应 sys_user.user_id（一对一，唯一）
    private Integer userId;
    // 专业方向，如“植物分类”“鸟类声学”
    private String  fieldDirection;
    // 专家简介（最长 1000 字）
    private String  bio;
    // 证明材料文件 ID，对应 biz_file.file_id
    private Integer certFileId;
    // 认证审核状态：0 待审核 / 1 通过 / 2 驳回
    private Integer auditStatus;
    // 审核意见/驳回原因
    private String  auditComment;
    // 审核人 ID，对应 sys_user.user_id
    private Integer auditorId;
    // 审核时间，未审核时为空
    private LocalDateTime auditedAt;
    // 申请提交时间（LocalDateTime）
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
