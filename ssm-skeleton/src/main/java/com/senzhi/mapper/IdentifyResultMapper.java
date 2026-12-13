package com.senzhi.mapper;

import com.senzhi.entity.IdentifyResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 识别结果 Mapper */
/**
 * IdentifyResultMapper —— 对应数据库 identify_result 表（AI 识别结果表），关联查询会用到 identify_task、biz_file、biz_sample、biz_sample_relation、biz_observation。
 * <p>SQL 实现位于 resources/mapper/IdentifyResultMapper.xml。</p>
 * <p>主要用途：AI 识别模块，保存每次识别的候选物种与置信度，并支持结果复核确认后写入观察记录。</p>
 * <p>作者：森知团队</p>
 */
public interface IdentifyResultMapper {
    /**
     * 按识别任务、物种查询识别结果，按排名升序。
     *
     * @param taskId 识别任务 ID（identify_task.task_id），null 表示不限
     * @param speciesId 物种 ID，null 表示不限
     * @return 识别结果列表
     */
    List<IdentifyResult> selectList(@Param("taskId") Integer taskId,
                                    @Param("speciesId") Integer speciesId);

    /**
     * 按主键查询单条识别结果。
     *
     * @param resultId 识别结果主键（identify_result.result_id）
     * @return 识别结果实体；不存在时返回 null
     */
    IdentifyResult selectById(@Param("resultId") Integer resultId);

    /**
     * 加行锁读取识别结果（SELECT ... FOR UPDATE），用于复核确认时避免并发重复写数据。
     *
     * @param id 识别结果主键
     * @return 识别结果实体；需在事务中调用
     */
    IdentifyResult lockResult(@Param("id") Integer id);
    /**
     * 查找唯一可绑定到该识别结果的观察记录 ID（按样本关联与时间先后自动匹配，或多条命中时返回 null）。
     *
     * @param id 识别结果 ID
     * @param obsId 指定绑定的观察记录 ID；传 null 时自动匹配
     * @return 唯一匹配的观察记录 ID；无匹配或不唯一时返回 null
     */
    Integer findObservation(@Param("id") Integer id, @Param("obsId") Integer obsId);
    /**
     * 新增识别结果（每个候选物种一条）。
     *
     * @param entity 识别结果实体，含任务 ID、物种、置信度、排名、标注 JSON、来源
     * @return 影响行数，1 表示成功
     */
    int insert(IdentifyResult entity);
    /**
     * 按主键动态更新识别结果（物种修正、置信度、复核状态等）。
     *
     * @param entity 识别结果实体，按 resultId 定位
     * @return 影响行数
     */
    int update(IdentifyResult entity);
    /**
     * 按主键删除识别结果。
     *
     * @param resultId 识别结果主键
     * @return 影响行数
     */
    int deleteById(@Param("resultId") Integer resultId);
    /**
     * 统计某个识别任务下的结果条数。
     *
     * @param taskId 识别任务 ID，null 表示不限
     * @return 结果条数
     */
    int count(@Param("taskId") Integer taskId);

    /** 删除某任务下的全部识别结果（失败时清理半截数据） */
    /**
     * 删除某个任务下的全部识别结果（识别失败时清理半截数据）。
     *
     * @param taskId 识别任务 ID
     * @return 影响行数
     */
    int deleteByTaskId(@Param("taskId") Integer taskId);
}
