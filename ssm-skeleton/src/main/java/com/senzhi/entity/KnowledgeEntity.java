package com.senzhi.entity;

/** 知识实体 —— 对应 knowledge_entity 表 */
public class KnowledgeEntity {
    private Integer entityId;
    private String  entityType;
    private String  name;
    private String  description;
    private String  source;

    public KnowledgeEntity() {}

    public Integer getEntityId()               { return entityId; }
    public void setEntityId(Integer entityId)  { this.entityId = entityId; }
    public String getEntityType()              { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getName()                    { return name; }
    public void setName(String name)           { this.name = name; }
    public String getDescription()             { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSource()                  { return source; }
    public void setSource(String source)       { this.source = source; }
}
