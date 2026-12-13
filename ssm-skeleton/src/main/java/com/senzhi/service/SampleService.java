package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.entity.SampleView;
import com.senzhi.entity.SysUser;

import java.util.List;
import java.util.Map;

/** 物种样本服务 */
// 职责：管理"物种样本"（一张照片/一段音频对应一条样本），支撑名录统计、地图展示与导出。
// 调用方：SampleController、TaskService（观察记录上传附件时自动建样本）、ExportService；依赖：SampleViewMapper、BizSpeciesMapper、附件与观察记录相关 Mapper。
// 关键规则：同一个 fileId 只保留一条样本（复用，不重复建）；修改/删除都要校验样本归属（本人或本单位管理者）；删除为逻辑删除。
// 作者：森知团队
public interface SampleService {

    /**
     * 样本分页查询（多条件组合）。
     * @param speciesId 按物种过滤，null 表示不限
     * @param unidentified 是否只看"未鉴定物种"的样本，null 表示不按此条件过滤
     * @param mediaType 采集方式（照片/音频/视频），null 表示不限
     * @param keyword 样本号或备注模糊关键字，null 表示不限
     * @param orgId 单位过滤，null 表示全平台
     * @param creatorId 按创建人过滤，null 表示不限
     * @param startDate 采集起始日期（yyyy-MM-dd），null 表示不限
     * @param endDate 采集结束日期（yyyy-MM-dd），null 表示不限
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的样本视图列表
     */
    PageInfo<SampleView> list(Integer speciesId, Boolean unidentified, String mediaType,
                              String keyword, Integer orgId, Integer creatorId,
                              String startDate, String endDate, int pageNum, int pageSize);

    /**
     * 查询样本详情。
     * @param sampleId 样本主键
     * @return 样本视图（已联查物种名、单位名、创建人等展示字段）
     * @throws com.senzhi.common.result.BusinessException 样本不存在时抛出
     */
    SampleView detail(Integer sampleId);

    /** 保存：同一 fileId 复用已有样本；返回 sampleId */
    // 入参 fileId：附件主键，是"复用"判重的依据；speciesId：鉴定出的物种，可为空（表示未鉴定）；mediaType：采集方式。
    // 入参 workAreaId：所属作业区；sourceObsId：来源观察记录，可为空；collectedAt：采集时间；orgId：所属单位；user：当前用户（创建人与权限判断）。
    // 返回：样本主键 sampleId（新建或复用的那条）；异常：附件不存在或参数非法时抛 BusinessException。
    Integer save(Integer fileId, Integer speciesId, String mediaType,
                 Integer workAreaId, Integer sourceObsId, String collectedAt,
                 Integer orgId, SysUser user);

    /**
     * 更新样本。speciesProvided / areaProvided 为 true 时才写入对应字段，
     * 用于区分“未传该字段（保持原值）”与“显式清空（传空串）”。
     */
    // 入参 sampleId：样本主键；speciesId/areaProvided：物种字段及其"是否显式传入"标记；mediaType/workAreaId：采集方式与所属作业区。
    // 入参 collectedAt：采集时间；user：当前用户，用于归属校验（本人或本单位管理者）。
    // 异常：样本不存在、无权限或参数非法时抛 BusinessException。
    void update(Integer sampleId, Integer speciesId, boolean speciesProvided,
                String mediaType, Integer workAreaId, boolean areaProvided,
                String collectedAt, SysUser user);

    /**
     * 删除样本（逻辑删除，保留附件与历史引用）。
     * @param sampleId 样本主键
     * @param user 当前用户，用于归属/权限校验
     * @throws com.senzhi.common.result.BusinessException 样本不存在或无权限时抛出
     */
    void delete(Integer sampleId, SysUser user);

    /**
     * 批量删除样本：逐条校验归属，成功与失败分别统计。
     * @param ids 待删除的样本主键集合
     * @param user 当前用户，用于归属/权限校验
     * @return 批量结果对象（成功条数 + 失败明细原因）
     */
    BatchResult batchDelete(List<Integer> ids, SysUser user);

    /**
     * 批量指定物种（批量鉴定）。
     * @param ids 待更新的样本主键集合
     * @param speciesId 目标物种主键
     * @param user 当前用户，用于归属/权限校验
     * @return 实际更新成功的条数
     */
    int batchAssign(List<Integer> ids, Integer speciesId, SysUser user);

    /**
     * 采集方式维度的样本统计（照片/音频/视频各多少条）。
     * @return 每项含采集方式与样本数，供统计图使用
     */
    Map<String, Object> mediaStats();

    /**
     * 物种维度的样本统计（每个物种多少条样本）。
     * @return 每项含物种名称与样本数
     */
    List<Map<String, Object>> speciesStats();

    /**
     * 查询某物种下的全部样本。
     * @param speciesId 物种主键
     * @return 样本视图列表，无数据时返回空列表
     */
    List<SampleView> listBySpecies(Integer speciesId);

    /**
     * 把样本关联到一条观察记录（补建立关联关系）。
     * @param sampleId 样本主键
     * @param obsId 观察记录主键
     * @param user 当前用户，用于归属/权限校验
     * @throws com.senzhi.common.result.BusinessException 样本或观察记录不存在、无权限时抛出
     */
    void linkObservation(Integer sampleId, Integer obsId, SysUser user);
}
