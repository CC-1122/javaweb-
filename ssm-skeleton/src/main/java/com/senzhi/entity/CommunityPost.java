package com.senzhi.entity;

import java.time.LocalDateTime;

/** 社区帖子实体 —— 对应 community_post 表 */
public class CommunityPost {
    private Integer postId;
    private Integer authorId;
    private String  category;
    private String  title;
    private String  content;
    private Integer obsId;
    private String  status;
    private String  auditComment;
    private Integer auditorId;
    private String  pendingCategory;
    private String  pendingTitle;
    private String  pendingContent;
    private Integer hasPending;
    private Integer likeCount;
    private Boolean liked;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CommunityPost() {}

    public Integer getPostId()                 { return postId; }
    public void setPostId(Integer postId)      { this.postId = postId; }
    public Integer getAuthorId()              { return authorId; }
    public void setAuthorId(Integer authorId)  { this.authorId = authorId; }
    public String getCategory()                { return category; }
    public void setCategory(String category)   { this.category = category; }
    public String getTitle()                   { return title; }
    public void setTitle(String title)         { this.title = title; }
    public String getContent()                 { return content; }
    public void setContent(String content)     { this.content = content; }
    public Integer getObsId()                  { return obsId; }
    public void setObsId(Integer obsId)        { this.obsId = obsId; }
    public String getStatus()                  { return status; }
    public void setStatus(String status)       { this.status = status; }
    public String getAuditComment()            { return auditComment; }
    public void setAuditComment(String auditComment) { this.auditComment = auditComment; }
    public Integer getAuditorId()              { return auditorId; }
    public void setAuditorId(Integer auditorId) { this.auditorId = auditorId; }
    public String getPendingCategory()         { return pendingCategory; }
    public void setPendingCategory(String pendingCategory) { this.pendingCategory = pendingCategory; }
    public String getPendingTitle()            { return pendingTitle; }
    public void setPendingTitle(String pendingTitle) { this.pendingTitle = pendingTitle; }
    public String getPendingContent()          { return pendingContent; }
    public void setPendingContent(String pendingContent) { this.pendingContent = pendingContent; }
    public Integer getHasPending()             { return hasPending; }
    public void setHasPending(Integer hasPending) { this.hasPending = hasPending; }
    public Integer getLikeCount()              { return likeCount; }
    public void setLikeCount(Integer likeCount) { this.likeCount = likeCount; }
    public Boolean getLiked()                  { return liked; }
    public void setLiked(Boolean liked)        { this.liked = liked; }
    public LocalDateTime getPublishedAt()      { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()        { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
