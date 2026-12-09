package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskPlanPoint;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 快照计划点 Mapper */
public interface FieldTaskPlanPointMapper {
    int batchInsert(@Param("list") List<FieldTaskPlanPoint> list);

    List<FieldTaskPlanPoint> selectBySnapshotId(@Param("snapshotId") Integer snapshotId);

    int countBySnapshotId(@Param("snapshotId") Integer snapshotId);
}
