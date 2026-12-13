package com.senzhi.service;

import com.senzhi.entity.TaxonNode;
import java.util.List;

/**
 * TaxonNodeService 分类树业务接口 —— 维护"界门纲目科属种"式的物种分类节点树，供物种检索与面包屑展示。
 * <p>调用方：TaxonController、BizSpeciesServiceImpl（按分类节点聚合物种）；依赖：TaxonNodeMapper。</p>
 * <p>关键规则：树为自关联结构（parentId 指向父节点），顶层节点 parentId 为 0 或 null；buildPathToRoot 用于拼出"界 &gt; 门 &gt; 纲"路径。</p>
 * <p>作者：森知团队</p>
 */
public interface TaxonNodeService {

    /**
     * 按主键查询分类节点。
     * @param taxonId 分类节点主键
     * @return 分类节点实体，不存在时返回 null
     */
    TaxonNode getById(Integer taxonId);

    /**
     * 查询某节点的直接子节点（不含孙子节点）。
     * @param parentId 父节点主键
     * @param category 物种大类过滤，null 表示不限
     * @return 子节点列表，无子节点时返回空列表
     */
    List<TaxonNode> getChildren(Integer parentId, String category);

    /**
     * 查询整棵分类树（一次性返回所有节点，由前端组装层级）。
     * @param category 物种大类过滤，null 表示返回全部
     * @return 扁平化的节点列表
     */
    List<TaxonNode> getFullTree(String category);

    /**
     * 按关键字搜索分类节点（中文名/拉丁名模糊匹配）。
     * @param keyword 搜索关键字
     * @return 命中的节点列表，无命中时返回空列表
     */
    List<TaxonNode> search(String keyword);

    /**
     * 由当前节点自底向上回溯到根，拼出展示用路径。
     * @param taxonId 起始节点主键
     * @return 形如"动物界 &gt; 脊索动物门 &gt; 哺乳纲"的路径字符串；节点不存在时返回 null 或空串
     */
    String buildPathToRoot(Integer taxonId);
}
