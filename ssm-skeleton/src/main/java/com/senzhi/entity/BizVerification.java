package com.senzhi.entity;

import java.time.LocalDateTime;

/** 专家复核实体 —— 对应 biz_verification 表 */
// 用途：专家对识别结果或观察记录给出的复核结论，用于数据可信度背书。
// 注意：verifierName 为展示扩展字段（JOIN sys_user 得到），其余字段均对应 biz_verification 表列。
// 作者：森知团队
public class BizVerification {
    // 展示扩展字段：复核专家姓名，由查询 JOIN sys_user 填充，非表字段
    private String verifierName;
    public String getVerifierName() { return verifierName; }
    public void setVerifierName(String verifierName) { this.verifierName = verifierName; }
    // 复核记录主键，自增
    private Integer verifyId;
    // 复核对象类型：IDENTIFY（识别结果）/ OBSERVATION（观察记录）
    private String  targetType;
    // 复核对象主键，指向由 targetType 指定的那张表
    private Integer targetId;
    // 复核专家 ID，对应 sys_user.user_id
    private Integer verifierId;
    // 复核结论：CONFIRM（确认）/ NEED_MORE（需补充材料）/ UNCERTAIN（无法确定）
    private String  conclusion;
    // 复核意见正文（最长 1000 字）
    private String  opinion;
    // 复核提交时间（LocalDateTime）
    private LocalDateTime createdAt;

    public BizVerification() {}

    public Integer getVerifyId()                { return verifyId; }
    public void setVerifyId(Integer verifyId)  { this.verifyId = verifyId; }
    public String getTargetType()               { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()                { return targetId; }
    public void setTargetId(Integer targetId)  { this.targetId = targetId; }
    public Integer getVerifierId()              { return verifierId; }
    public void setVerifierId(Integer verifierId) { this.verifierId = verifierId; }
    public String getConclusion()               { return conclusion; }
    public void setConclusion(String conclusion) { this.conclusion = conclusion; }
    public String getOpinion()                 { return opinion; }
    public void setOpinion(String opinion)     { this.opinion = opinion; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
