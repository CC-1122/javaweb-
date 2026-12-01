package com.senzhi.entity;

import java.time.LocalDateTime;

/** 问答会话实体 —— 对应 chat_session 表 */
public class ChatSession {
    private Integer sessionId;
    private Integer userId;
    private String  title;
    private LocalDateTime createdAt;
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
