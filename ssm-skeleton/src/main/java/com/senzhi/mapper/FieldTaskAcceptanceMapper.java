package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskAcceptance;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 任务成果验收记录 Mapper，对应 field_task_acceptance 表。
 * 每次验收通过或退回都会新增一条记录，保留当时的验收依据。
 */
public interface FieldTaskAcceptanceMapper {
    /**
     * 新增一条验收记录，result 为 PASS 或 REJECT。
     */
    int insert(FieldTaskAcceptance entity);

    /**
     * 查询某个任务的全部验收历史，按记录 ID 倒序排列。
     */
    List<FieldTaskAcceptance> selectByTaskId(@Param("taskId") Integer taskId);

    /**
     * 查询某个任务最新一条验收记录。
     */
    FieldTaskAcceptance selectLatestByTask(@Param("taskId") Integer taskId);
}
