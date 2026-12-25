package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAssignment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 任务分派记录 Mapper，对应 field_task_assignment 表。
 * 每次分派任务新增一条历史记录，旧记录保留，不做覆盖更新。
 */
public interface FieldTaskAssignmentMapper {
    /**
     * 新增一条分派历史，并回填自增 assign_id。
     * 调用位置：TaskServiceImpl.assign()。
     */
    int insert(FieldTaskAssignment entity);

    /**
     * 更新分派状态、接收时间和备注。
     * 预留给接收、拒绝等状态流转使用。
     */
    int updateStatus(FieldTaskAssignment entity);

    /**
     * 按分派记录主键查询。
     */
    FieldTaskAssignment selectById(@Param("assignId") Integer assignId);

    /**
     * 查询某个任务最新一条分派记录。
     */
    FieldTaskAssignment selectLatestByTask(@Param("taskId") Integer taskId);

    /**
     * 查询某个任务的全部分派历史，按 assign_id 倒序排列。
     */
    List<FieldTaskAssignment> selectByTaskId(@Param("taskId") Integer taskId);
}
