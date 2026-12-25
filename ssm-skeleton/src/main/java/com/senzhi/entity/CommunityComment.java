package com.senzhi.entity;

import java.time.LocalDateTime;

/** 社区评论实体 —— 对应 community_comment 表 */
// 用途：社区帖子下的评论。
// 注意：authorName 为展示扩展字段（JOIN sys_user 得到），其余字段均对应 community_comment 表列。
// 作者：森知团队
public class CommunityComment {
    // 评论主键，自增
    private Integer commentId;
    // 所属帖子 ID，对应 community_post.post_id
    private Integer postId;
    // 评论人 ID，对应 sys_user.user_id
    private Integer userId;
    // 评论内容（纯文本，最长 1000 字）
    private String  content;
    // 状态：1 正常显示 / 0 已隐藏（逻辑删除）
    private Integer status;
    // 评论时间（LocalDateTime）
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
