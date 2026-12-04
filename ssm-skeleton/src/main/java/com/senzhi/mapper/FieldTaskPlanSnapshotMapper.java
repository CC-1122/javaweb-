package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanSnapshot;
import org.apache.ibatis.annotations.Param;

/** 任务计划快照 Mapper */
public interface FieldTaskPlanSnapshotMapper {
    int insert(FieldTaskPlanSnapshot entity);

    FieldTaskPlanSnapshot selectById(@Param("snapshotId") Integer snapshotId);

    FieldTaskPlanSnapshot selectByTaskVersion(@Param("taskId") Integer taskId,
                                              @Param("planVersion") Integer planVersion);

    FieldTaskPlanSnapshot selectLatestByTask(@Param("taskId") Integer taskId);
}
