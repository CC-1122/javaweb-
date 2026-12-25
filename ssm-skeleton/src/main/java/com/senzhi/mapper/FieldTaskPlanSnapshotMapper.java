package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanSnapshot;
import org.apache.ibatis.annotations.Param;

/**
 * 任务计划快照 Mapper，对应 field_task_plan_snapshot 表。
 * 每次发布任务插入一条新快照，旧版本保留，不做覆盖更新。
 */
public interface FieldTaskPlanSnapshotMapper {
    /**
     * 插入一份新的计划快照，并回填自增 snapshot_id。
     * 调用位置：TaskServiceImpl.publish()。
     */
    int insert(FieldTaskPlanSnapshot entity);

    /**
     * 按快照主键查询快照详情。
     */
    FieldTaskPlanSnapshot selectById(@Param("snapshotId") Integer snapshotId);

    /**
     * 按任务 ID 和计划版本查询快照。
     * 发布前用来判断该版本是否已经存在，已存在则版本号加一再插入。
     */
    FieldTaskPlanSnapshot selectByTaskVersion(@Param("taskId") Integer taskId,
                                              @Param("planVersion") Integer planVersion);

    /**
     * 查询某个任务的最新版本快照。
     * 验收检查和“执行要求”都按最新快照执行。
     */
    FieldTaskPlanSnapshot selectLatestByTask(@Param("taskId") Integer taskId);
}
