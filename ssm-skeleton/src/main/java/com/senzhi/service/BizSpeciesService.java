package com.senzhi.service;

import com.senzhi.entity.BizSpecies;
import com.github.pagehelper.PageInfo;
import java.util.List;

/**
 * BizSpeciesService 物种名录业务接口 —— 维护"平台可被识别/采集的物种档案"，并支持按分类树检索。
 * <p>调用方：SpeciesController、TaskController（观察记录选择物种）、SampleService；依赖：BizSpeciesMapper、TaxonNodeService。</p>
 * <p>关键规则：列表只返回未删除记录；按分类节点筛选时会向下递归收集所有子节点，命中数超 1000 视为分类树异常；删除为逻辑删除。</p>
 * <p>作者：森知团队</p>
 */
public interface BizSpeciesService {

    /**
     * 按主键查询物种档案。
     * @param speciesId 物种主键
     * @return 物种实体，不存在时返回 null（本方法不抛业务异常）
     */
    BizSpecies getById(Integer speciesId);

    /**
     * 物种名录分页检索：支持关键字、大类、分类节点（含所有下级节点）组合筛选。
     * @param keyword 名称关键字（中文名/拉丁名模糊），最长 80 字符，null 表示不过滤
     * @param category 物种大类（如动物/植物），null 表示不限
     * @param taxonId 分类树节点主键，服务端会连同其所有子节点一起过滤，null 表示不限
     * @param pageNum 页码，小于 1 时按 1 处理
     * @param pageSize 每页条数，非法值或超过 50 时按 12 处理
     * @return 分页后的物种列表
     * @throws com.senzhi.common.result.BusinessException 关键字超过 80 字符、或分类子节点数量异常时抛出
     */
    PageInfo<BizSpecies> list(String keyword, String category, Integer taxonId, int pageNum, int pageSize);

    /**
     * 查询某个分类节点下直接挂载的物种。
     * @param taxonId 分类节点主键
     * @return 该节点下的物种列表，无数据时返回空列表
     */
    List<BizSpecies> listByTaxonId(Integer taxonId);

    /**
     * 新增物种档案。
     * @param species 物种实体，名称等必填字段由调用方校验
     * @return true 表示写入成功
     */
    boolean create(BizSpecies species);

    /**
     * 修改物种档案。
     * @param species 待更新实体，speciesId 必填
     * @return true 表示更新成功（影响行数大于 0）
     */
    boolean update(BizSpecies species);

    /**
     * 逻辑删除物种档案（置删除标记，不物理删除，保留历史样本引用）。
     * @param speciesId 物种主键
     * @return true 表示删除成功
     * @throws com.senzhi.common.result.BusinessException 物种不存在时抛出
     */
    boolean delete(Integer speciesId);
}
