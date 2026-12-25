package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAcceptance;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务成果验收记录 Mapper */
/**
 * FieldTaskAcceptanceMapper —— 对应数据库 field_task_acceptance 表（任务成果验收记录表）。
 * <p>SQL 实现位于 resources/mapper/FieldTaskAcceptanceMapper.xml。</p>
 * <p>主要用途：任务验收模块，记录每次验收的结论与意见，供任务详情展示历史验收情况。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskAcceptanceMapper {
    /**
     * 新增一条任务验收记录。
     *
     * @param entity 验收实体，含任务 ID、验收人、验收结论、验收意见
     * @return 影响行数，1 表示成功
     */
    int insert(FieldTaskAcceptance entity);

    /**
     * 查询某个任务的全部验收记录（按时间倒序即历史验收过程）。
     *
     * @param taskId 任务 ID（field_task.task_id）
     * @return 验收记录列表
     */
    List<FieldTaskAcceptance> selectByTaskId(@Param("taskId") Integer taskId);

    /**
     * 查询任务最近一次验收记录（详情页展示当前验收结论）。
     *
     * @param taskId 任务 ID
     * @return 最新一条验收记录；从未验收时返回 null
     */
    FieldTaskAcceptance selectLatestByTask(@Param("taskId") Integer taskId);
}
