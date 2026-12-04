package com.senzhi.entity;

import java.time.LocalDateTime;
import java.util.List;

/** 会话消息实体 —— 对应 chat_message 表 */
public class ChatMessage {
    private Integer msgId;
    private Integer sessionId;
    private String  msgType;
    private String  content;
    private String  answerMode;
    private LocalDateTime createdAt;
    private List<AnswerReference> references;

    public ChatMessage() {}

    public Integer getMsgId()                   { return msgId; }
    public void setMsgId(Integer msgId)        { this.msgId = msgId; }
    public Integer getSessionId()               { return sessionId; }
    public void setSessionId(Integer sessionId) { this.sessionId = sessionId; }
    public String getMsgType()                  { return msgType; }
    public void setMsgType(String msgType)      { this.msgType = msgType; }
    public String getContent()                  { return content; }
    public void setContent(String content)      { this.content = content; }
    public String getAnswerMode()               { return answerMode; }
    public void setAnswerMode(String answerMode) { this.answerMode = answerMode; }
    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<AnswerReference> getReferences() { return references; }
    public void setReferences(List<AnswerReference> references) { this.references = references; }
}
