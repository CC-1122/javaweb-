package com.senzhi.entity;

import java.time.LocalDateTime;

/** 无人机架次记录实体 —— 对应 field_drone_flight 表 */
public class FieldDroneFlight {
    private Integer flightId;
    private Integer taskId;
    private String  flightNo;
    private Integer operatorId;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String  note;
    private String  anomaly;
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
