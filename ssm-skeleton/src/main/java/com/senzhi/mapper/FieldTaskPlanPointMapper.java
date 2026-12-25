package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanPoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 快照计划点 Mapper，对应 field_task_plan_point 表。
 * 一个计划快照对应多条点位明细，发布时把草稿点位批量复制进来。
 */
public interface FieldTaskPlanPointMapper {
    /**
     * 批量插入某个快照下的所有计划点。
     * 调用位置：TaskServiceImpl.publish()。
     */
    int batchInsert(@Param("list") List<FieldTaskPlanPoint> list);

    /**
     * 按快照 ID 查询点位明细，按调查顺序排序。
     * 验收检查、执行要求和采集进度都通过它读取快照点位。
     */
    List<FieldTaskPlanPoint> selectBySnapshotId(@Param("snapshotId") Integer snapshotId);

    /**
     * 统计某个快照下的点位数量。
     */
    int countBySnapshotId(@Param("snapshotId") Integer snapshotId);
}
