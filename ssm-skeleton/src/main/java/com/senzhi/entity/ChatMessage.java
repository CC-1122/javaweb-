package com.senzhi.entity;

import java.time.LocalDateTime;
import java.util.List;

/** 会话消息实体 —— 对应 chat_message 表 */
// 用途：AI 问答会话中的一条消息（用户提问或助手回答）。
// 注意：references 为展示扩展字段（由 answer_reference 表查出后填充），其余字段均对应 chat_message 表列。
// 作者：森知团队
public class ChatMessage {
    // 消息主键，自增
    private Integer msgId;
    // 所属会话 ID，对应 chat_session.session_id
    private Integer sessionId;
    // 消息角色：USER（用户提问）/ ASSISTANT（AI 回答）
    private String  msgType;
    // 消息正文（纯文本）
    private String  content;
    // 回答生成方式：MOCK（模拟数据）/ KB（知识库检索）/ LLM（大模型生成）
    private String  answerMode;
    // 消息发送时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 展示扩展字段：本条回答引用的资料列表（来自 answer_reference），非表字段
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
