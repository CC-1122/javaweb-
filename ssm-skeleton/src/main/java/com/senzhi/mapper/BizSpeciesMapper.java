package com.senzhi.mapper;

import com.senzhi.entity.BizSpecies;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种档案 Mapper */
/**
 * BizSpeciesMapper —— 对应数据库 biz_species 表（物种档案表）。
 * <p>SQL 实现位于 resources/mapper/BizSpeciesMapper.xml。</p>
 * <p>主要用途：物种档案/物种图鉴模块，负责物种资料的维护、名录检索与按分类节点查询。</p>
 * <p>作者：森知团队</p>
 */
public interface BizSpeciesMapper {
    /**
     * 按分类节点、物种大类、中文名、审核状态查询物种档案。
     *
     * @param taxonId 分类节点 ID，null 表示不限
     * @param category 物种大类（如 BIRD 鸟类 / PLANT 植物），null 表示不限
     * @param cnName 中文名关键字（模糊匹配），null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @return 物种档案列表
     */
    List<BizSpecies> selectList(@Param("taxonId") Integer taxonId,
                                @Param("category") String category,
                                @Param("cnName") String cnName,
                                @Param("auditStatus") Integer auditStatus);

    /**
     * 物种名录/图鉴的分页检索（支持按分类树节点集合筛选）。
     *
     * @param taxonIds 分类节点 ID 集合；为 null 或空集合时不按分类过滤
     * @param category 物种大类，null 表示不限
     * @param keyword 中文名或拉丁名关键字，null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @return 物种列表（分页由 Service 层 PageHelper 完成）
     */
    List<BizSpecies> selectCatalog(@Param("taxonIds") List<Integer> taxonIds,
                                   @Param("category") String category,
                                   @Param("keyword") String keyword,
                                   @Param("auditStatus") Integer auditStatus);

    /**
     * 按主键查询物种档案。
     *
     * @param speciesId 物种主键（biz_species.species_id）
     * @return 物种实体；不存在时返回 null
     */
    BizSpecies selectById(@Param("speciesId") Integer speciesId);

    /**
     * 新增物种档案（并回填自增主键）。
     *
     * @param entity 物种实体
     * @return 影响行数，1 表示成功
     */
    int insert(BizSpecies entity);
    /**
     * 按主键动态更新物种档案。
     *
     * @param entity 物种实体，按 speciesId 定位
     * @return 影响行数
     */
    int update(BizSpecies entity);
    /**
     * 逻辑删除物种档案（deleted_flag 置 1）。
     *
     * @param speciesId 物种主键
     * @return 影响行数
     */
    int logicDelete(@Param("speciesId") Integer speciesId);
    /**
     * 统计物种档案数量（用于后台统计与审核待办计数）。
     *
     * @param category 物种大类，null 表示不限
     * @param auditStatus 审核状态，null 表示不限
     * @return 物种条数
     */
    int count(@Param("category") String category,
              @Param("auditStatus") Integer auditStatus);

    /** 按分类叶节点查询物种 */
    /**
     * 按分类叶节点查询其下挂的物种（一个叶节点通常对应一个物种）。
     *
     * @param taxonId 分类节点 ID（taxon_node.taxon_id）
     * @return 物种实体；该节点下无物种时返回 null
     */
    BizSpecies selectByTaxonId(@Param("taxonId") Integer taxonId);
}
