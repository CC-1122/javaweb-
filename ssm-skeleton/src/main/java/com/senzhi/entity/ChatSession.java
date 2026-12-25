package com.senzhi.entity;

import java.time.LocalDateTime;

/** 问答会话实体 —— 对应 chat_session 表 */
// 用途：一次 AI 问答会话的头部信息，消息体在 chat_message 中。
// 注意：无展示扩展字段，所有字段均对应 chat_session 表列。
// 作者：森知团队
public class ChatSession {
    // 会话主键，自增
    private Integer sessionId;
    // 会话所属用户 ID，对应 sys_user.user_id
    private Integer userId;
    // 会话标题（通常取首条提问的摘要）
    private String  title;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 最后活跃时间（有新消息时更新）
    private LocalDateTime updatedAt;

    public ChatSession() {}

    public Integer getSessionId()               { return sessionId; }
    public void setSessionId(Integer sessionId) { this.sessionId = sessionId; }
    public Integer getUserId()                  { return userId; }
    public void setUserId(Integer userId)       { this.userId = userId; }
    public String getTitle()                    { return title; }
    public void setTitle(String title)          { this.title = title; }
    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()          { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
