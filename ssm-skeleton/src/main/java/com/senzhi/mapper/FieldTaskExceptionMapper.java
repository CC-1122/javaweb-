package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskException;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务例外/手工补位审批 Mapper */
public interface FieldTaskExceptionMapper {
    int insert(FieldTaskException entity);

    int update(FieldTaskException entity);

    FieldTaskException selectById(@Param("exceptionId") Integer exceptionId);

    List<FieldTaskException> selectByTaskId(@Param("taskId") Integer taskId,
                                            @Param("status") String status);

    int countApprovedByTask(@Param("taskId") Integer taskId);
}
