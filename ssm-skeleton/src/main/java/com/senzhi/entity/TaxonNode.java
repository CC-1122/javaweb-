package com.senzhi.entity;

/** 生物分类节点实体 —— 对应 taxon_node 表 */
// 用途：生物分类树节点（界门纲目科属种），物种档案通过 taxonId 挂在叶节点上。
// 注意：无展示扩展字段，所有字段均对应 taxon_node 表列。
// 作者：森知团队
public class TaxonNode {
    // 分类节点主键，自增
    private Integer taxonId;
    // 父节点 ID，根节点为 NULL，借此组成分类树
    private Integer parentId;
    // 中文名
    private String  cnName;
    // 拉丁名
    private String  latinName;
    // 分类阶元：KINGDOM（界）/ PHYLUM（门）/ CLASS（纲）/ ORDER（目）/ FAMILY（科）/ GENUS（属）/ SPECIES（种）
    private String  rank;
    // 类群：ANIMAL（动物）/ PLANT（植物）
    private String  category;
    // 分类体系来源（如《中国生物物种名录》）
    private String  source;
    // 同级排序号，值越小越靠前
    private Integer sortOrder;
    // 是否为物种叶节点：1 是 / 0 否
    private Integer hasSpecies;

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
}
