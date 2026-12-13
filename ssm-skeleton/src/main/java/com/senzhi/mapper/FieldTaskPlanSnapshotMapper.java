package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanSnapshot;
import org.apache.ibatis.annotations.Param;

/** 任务计划快照 Mapper */
/**
 * FieldTaskPlanSnapshotMapper —— 对应数据库 field_task_plan_snapshot 表（任务计划快照表）。
 * <p>SQL 实现位于 resources/mapper/FieldTaskPlanSnapshotMapper.xml。</p>
 * <p>主要用途：任务计划模块，任务计划每调整一次生成一个版本快照，保证执行期数据可追溯。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskPlanSnapshotMapper {
    /**
     * 新增一条计划快照（回填自增主键）。
     *
     * @param entity 快照实体，含任务 ID、计划版本号、点位总数等
     * @return 影响行数，1 表示成功
     */
    int insert(FieldTaskPlanSnapshot entity);

    /**
     * 按主键查询计划快照。
     *
     * @param snapshotId 快照主键（field_task_plan_snapshot.snapshot_id）
     * @return 快照实体；不存在时返回 null
     */
    FieldTaskPlanSnapshot selectById(@Param("snapshotId") Integer snapshotId);

    /**
     * 按“任务 + 计划版本号”查询指定版本的计划快照。
     *
     * @param taskId 任务 ID
     * @param planVersion 计划版本号（每次调整计划递增）
     * @return 快照实体；该版本不存在时返回 null
     */
    FieldTaskPlanSnapshot selectByTaskVersion(@Param("taskId") Integer taskId,
                                              @Param("planVersion") Integer planVersion);

    /**
     * 查询某个任务最新版本的计划快照（当前生效计划）。
     *
     * @param taskId 任务 ID
     * @return 最新快照；从未生成计划时返回 null
     */
    FieldTaskPlanSnapshot selectLatestByTask(@Param("taskId") Integer taskId);
}
