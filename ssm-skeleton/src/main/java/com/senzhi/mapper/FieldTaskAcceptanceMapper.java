package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAcceptance;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务成果验收记录 Mapper */
public interface FieldTaskAcceptanceMapper {
    int insert(FieldTaskAcceptance entity);

    List<FieldTaskAcceptance> selectByTaskId(@Param("taskId") Integer taskId);

    FieldTaskAcceptance selectLatestByTask(@Param("taskId") Integer taskId);
}
