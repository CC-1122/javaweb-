package com.senzhi.entity;

/** 知识实体 —— 对应 knowledge_entity 表 */
// 用途：知识图谱中的实体节点（生境、食物、行为等），与物种一起构成三元组。
// 注意：无展示扩展字段，所有字段均对应 knowledge_entity 表列。
// 作者：森知团队
public class KnowledgeEntity {
    // 实体主键，自增
    private Integer entityId;
    // 实体类型：HABITAT（生境）/ FOOD（食物）/ BEHAVIOR（行为）等
    private String  entityType;
    // 实体名称（同一 entityType 下唯一）
    private String  name;
    // 实体说明（最长 1000 字）
    private String  description;
    // 知识来源（文献/数据库名称）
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
