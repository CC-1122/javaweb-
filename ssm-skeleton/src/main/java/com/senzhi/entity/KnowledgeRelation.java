package com.senzhi.entity;

import java.time.LocalDateTime;

/** 知识关系三元组实体 —— 对应 knowledge_relation 表 */
public class KnowledgeRelation {
    private Integer relationId;
    private Integer subjectId;
    private String  subjectType;
    private String  relationType;
    private Integer objectId;
    private String  objectType;
    private String  source;
    private Integer auditStatus;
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
