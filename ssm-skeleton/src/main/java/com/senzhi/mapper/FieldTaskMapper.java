package com.senzhi.mapper;

import com.senzhi.entity.FieldTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 野外调查任务 Mapper */
public interface FieldTaskMapper {
    List<FieldTask> selectList(@Param("projectId") Integer projectId,
                               @Param("areaId") Integer areaId,
                               @Param("executorId") Integer executorId,
                               @Param("status") String status);

    FieldTask selectById(@Param("taskId") Integer taskId);

    int insert(FieldTask entity);
    int update(FieldTask entity);
    int logicDelete(@Param("taskId") Integer taskId);
    int count(@Param("executorId") Integer executorId,
              @Param("status") String status);
}
