package com.senzhi.mapper;

import com.senzhi.entity.TaxonNode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 分类节点 Mapper */
/**
 * TaxonNodeMapper —— 对应数据库 taxon_node 表（生物分类节点表，树形结构）。
 * <p>SQL 实现位于 resources/mapper/TaxonNodeMapper.xml。</p>
 * <p>主要用途：物种分类模块，维护界/门/纲/目/科/属/种分类树，为物种档案与名录提供按分类筛选能力。</p>
 * <p>作者：森知团队</p>
 */
public interface TaxonNodeMapper {
    /**
     * 按父节点、分类层级、物种大类、中文名查询分类节点。
     *
     * @param parentId 父节点 ID，null 表示不限
     * @param rank 分类层级（如 kingdom/phylum/class/order/family/genus/species）
     * @param category 物种大类（如 BIRD 鸟类 / PLANT 植物），null 表示不限
     * @param cnName 中文名关键字（模糊匹配），null 表示不限
     * @return 分类节点列表
     */
    List<TaxonNode> selectList(@Param("parentId") Integer parentId,
                               @Param("rank") String rank,
                               @Param("category") String category,
                               @Param("cnName") String cnName);

    /**
     * 按主键查询分类节点。
     *
     * @param taxonId 分类节点主键（taxon_node.taxon_id）
     * @return 分类节点实体；不存在时返回 null
     */
    TaxonNode selectById(@Param("taxonId") Integer taxonId);

    /**
     * 新增分类节点。
     *
     * @param entity 分类节点实体，含父节点、名称、层级、排序号
     * @return 影响行数，1 表示成功
     */
    int insert(TaxonNode entity);
    /**
     * 按主键更新分类节点。
     *
     * @param entity 分类节点实体，按 taxonId 定位
     * @return 影响行数
     */
    int update(TaxonNode entity);
    /**
     * 按主键删除分类节点。
     *
     * @param taxonId 分类节点主键
     * @return 影响行数
     */
    int deleteById(@Param("taxonId") Integer taxonId);
    /**
     * 统计分类节点数量。
     *
     * @param parentId 父节点 ID，null 表示不限
     * @param rank 分类层级，null 表示不限
     * @return 节点条数
     */
    int count(@Param("parentId") Integer parentId,
              @Param("rank") String rank);

    /** 分类树懒加载：查某节点的直接子节点 */
    /**
     * 分类树懒加载：查询某个节点的直接子节点（parentId 为空时查顶级节点）。
     *
     * @param parentId 父节点 ID，传 null 表示查根节点
     * @param category 物种大类，null 表示不限
     * @return 子节点列表，按排序号升序
     */
    List<TaxonNode> selectChildren(@Param("parentId") Integer parentId,
                                    @Param("category") String category);

    /** 查物种叶节点（has_species=1） */
    /**
     * 查询挂有物种的叶节点（has_species = 1），用于物种选择器。
     *
     * @return 叶节点列表，按大类与中文名排序
     */
    List<TaxonNode> selectSpeciesLeaf();

    /** 模糊搜索中文名 */
    /**
     * 按中文名模糊搜索分类节点。
     *
     * @param keyword 中文名关键字
     * @return 匹配到的分类节点列表
     */
    List<TaxonNode> selectByNameLike(@Param("keyword") String keyword);
}
