package com.senzhi.entity;

import java.time.LocalDateTime;

/** 社区帖子实体 —— 对应 community_post 表 */
public class CommunityPost {
    private Integer postId;
    private Integer authorId;
    private String  category;
    private String  title;
    private String  content;
    private Integer imageFileId;
    private Integer obsId;
    private String  status;
    private String  auditComment;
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
    public Integer getImageFileId()            { return imageFileId; }
    public void setImageFileId(Integer imageFileId) { this.imageFileId = imageFileId; }
    public Integer getObsId()                  { return obsId; }
    public void setObsId(Integer obsId)        { this.obsId = obsId; }
    public String getStatus()                  { return status; }
    public void setStatus(String status)       { this.status = status; }
    public String getAuditComment()            { return auditComment; }
    public void setAuditComment(String auditComment) { this.auditComment = auditComment; }
    public LocalDateTime getPublishedAt()      { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt()        { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // ---- 展示扩展字段：非 community_post 表列，由查询 JOIN/子查询或 Service 填充 ----
    private String  authorName;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private Boolean liked;

    public String getAuthorName()                      { return authorName; }
    public void setAuthorName(String authorName)       { this.authorName = authorName; }
    public Integer getViewCount()                      { return viewCount; }
    public void setViewCount(Integer viewCount)        { this.viewCount = viewCount; }
    public Integer getLikeCount()                      { return likeCount; }
    public void setLikeCount(Integer likeCount)        { this.likeCount = likeCount; }
    public Integer getCommentCount()                   { return commentCount; }
    public void setCommentCount(Integer commentCount)  { this.commentCount = commentCount; }
    public Boolean getLiked()                          { return liked; }
    public void setLiked(Boolean liked)                { this.liked = liked; }
}
