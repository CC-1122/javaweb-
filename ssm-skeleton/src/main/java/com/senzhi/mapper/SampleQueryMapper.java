package com.senzhi.mapper;

import com.senzhi.entity.BizSample;
import com.senzhi.entity.SampleView;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 样本专用 Mapper：列表联查、条件查询、批量操作、聚合统计、样本与观察关联。
 * 不修改原有 BizSampleMapper，新增命名空间独立维护。
 */
/**
 * SampleQueryMapper —— 对应数据库 biz_sample 表，并联 biz_species、biz_file、sys_user、field_work_area、biz_sample_relation 表。
 * <p>SQL 实现位于 resources/mapper/SampleQueryMapper.xml。</p>
 * <p>主要用途：样本库模块的专用查询，负责样本列表联查、批量操作、聚合统计以及样本与观察记录的关联维护。</p>
 * <p>作者：森知团队</p>
 */
public interface SampleQueryMapper {

    /** 条件列表（分页由 Service 的 PageHelper 完成） */
    /**
     * 条件查询样本列表，返回带物种名、文件信息、创建人、作业区名与关联观察数的展示对象。
     *
     * @param speciesId 按物种筛选，null 表示不限
     * @param unidentified true 时只查“未鉴定物种”（species_id 为空）的样本
     * @param mediaType 样本介质类型（IMAGE 图片 / AUDIO 音频），null 表示不限
     * @param keyword 物种中文名或原始文件名关键字（模糊匹配），null 表示不限
     * @param orgId 所属单位 ID，null 表示不限
     * @param creatorId 创建人 ID，null 表示不限
     * @param startDate 采集开始日期（yyyy-MM-dd），null 表示不限
     * @param endDate 采集结束日期（yyyy-MM-dd），null 表示不限
     * @return 样本展示对象列表（分页由 Service 层 PageHelper 完成）
     */
    List<SampleView> selectViewList(@Param("speciesId") Integer speciesId,
                                    @Param("unidentified") Boolean unidentified,
                                    @Param("mediaType") String mediaType,
                                    @Param("keyword") String keyword,
                                    @Param("orgId") Integer orgId,
                                    @Param("creatorId") Integer creatorId,
                                    @Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    /**
     * 按主键查询单个样本的展示详情。
     *
     * @param sampleId 样本主键（biz_sample.sample_id）
     * @return 样本展示对象；不存在或已删除时返回 null
     */
    SampleView selectViewById(@Param("sampleId") Integer sampleId);

    /**
     * 按主键查询样本原始实体。
     *
     * @param sampleId 样本主键
     * @return 样本实体；不存在时返回 null
     */
    BizSample selectById(@Param("sampleId") Integer sampleId);

    /**
     * 按文件 ID 查询由该文件生成的样本（用于判断文件是否已被样本占用）。
     *
     * @param fileId 文件 ID（biz_file.file_id）
     * @return 样本实体；不存在时返回 null
     */
    BizSample selectByFileId(@Param("fileId") Integer fileId);
    /**
     * 统计与该文件关联、但公开范围受限或未审核通过的观察记录数（用于对外展示的合规校验）。
     *
     * @param fileId 文件 ID（biz_file.file_id）
     * @return 受限观察记录条数，0 表示可以安全公开
     */
    int countRestrictedObservations(@Param("fileId") Integer fileId);

    /**
     * 新增样本（回填自增主键）。
     *
     * @param entity 样本实体，含文件、物种、介质、作业区、采集时间、单位与创建人
     * @return 影响行数，1 表示成功
     */
    int insert(BizSample entity);

    /**
     * 按主键更新样本的物种归属、介质、作业区、采集时间与审核状态。
     *
     * @param entity 样本实体，按 sampleId 定位
     * @return 影响行数
     */
    int updateSample(BizSample entity);

    /**
     * 逻辑删除单个样本（deleted_flag 置 1）。
     *
     * @param sampleId 样本主键
     * @return 影响行数
     */
    int logicDelete(@Param("sampleId") Integer sampleId);

    /**
     * 批量逻辑删除样本（样本库批量操作）。
     *
     * @param ids 样本主键集合
     * @return 影响行数，即实际被删除的条数
     */
    int batchLogicDelete(@Param("ids") List<Integer> ids);

    /**
     * 批量给样本指定物种（批量鉴定）。
     *
     * @param ids 样本主键集合
     * @param speciesId 要指定的物种 ID
     * @return 影响行数
     */
    int batchAssignSpecies(@Param("ids") List<Integer> ids,
                           @Param("speciesId") Integer speciesId);

    /** 按介质聚合 */
    /**
     * 按介质类型聚合统计样本数量（图片/音频各多少）。
     *
     * @return Map 列表，键为 mediaType 与 cnt
     */
    List<Map<String, Object>> countByMedia();

    /** 按物种聚合（LEFT JOIN，保证无样本物种显示 0） */
    /**
     * 按物种聚合统计图片与音频样本数量（LEFT JOIN，没有样本的物种显示 0）。
     *
     * @return Map 列表，键为 speciesId、cnName、imageCount、audioCount
     */
    List<Map<String, Object>> countBySpeciesMedia();

    /**
     * 建立样本与观察记录的关联（重复关联会被忽略）。
     *
     * @param sampleId 样本 ID
     * @param obsId 观察记录 ID
     * @return 影响行数，0 表示关联已存在
     */
    int insertRelation(@Param("sampleId") Integer sampleId,
                       @Param("obsId") Integer obsId);

    /**
     * 删除某个样本的全部观察关联（删除样本前清理）。
     *
     * @param sampleId 样本 ID
     * @return 影响行数
     */
    int deleteRelationBySample(@Param("sampleId") Integer sampleId);

    /**
     * 按样本 ID 集合批量删除观察关联（批量删除样本前清理）。
     *
     * @param ids 样本主键集合
     * @return 影响行数
     */
    int deleteRelationsBySampleIds(@Param("ids") List<Integer> ids);

    /**
     * 统计某个样本关联的观察记录数。
     *
     * @param sampleId 样本 ID
     * @return 关联条数
     */
    int countRelation(@Param("sampleId") Integer sampleId);
}
