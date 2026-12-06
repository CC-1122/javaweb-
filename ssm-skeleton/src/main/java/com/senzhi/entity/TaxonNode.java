package com.senzhi.entity;

/** 生物分类节点实体 —— 对应 taxon_node 表 */
public class TaxonNode {
    private Integer taxonId;
    private Integer parentId;
    private String  cnName;
    private String  latinName;
    private String  rank;
    private String  category;
    private String  source;
    private Integer sortOrder;
    private Integer hasSpecies;
    private Integer directChildCount;

    public TaxonNode() {}

    public Integer getTaxonId()            { return taxonId; }
    public void setTaxonId(Integer taxonId) { this.taxonId = taxonId; }
    public Integer getParentId()           { return parentId; }
    public void setParentId(Integer parentId) { this.parentId = parentId; }
    public String getCnName()              { return cnName; }
    public void setCnName(String cnName)   { this.cnName = cnName; }
    public String getLatinName()           { return latinName; }
    public void setLatinName(String latinName) { this.latinName = latinName; }
    public String getRank()                { return rank; }
    public void setRank(String rank)       { this.rank = rank; }
    public String getCategory()            { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSource()              { return source; }
    public void setSource(String source)   { this.source = source; }
    public Integer getSortOrder()          { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getHasSpecies()          { return hasSpecies; }
    public void setHasSpecies(Integer hasSpecies) { this.hasSpecies = hasSpecies; }
    public Integer getDirectChildCount()    { return directChildCount; }
    public void setDirectChildCount(Integer directChildCount) { this.directChildCount = directChildCount; }
}
