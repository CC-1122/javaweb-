package com.senzhi.entity;

import java.time.LocalDateTime;

/** 点赞实体 —— 对应 community_like 表 */
public class CommunityLike {
    private Integer id;
    private Integer postId;
    private Integer userId;
    private LocalDateTime createdAt;

    public CommunityLike() {}

    public Integer getId()                  { return id; }
    public void setId(Integer id)           { this.id = id; }
    public Integer getPostId()              { return postId; }
    public void setPostId(Integer postId)   { this.postId = postId; }
    public Integer getUserId()              { return userId; }
    public void setUserId(Integer userId)   { this.userId = userId; }
    public LocalDateTime getCreatedAt()     { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
