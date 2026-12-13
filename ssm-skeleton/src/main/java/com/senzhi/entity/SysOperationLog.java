package com.senzhi.entity;

import java.time.LocalDateTime;

/** 操作日志实体 —— 对应 sys_operation_log 表 */
// 用途：系统操作审计日志，记录谁在什么时间做了什么、成功还是失败。
// 注意：无展示扩展字段，所有字段均对应 sys_operation_log 表列。
// 作者：森知团队
public class SysOperationLog {
    // 日志主键，自增（bigint）
    private Long    logId;
    // 操作人 ID，对应 sys_user.user_id
    private Integer operatorId;
    // 实际执行身份 ID（区别于登录账号，如以单位管理员身份操作）
    private Integer identityId;
    // 操作动作标识（如 TASK_ACCEPT / POST_AUDIT / LOGIN）
    private String  operation;
    // 操作对象类型（如 TASK / POST / USER），可为空
    private String  targetType;
    // 操作对象主键，指向由 targetType 指定的那张表
    private Integer targetId;
    // 操作详情（请求参数、变更前后值等，最长 2000 字）
    private String  detail;
    // 操作结果：SUCCESS（成功）/ FAIL（失败）
    private String  result;
    // 失败原因（result=FAIL 时填写）
    private String  failReason;
    // 操作时间（LocalDateTime）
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
