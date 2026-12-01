package com.senzhi.entity;

import java.time.LocalDateTime;

/** 操作日志实体 —— 对应 sys_operation_log 表 */
public class SysOperationLog {
    private Long    logId;
    private Integer operatorId;
    private Integer identityId;
    private String  operation;
    private String  targetType;
    private Integer targetId;
    private String  detail;
    private String  result;
    private String  failReason;
    private LocalDateTime createdAt;

    public SysOperationLog() {}

    public Long getLogId()                    { return logId; }
    public void setLogId(Long logId)          { this.logId = logId; }
    public Integer getOperatorId()             { return operatorId; }
    public void setOperatorId(Integer operatorId) { this.operatorId = operatorId; }
    public Integer getIdentityId()             { return identityId; }
    public void setIdentityId(Integer identityId) { this.identityId = identityId; }
    public String getOperation()               { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getTargetType()              { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()               { return targetId; }
    public void setTargetId(Integer targetId) { this.targetId = targetId; }
    public String getDetail()                 { return detail; }
    public void setDetail(String detail)       { this.detail = detail; }
    public String getResult()                 { return result; }
    public void setResult(String result)       { this.result = result; }
    public String getFailReason()              { return failReason; }
    public void setFailReason(String failReason) { this.failReason = failReason; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
