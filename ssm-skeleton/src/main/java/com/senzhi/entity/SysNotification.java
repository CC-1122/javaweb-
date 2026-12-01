package com.senzhi.entity;

import java.time.LocalDateTime;

/** 系统通知实体 —— 对应 sys_notification 表 */
public class SysNotification {
    private Integer notifId;
    private Integer receiverId;
    private String  targetType;
    private Integer targetId;
    private String  content;
    private Integer isRead;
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
