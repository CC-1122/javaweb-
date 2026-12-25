package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskException;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 任务例外/手工补位审批 Mapper */
/**
 * FieldTaskExceptionMapper —— 对应数据库 field_task_exception 表（任务例外/手工补位申请表）。
 * <p>SQL 实现位于 resources/mapper/FieldTaskExceptionMapper.xml。</p>
 * <p>主要用途：任务执行模块，处理执行中的例外申请（如超出计划点位手工补采）的提交与审批。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldTaskExceptionMapper {
    /**
     * 新增一条例外申请（手工补位等）。
     *
     * @param entity 例外实体，含任务 ID、申请人、例外类型、原因、审批状态
     * @return 影响行数，1 表示成功
     */
    int insert(FieldTaskException entity);

    /**
     * 更新例外申请（审批结论、审批人、审批时间等）。
     *
     * @param entity 例外实体，按 exceptionId 定位
     * @return 影响行数
     */
    int update(FieldTaskException entity);

    /**
     * 按主键查询例外申请。
     *
     * @param exceptionId 例外申请主键（field_task_exception.exception_id）
     * @return 例外实体；不存在时返回 null
     */
    FieldTaskException selectById(@Param("exceptionId") Integer exceptionId);

    /**
     * 查询某个任务下的例外申请列表。
     *
     * @param taskId 任务 ID
     * @param status 审批状态（如 PENDING 待审 / APPROVED 通过 / REJECTED 驳回），null 表示查全部
     * @return 例外申请列表
     */
    List<FieldTaskException> selectByTaskId(@Param("taskId") Integer taskId,
                                            @Param("status") String status);

    /**
     * 统计某个任务下已批准的例外条数（用于补位额度校验）。
     *
     * @param taskId 任务 ID
     * @return 已批准的例外条数
     */
    int countApprovedByTask(@Param("taskId") Integer taskId);
}
