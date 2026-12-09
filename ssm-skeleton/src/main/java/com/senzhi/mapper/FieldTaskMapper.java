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

    /** 按单位过滤（项目归属单位），SQL 内完成，避免内存分页错乱 */
    List<FieldTask> selectListByOrg(@Param("executorId") Integer executorId,
                                    @Param("status") String status,
                                    @Param("orgId") Integer orgId);

    List<FieldTask> selectAccessibleList(@Param("orgId") Integer orgId,
                                         @Param("executorId") Integer executorId,
                                         @Param("status") String status,
                                         @Param("userId") Integer userId,
                                         @Param("orgManager") boolean orgManager,
                                         @Param("admin") boolean admin);

    FieldTask selectById(@Param("taskId") Integer taskId);

    int insert(FieldTask entity);
    int update(FieldTask entity);

    /** 单独更新分区，允许把 sub_area_id 显式清空。 */
    int updateSubArea(@Param("taskId") Integer taskId, @Param("subAreaId") Integer subAreaId);
    int logicDelete(@Param("taskId") Integer taskId);
    int count(@Param("executorId") Integer executorId,
              @Param("status") String status);
}
