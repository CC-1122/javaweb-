package com.senzhi.entity;

import java.time.LocalDateTime;

/** 无人机架次记录实体 —— 对应 field_drone_flight 表 */
// 用途：无人机执行野外任务时的架次飞行记录，用于飞行合规与异常追溯。
// 注意：无展示扩展字段，所有字段均对应 field_drone_flight 表列。
// 作者：森知团队
public class FieldDroneFlight {
    // 架次主键，自增
    private Integer flightId;
    // 所属野外任务 ID，对应 field_task.task_id
    private Integer taskId;
    // 架次编号（对外可读的业务编号）
    private String  flightNo;
    // 飞手（操作员）ID，对应 sys_user.user_id
    private Integer operatorId;
    // 起飞时间（LocalDateTime）
    private LocalDateTime startedAt;
    // 降落时间（LocalDateTime），未结束时为空
    private LocalDateTime endedAt;
    // 备注说明（最长 1000 字）
    private String  note;
    // 异常情况记录（如失联、强制返航、天气突变）
    private String  anomaly;
    // 记录创建时间（LocalDateTime）
    private LocalDateTime createdAt;

    public FieldDroneFlight() {}

    public Integer getFlightId()                { return flightId; }
    public void setFlightId(Integer flightId)  { this.flightId = flightId; }
    public Integer getTaskId()                  { return taskId; }
    public void setTaskId(Integer taskId)      { this.taskId = taskId; }
    public String getFlightNo()                 { return flightNo; }
    public void setFlightNo(String flightNo)    { this.flightNo = flightNo; }
    public Integer getOperatorId()              { return operatorId; }
    public void setOperatorId(Integer operatorId) { this.operatorId = operatorId; }
    public LocalDateTime getStartedAt()         { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getEndedAt()           { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
    public String getNote()                     { return note; }
    public void setNote(String note)            { this.note = note; }
    public String getAnomaly()                  { return anomaly; }
    public void setAnomaly(String anomaly)      { this.anomaly = anomaly; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
