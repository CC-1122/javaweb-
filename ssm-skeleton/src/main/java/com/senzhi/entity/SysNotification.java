package com.senzhi.entity;

import java.time.LocalDateTime;

/** 系统通知实体 —— 对应 sys_notification 表 */
// 用途：站内通知（任务派发、审核结果、专家答复等），在消息中心展示。
// 注意：无展示扩展字段，所有字段均对应 sys_notification 表列。
// 作者：森知团队
public class SysNotification {
    // 通知主键，自增
    private Integer notifId;
    // 接收人 ID，对应 sys_user.user_id
    private Integer receiverId;
    // 关联业务类型（如 TASK / QUESTION / REPORT），可为空
    private String  targetType;
    // 关联业务主键，点击通知时跳转到该对象详情
    private Integer targetId;
    // 通知正文（最长 500 字）
    private String  content;
    // 是否已读：0 未读 / 1 已读
    private Integer isRead;
    // 通知生成时间（LocalDateTime）
    private LocalDateTime createdAt;

    public SysNotification() {}

    public Integer getNotifId()                { return notifId; }
    public void setNotifId(Integer notifId)   { this.notifId = notifId; }
    public Integer getReceiverId()             { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }
    public String getTargetType()              { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getTargetId()               { return targetId; }
    public void setTargetId(Integer targetId) { this.targetId = targetId; }
    public String getContent()                 { return content; }
    public void setContent(String content)     { this.content = content; }
    public Integer getIsRead()                 { return isRead; }
    public void setIsRead(Integer isRead)      { this.isRead = isRead; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
