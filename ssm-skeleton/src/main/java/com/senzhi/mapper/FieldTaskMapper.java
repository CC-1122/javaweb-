package com.senzhi.mapper;

import com.senzhi.entity.FieldTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 野外调查任务 Mapper */
/**
 * FieldTaskMapper —— 对应数据库 field_task 表（野外调查任务表），权限过滤时联 field_project 与 org_member 表。
 * <p>SQL 实现位于 resources/mapper/FieldTaskMapper.xml。</p>
 * <p>主要用途：任务管理模块，负责任务的创建、修改、逻辑删除，以及按数据权限的列表查询。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskMapper {
    /**
     * 按项目、作业区、执行人、状态查询任务（管理端使用，不做权限过滤）。
     *
     * @param projectId 所属调查项目 ID，null 表示不限
     * @param areaId 作业区 ID，null 表示不限
     * @param executorId 执行人 ID，null 表示不限
     * @param status 任务状态（如 PENDING 待执行 / IN_PROGRESS 进行中 / SUBMITTED 已提交 / ACCEPTED 已验收），null 表示不限
     * @return 任务列表
     */
    List<FieldTask> selectList(@Param("projectId") Integer projectId,
                               @Param("areaId") Integer areaId,
                               @Param("executorId") Integer executorId,
                               @Param("status") String status);

    /** 按单位过滤（项目归属单位），SQL 内完成，避免内存分页错乱 */
    /**
     * 按项目归属单位过滤任务列表（过滤在 SQL 内完成，保证分页结果正确）。
     *
     * @param executorId 执行人 ID，null 表示不限
     * @param status 任务状态，null 表示不限
     * @param orgId 项目所属单位 ID，用于限定单位范围
     * @return 任务列表
     */
    List<FieldTask> selectListByOrg(@Param("executorId") Integer executorId,
                                    @Param("status") String status,
                                    @Param("orgId") Integer orgId);

    /**
     * 按数据权限查询任务：平台管理员看全量；单位管理员看本单位项目下的任务；普通用户只看自己执行的任务。
     *
     * @param orgId 单位 ID 过滤条件，null 表示不限
     * @param executorId 执行人 ID 过滤条件，null 表示不限
     * @param status 任务状态，null 表示不限
     * @param userId 当前登录用户 ID，用于权限判断
     * @param orgManager 是否单位管理员；true 时按单位成员范围过滤
     * @param admin 是否平台管理员；true 时不做权限过滤
     * @return 当前用户可见的任务列表
     */
    List<FieldTask> selectAccessibleList(@Param("orgId") Integer orgId,
                                         @Param("executorId") Integer executorId,
                                         @Param("status") String status,
                                         @Param("userId") Integer userId,
                                         @Param("orgManager") boolean orgManager,
                                         @Param("admin") boolean admin);

    /**
     * 按主键查询任务详情。
     *
     * @param taskId 任务主键（field_task.task_id）
     * @return 任务实体；不存在时返回 null
     */
    FieldTask selectById(@Param("taskId") Integer taskId);

    /**
     * 新增调查任务。
     *
     * @param entity 任务实体，含项目、作业区、执行人、计划起止日期等
     * @return 影响行数，1 表示成功
     */
    int insert(FieldTask entity);
    /**
     * 按主键动态更新任务信息。
     *
     * @param entity 任务实体，按 taskId 定位
     * @return 影响行数
     */
    int update(FieldTask entity);

    /** 单独更新分区，允许把 sub_area_id 显式清空。 */
    /**
     * 单独更新任务的执行分区；允许把 sub_area_id 显式置空。
     *
     * @param taskId 任务 ID
     * @param subAreaId 分区 ID（field_sub_area.sub_area_id），传 null 表示清空分区
     * @return 影响行数
     */
    int updateSubArea(@Param("taskId") Integer taskId, @Param("subAreaId") Integer subAreaId);
    /**
     * 逻辑删除任务（deleted_flag 置 1）。
     *
     * @param taskId 任务 ID
     * @return 影响行数
     */
    int logicDelete(@Param("taskId") Integer taskId);
    /**
     * 统计任务数量（用于执行人工作量与状态统计）。
     *
     * @param executorId 执行人 ID，null 表示不限
     * @param status 任务状态，null 表示不限
     * @return 任务条数
     */
    int count(@Param("executorId") Integer executorId,
              @Param("status") String status);
}
