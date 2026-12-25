package com.senzhi.mapper;

import com.senzhi.entity.FieldTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 野外调查任务 Mapper，对应 field_task 表。
 * 负责任务主表的查询、创建、修改、逻辑删除和数量统计。
 */
public interface FieldTaskMapper {
    /**
     * 按项目、作业区、执行人、状态查询任务列表。
     * 参数为 null 时不参与筛选，只返回 deleted_flag = 0 的未删除任务。
     */
    List<FieldTask> selectList(@Param("projectId") Integer projectId,
                               @Param("areaId") Integer areaId,
                               @Param("executorId") Integer executorId,
                               @Param("status") String status);

    /**
     * 按项目所属单位查询任务。
     * 单位条件通过 field_project 的 EXISTS 子查询完成，保证 PageHelper 分页的 total 正确。
     */
    List<FieldTask> selectListByOrg(@Param("executorId") Integer executorId,
                                    @Param("status") String status,
                                    @Param("orgId") Integer orgId);

    /**
     * 查询当前用户有权访问的任务列表。
     * 管理员看全部；单位管理者看本单位；普通执行人只看 executor_id = 自己。
     */
    List<FieldTask> selectAccessibleList(@Param("orgId") Integer orgId,
                                         @Param("executorId") Integer executorId,
                                         @Param("status") String status,
                                         @Param("userId") Integer userId,
                                         @Param("orgManager") boolean orgManager,
                                         @Param("admin") boolean admin);

    /**
     * 按主键查询未删除的任务详情。
     */
    FieldTask selectById(@Param("taskId") Integer taskId);

    /**
     * 新建任务草稿，插入后由数据库回填自增 task_id。
     */
    int insert(FieldTask entity);

    /**
     * 按非空字段动态更新任务。
     * 状态流转、设置执行人、回写计划版本等操作都会复用这个方法。
     */
    int update(FieldTask entity);

    /**
     * 单独更新分区字段，允许把 sub_area_id 显式清空。
     */
    int updateSubArea(@Param("taskId") Integer taskId, @Param("subAreaId") Integer subAreaId);

    /**
     * 逻辑删除任务：只把 deleted_flag 改为 1，不物理删除历史数据。
     */
    int logicDelete(@Param("taskId") Integer taskId);

    /**
     * 按执行人和状态统计任务数量。
     */
    int count(@Param("executorId") Integer executorId,
              @Param("status") String status);
}
