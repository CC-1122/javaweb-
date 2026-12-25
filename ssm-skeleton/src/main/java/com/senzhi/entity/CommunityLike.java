package com.senzhi.entity;

import java.time.LocalDateTime;

/** 点赞实体 —— 对应 community_like 表 */
// 用途：用户对社区帖子的点赞关系。
// 注意：无展示扩展字段，所有字段均对应 community_like 表列。
// 作者：森知团队
public class CommunityLike {
    // 点赞记录主键，自增
    private Integer id;
    // 被点赞帖子 ID，对应 community_post.post_id
    private Integer postId;
    // 点赞人 ID，对应 sys_user.user_id
    private Integer userId;
    // 点赞时间（LocalDateTime）；(post_id, user_id) 唯一，同一用户对同一帖只能赞一次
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
