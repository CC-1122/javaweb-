package com.senzhi.entity;

import java.time.LocalDateTime;

/** 任务分派记录 —— 对应 field_task_assignment 表 */
// 用途：任务分派与被分派人接单的过程记录。
// 注意：无展示扩展字段，所有字段均对应 field_task_assignment 表列。
// 作者：森知团队
public class FieldTaskAssignment {
    // 分派记录主键，自增
    private Integer assignId;
    // 被分派任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 分派时的任务负责人 ID，对应 sys_user.user_id
    private Integer leaderId;
    // 被分派的执行人 ID，对应 sys_user.user_id
    private Integer executorId;
    // 执行分派操作的人 ID，对应 sys_user.user_id
    private Integer assignedBy;
    // 分派时间（LocalDateTime）
    private LocalDateTime assignedAt;
    // 接单状态：ASSIGNED（已分派待接单）/ ACCEPTED（已接单）/ REJECTED（已拒接）
    private String  status;
    // 接单或拒接的时间，未响应时为空
    private LocalDateTime acceptedAt;
    // 分派备注
    private String  note;

    public FieldTaskAssignment() {}

    public Integer getAssignId()                       { return assignId; }
    public void setAssignId(Integer assignId)          { this.assignId = assignId; }
    public Integer getTaskId()                         { return taskId; }
    public void setTaskId(Integer taskId)              { this.taskId = taskId; }
    public Integer getLeaderId()                       { return leaderId; }
    public void setLeaderId(Integer leaderId)          { this.leaderId = leaderId; }
    public Integer getExecutorId()                     { return executorId; }
    public void setExecutorId(Integer executorId)      { this.executorId = executorId; }
    public Integer getAssignedBy()                     { return assignedBy; }
    public void setAssignedBy(Integer assignedBy)      { this.assignedBy = assignedBy; }
    public LocalDateTime getAssignedAt()               { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
    public String getStatus()                          { return status; }
    public void setStatus(String status)               { this.status = status; }
    public LocalDateTime getAcceptedAt()               { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public String getNote()                            { return note; }
    public void setNote(String note)                   { this.note = note; }
}
