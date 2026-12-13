package com.senzhi.entity;

import java.time.LocalDateTime;

/** 知识关系三元组实体 —— 对应 knowledge_relation 表 */
// 用途：知识图谱三元组（主语 - 关系 - 宾语），如“大熊猫 - 栖息于 - 竹林”。
// 注意：无展示扩展字段，所有字段均对应 knowledge_relation 表列。
// 作者：森知团队
public class KnowledgeRelation {
    // 关系主键，自增
    private Integer relationId;
    // 主语对象 ID（物种 ID 或知识实体 ID）
    private Integer subjectId;
    // 主语类型：SPECIES（物种）/ ENTITY（知识实体）
    private String  subjectType;
    // 关系谓词：HABITAT_IN（栖息于）/ EATS（以…为食）/ OBSERVED_IN（观测于）等
    private String  relationType;
    // 宾语对象 ID（物种 ID 或知识实体 ID）
    private Integer objectId;
    // 宾语类型，取值同 subjectType
    private String  objectType;
    // 关系来源（文献/数据库名称）
    private String  source;
    // 审核状态：0 待审核 / 1 已通过 / 2 已驳回
    private Integer auditStatus;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;

    public KnowledgeRelation() {}

    public Integer getRelationId()                 { return relationId; }
    public void setRelationId(Integer relationId)  { this.relationId = relationId; }
    public Integer getSubjectId()                 { return subjectId; }
    public void setSubjectId(Integer subjectId)    { this.subjectId = subjectId; }
    public String getSubjectType()                { return subjectType; }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
    public String getRelationType()               { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }
    public Integer getObjectId()                  { return objectId; }
    public void setObjectId(Integer objectId)      { this.objectId = objectId; }
    public String getObjectType()                 { return objectType; }
    public void setObjectType(String objectType)   { this.objectType = objectType; }
    public String getSource()                     { return source; }
    public void setSource(String source)          { this.source = source; }
    public Integer getAuditStatus()               { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public LocalDateTime getCreatedAt()           { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
