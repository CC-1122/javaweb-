package com.senzhi.entity;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/** 专家答复实体 —— 对应 expert_reply 表 */
public class ExpertReply {
    private Integer replyId;
    private Integer qId;
    private Integer authorId;
    private String  content;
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
