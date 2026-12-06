package com.senzhi.entity;

import java.time.LocalDateTime;

/** 社区评论实体 —— 对应 community_comment 表 */
public class CommunityComment {
    private Integer commentId;
    private Integer postId;
    private Integer userId;
    private String  content;
    private Integer status;
    private LocalDateTime createdAt;

    public CommunityComment() {}

    public Integer getCommentId()              { return commentId; }
    public void setCommentId(Integer commentId) { this.commentId = commentId; }
    public Integer getPostId()                 { return postId; }
    public void setPostId(Integer postId)      { this.postId = postId; }
    public Integer getUserId()                 { return userId; }
    public void setUserId(Integer userId)      { this.userId = userId; }
    public String getContent()                 { return content; }
    public void setContent(String content)     { this.content = content; }
    public Integer getStatus()                 { return status; }
    public void setStatus(Integer status)      { this.status = status; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** 展示扩展字段：评论作者显示名，由查询 JOIN sys_user 填充 */
    private String authorName;

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
}
