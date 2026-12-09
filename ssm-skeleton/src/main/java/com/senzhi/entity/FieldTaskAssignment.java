package com.senzhi.entity;

import java.time.LocalDateTime;

/** 任务分派记录 —— 对应 field_task_assignment 表 */
public class FieldTaskAssignment {
    private Integer assignId;
    private Integer taskId;
    private Integer leaderId;
    private Integer executorId;
    private Integer assignedBy;
    private LocalDateTime assignedAt;
    private String  status;
    private LocalDateTime acceptedAt;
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
