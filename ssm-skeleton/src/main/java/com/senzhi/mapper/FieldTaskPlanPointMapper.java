package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanPoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 快照计划点 Mapper */
/**
 * FieldTaskPlanPointMapper —— 对应数据库 field_task_plan_point 表（计划快照点位表）。
 * <p>SQL 实现位于 resources/mapper/FieldTaskPlanPointMapper.xml。</p>
 * <p>主要用途：任务计划模块，保存每个计划快照版本中包含的点位明细，供执行与核对。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskPlanPointMapper {
    /**
     * 批量写入计划点（生成一份新的计划快照时一次性插入）。
     *
     * @param list 计划点实体列表，由 Service 组装
     * @return 影响行数，即实际插入的条数
     */
    int batchInsert(@Param("list") List<FieldTaskPlanPoint> list);

    /**
     * 查询某个计划快照下的全部计划点。
     *
     * @param snapshotId 计划快照 ID（field_task_plan_snapshot.snapshot_id）
     * @return 计划点列表
     */
    List<FieldTaskPlanPoint> selectBySnapshotId(@Param("snapshotId") Integer snapshotId);

    /**
     * 统计某个计划快照下的计划点数量（用于进度分母）。
     *
     * @param snapshotId 计划快照 ID
     * @return 计划点条数
     */
    int countBySnapshotId(@Param("snapshotId") Integer snapshotId);
}
