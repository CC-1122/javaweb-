package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/** 专家答复实体 —— 对应 expert_reply 表 */
// 用途：专家问题下的答复记录（提问者可追加补充）。
// 注意：无展示扩展字段，所有字段均对应 expert_reply 表列。
// 作者：森知团队
public class ExpertReply {
    // 答复主键，自增
    private Integer replyId;
    // 所属问题 ID，对应 expert_question.q_id
    private Integer qId;
    // 答复人 ID（专家或提问者），对应 sys_user.user_id
    private Integer authorId;
    // 答复正文（长文本）
    private String  content;
    // 答复时间（LocalDateTime）
    private LocalDateTime createdAt;

    public ExpertReply() {}

    public Integer getReplyId()                { return replyId; }
    public void setReplyId(Integer replyId)    { this.replyId = replyId; }
    @JsonProperty("qId")
    public Integer getQId()                    { return qId; }
    @JsonProperty("qId")
    public void setQId(Integer qId)            { this.qId = qId; }
    public Integer getAuthorId()               { return authorId; }
    public void setAuthorId(Integer authorId)  { this.authorId = authorId; }
    public String getContent()                 { return content; }
    public void setContent(String content)     { this.content = content; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
