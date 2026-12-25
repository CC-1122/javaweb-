package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAssignment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务分派记录 Mapper */
/**
 * FieldTaskAssignmentMapper —— 对应数据库 field_task_assignment 表（任务分派记录表）。
 * <p>SQL 实现位于 resources/mapper/FieldTaskAssignmentMapper.xml。</p>
 * <p>主要用途：任务分派模块，记录任务下发给哪位执行人及接收/完成状态。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskAssignmentMapper {
    /**
     * 新增一条任务分派记录。
     *
     * @param entity 分派实体，含任务 ID、被分派人、分派人、状态
     * @return 影响行数，1 表示成功
     */
    int insert(FieldTaskAssignment entity);

    /**
     * 更新分派记录的流转状态（接收、驳回、完成等）。
     *
     * @param entity 分派实体，需带 assignId 与新的 status
     * @return 影响行数
     */
    int updateStatus(FieldTaskAssignment entity);

    /**
     * 按主键查询分派记录。
     *
     * @param assignId 分派记录主键（field_task_assignment.assign_id）
     * @return 分派实体；不存在时返回 null
     */
    FieldTaskAssignment selectById(@Param("assignId") Integer assignId);

    /**
     * 查询某个任务最近一次分派记录（当前责任人）。
     *
     * @param taskId 任务 ID
     * @return 最新一条分派记录；未分派过时返回 null
     */
    FieldTaskAssignment selectLatestByTask(@Param("taskId") Integer taskId);

    /**
     * 查询某个任务的全部分派记录（分派历史）。
     *
     * @param taskId 任务 ID
     * @return 分派记录列表
     */
    List<FieldTaskAssignment> selectByTaskId(@Param("taskId") Integer taskId);
}
