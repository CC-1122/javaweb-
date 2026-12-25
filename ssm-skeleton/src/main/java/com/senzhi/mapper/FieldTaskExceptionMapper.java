package com.senzhi.mapper;

import com.senzhi.entity.FieldTaskException;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 任务异常/手工补位审批 Mapper，对应 field_task_exception 表。
 * 记录执行人提交的补位、漏点等申请，以及管理者的审批结果。
 */
public interface FieldTaskExceptionMapper {
    /**
     * 新增一条异常申请，初始状态通常为 PENDING。
     */
    int insert(FieldTaskException entity);

    /**
     * 审批异常申请：更新状态、审批人、审批意见和审批时间。
     */
    int update(FieldTaskException entity);

    /**
     * 按异常申请主键查询。
     */
    FieldTaskException selectById(@Param("exceptionId") Integer exceptionId);

    /**
     * 查询某个任务的异常申请，可按状态过滤。
     */
    List<FieldTaskException> selectByTaskId(@Param("taskId") Integer taskId,
                                            @Param("status") String status);

    /**
     * 统计某个任务已批准的异常数量。
     * 验收时用于计算已批准例外抵扣的必到点数量。
     */
    int countApprovedByTask(@Param("taskId") Integer taskId);
}
