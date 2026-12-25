package com.senzhi.mapper;

import com.senzhi.entity.IdentifyTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 识别任务 Mapper */
/**
 * IdentifyTaskMapper —— 对应数据库 identify_task 表（AI 识别任务表）。
 * <p>SQL 实现位于 resources/mapper/IdentifyTaskMapper.xml。</p>
 * <p>主要用途：AI 识别模块，负责任务提交、状态流转（含并发抢占）、结果查询与统计。</p>
 * <p>作者：森知团队</p>
 */
public interface IdentifyTaskMapper {
    /**
     * 按提交人、介质类型、介质子类型、状态查询识别任务。
     *
     * @param submitterId 提交人 ID，null 表示不限
     * @param mediaType 介质类型（IMAGE 图片 / AUDIO 音频），null 表示不限
     * @param subType 介质子类型（进一步区分识别场景），null 表示不限
     * @param status 任务状态：PENDING 待处理 / PROCESSING 处理中 / SUCCESS 成功 / FAILED 失败，null 表示不限
     * @return 识别任务列表，按主键倒序
     */
    List<IdentifyTask> selectList(@Param("submitterId") Integer submitterId,
                                  @Param("mediaType") String mediaType,
                                  @Param("subType") String subType,
                                  @Param("status") String status);

    /**
     * 按主键查询识别任务。
     *
     * @param taskId 识别任务主键（identify_task.task_id）
     * @return 任务实体；不存在时返回 null
     */
    IdentifyTask selectById(@Param("taskId") Integer taskId);
    /**
     * 加行锁读取识别任务（SELECT ... FOR UPDATE），防止并发重复处理同一任务。
     *
     * @param taskId 识别任务主键
     * @return 任务实体；需在事务中调用
     */
    IdentifyTask lockById(@Param("taskId") Integer taskId);

    /**
     * 抢占任务开始推理：把状态从 PENDING/FAILED 改为 PROCESSING 并记录开始时间。
     *
     * @param taskId 识别任务主键
     * @return 影响行数；返回 0 表示任务已被其他请求抢占或状态不允许
     */
    int claimForInference(@Param("taskId") Integer taskId);
    /**
     * 新增识别任务（回填自增主键）。
     *
     * @param entity 任务实体，含提交人、介质类型、文件 ID、调用方式、初始状态
     * @return 影响行数，1 表示成功
     */
    int insert(IdentifyTask entity);
    /**
     * 按主键动态更新任务状态、开始/结束时间与错误信息。
     *
     * @param entity 任务实体，按 taskId 定位
     * @return 影响行数
     */
    int update(IdentifyTask entity);
    /**
     * 按主键删除识别任务。
     *
     * @param taskId 识别任务主键
     * @return 影响行数
     */
    int deleteById(@Param("taskId") Integer taskId);
    /**
     * 统计识别任务数量（用于个人统计与状态汇总）。
     *
     * @param submitterId 提交人 ID，null 表示不限
     * @param status 任务状态，null 表示不限
     * @return 任务条数
     */
    int count(@Param("submitterId") Integer submitterId,
              @Param("status") String status);

    /** 查询成功的任务结果 */
    /**
     * 查询识别任务的成功结果（仅 status = 'SUCCESS' 的任务）。
     *
     * @param taskId 识别任务主键
     * @return 任务实体；任务不存在或未成功时返回 null
     */
    IdentifyTask selectSuccessResult(@Param("taskId") Integer taskId);
}
