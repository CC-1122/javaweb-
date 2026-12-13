package com.senzhi.mapper;

import com.senzhi.entity.BizSample;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种样本 Mapper */
/**
 * BizSampleMapper —— 对应数据库 biz_sample 表（物种样本表，图片/音频标本）。
 * <p>SQL 实现位于 resources/mapper/BizSampleMapper.xml。</p>
 * <p>主要用途：样本库模块的基础增删改查与统计（复杂联表查询见 SampleQueryMapper）。</p>
 * <p>作者：森知团队</p>
 */
public interface BizSampleMapper {
    /**
     * 按物种、介质类型、创建人、审核状态查询未删除的样本。
     *
     * @param speciesId 物种 ID，null 表示不限
     * @param mediaType 样本介质类型（IMAGE 图片 / AUDIO 音频），null 表示不限
     * @param creatorId 创建人 ID，null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @return 样本列表
     */
    List<BizSample> selectList(@Param("speciesId") Integer speciesId,
                               @Param("mediaType") String mediaType,
                               @Param("creatorId") Integer creatorId,
                               @Param("auditStatus") Integer auditStatus);

    /**
     * 按主键查询样本。
     *
     * @param sampleId 样本主键（biz_sample.sample_id）
     * @return 样本实体；不存在时返回 null
     */
    BizSample selectById(@Param("sampleId") Integer sampleId);

    /**
     * 新增样本记录（并回填自增主键）。
     *
     * @param entity 样本实体
     * @return 影响行数，1 表示成功
     */
    int insert(BizSample entity);
    /**
     * 按主键更新样本（物种归属、介质、作业区、审核状态等）。
     *
     * @param entity 样本实体，按 sampleId 定位
     * @return 影响行数
     */
    int update(BizSample entity);
    /**
     * 逻辑删除样本（deleted_flag 置 1）。
     *
     * @param sampleId 样本主键
     * @return 影响行数
     */
    int logicDelete(@Param("sampleId") Integer sampleId);
    /**
     * 统计样本数量。
     *
     * @param speciesId 物种 ID，null 表示不限
     * @param creatorId 创建人 ID，null 表示不限
     * @return 样本条数
     */
    int count(@Param("speciesId") Integer speciesId,
              @Param("creatorId") Integer creatorId);
}
