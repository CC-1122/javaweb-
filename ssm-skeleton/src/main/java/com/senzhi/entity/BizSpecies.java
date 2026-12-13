package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种档案实体 —— 对应 biz_species 表 */
// 用途：物种档案（科普内容 + 分类挂载点），支撑图鉴、识别结果与社区内容。
// 注意：无展示扩展字段，所有字段均对应 biz_species 表列。
// 作者：森知团队
public class BizSpecies {
    // 物种主键，自增
    private Integer speciesId;
    // 对应的分类树叶节点 ID，对应 taxon_node.taxon_id（一对一，唯一）
    private Integer taxonId;
    // 物种中文名
    private String  cnName;
    // 拉丁学名（斜体展示，如 Ailuropoda melanoleuca）
    private String  latinName;
    // 类群：ANIMAL（动物）/ PLANT（植物）
    private String  category;
    // 生境描述，如“海拔 1200-2600m 的竹林”
    private String  habitat;
    // 形态特征描述（长文本）
    private String  morphology;
    // 物种简介（长文本）
    private String  description;
    // 保护等级，如“国家一级”“IUCN LC”
    private String  protection;
    // 资料来源（文献/数据库名称）
    private String  source;
    // 封面图片地址（URL 或上传后的相对路径）
    private String  coverUrl;
    // 审核状态：0 待审核 / 1 已通过 / 2 已驳回
    private Integer auditStatus;
    // 档案维护人 ID，对应 sys_user.user_id
    private Integer maintainerId;
    // 逻辑删除标记：0 正常 / 1 已删除
    private Integer deletedFlag;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 最后更新时间（LocalDateTime）
    private LocalDateTime updatedAt;

    public BizSpecies() {}

    public Integer getSpeciesId()              { return speciesId; }
    public void setSpeciesId(Integer speciesId) { this.speciesId = speciesId; }
    public Integer getTaxonId()                { return taxonId; }
    public void setTaxonId(Integer taxonId)    { this.taxonId = taxonId; }
    public String getCnName()                  { return cnName; }
    public void setCnName(String cnName)       { this.cnName = cnName; }
    public String getLatinName()               { return latinName; }
    public void setLatinName(String latinName) { this.latinName = latinName; }
    public String getCategory()                { return category; }
    public void setCategory(String category)   { this.category = category; }
    public String getHabitat()                 { return habitat; }
    public void setHabitat(String habitat)     { this.habitat = habitat; }
    public String getMorphology()              { return morphology; }
    public void setMorphology(String morphology) { this.morphology = morphology; }
    public String getDescription()             { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProtection()              { return protection; }
    public void setProtection(String protection) { this.protection = protection; }
    public String getSource()                  { return source; }
    public void setSource(String source)       { this.source = source; }
    public String getCoverUrl()                { return coverUrl; }
    public void setCoverUrl(String coverUrl)   { this.coverUrl = coverUrl; }
    public Integer getAuditStatus()            { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
    public Integer getMaintainerId()           { return maintainerId; }
    public void setMaintainerId(Integer maintainerId) { this.maintainerId = maintainerId; }
    public Integer getDeletedFlag()            { return deletedFlag; }
    public void setDeletedFlag(Integer deletedFlag) { this.deletedFlag = deletedFlag; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()        { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
