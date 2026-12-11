package com.senzhi.entity;

import java.time.LocalDateTime;

/** 专家复核实体 —— 对应 biz_verification 表 */
public class BizVerification {
    private String verifierName;
    public String getVerifierName() { return verifierName; }
    public void setVerifierName(String verifierName) { this.verifierName = verifierName; }
    private Integer verifyId;
    private String  targetType;
    private Integer targetId;
    private Integer verifierId;
    private String  conclusion;
    private String  opinion;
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
