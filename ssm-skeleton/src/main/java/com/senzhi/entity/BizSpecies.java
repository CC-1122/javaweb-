package com.senzhi.entity;

import java.time.LocalDateTime;

/** 物种档案实体 —— 对应 biz_species 表 */
public class BizSpecies {
    private Integer speciesId;
    private Integer taxonId;
    private String  cnName;
    private String  latinName;
    private String  category;
    private String  habitat;
    private String  morphology;
    private String  description;
    private String  protection;
    private String  source;
    private String  coverUrl;
    private Integer auditStatus;
    private Integer maintainerId;
    private Integer deletedFlag;
    private LocalDateTime createdAt;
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
