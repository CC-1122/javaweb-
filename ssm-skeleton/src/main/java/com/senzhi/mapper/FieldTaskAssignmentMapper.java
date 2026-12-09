package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAssignment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务分派记录 Mapper */
public interface FieldTaskAssignmentMapper {
    int insert(FieldTaskAssignment entity);

    int updateStatus(FieldTaskAssignment entity);

    FieldTaskAssignment selectById(@Param("assignId") Integer assignId);

    FieldTaskAssignment selectLatestByTask(@Param("taskId") Integer taskId);

    List<FieldTaskAssignment> selectByTaskId(@Param("taskId") Integer taskId);
}
