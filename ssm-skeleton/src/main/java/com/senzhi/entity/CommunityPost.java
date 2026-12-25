package com.senzhi.entity;

import java.time.LocalDateTime;

/** 社区帖子实体 —— 对应 community_post 表 */
// 用途：社区（科普/随笔/求鉴定）帖子主体。
// 注意：authorName、viewCount、likeCount、commentCount、liked 为展示扩展字段（JOIN 或子查询得出），其余字段均对应 community_post 表列。
// 作者：森知团队
public class CommunityPost {
    // 帖子主键，自增
    private Integer postId;
    // 发帖人 ID，对应 sys_user.user_id
    private Integer authorId;
    // 帖子分类：NOTE（随笔）/ SCIENCE（科普）/ IDENTIFY_REQUEST（求鉴定）
    private String  category;
    // 帖子标题
    private String  title;
    // 帖子正文（纯文本）
    private String  content;
    // 配图文件 ID，对应 biz_file.file_id
    private Integer imageFileId;
    // 关联的观察记录 ID，对应 biz_observation.obs_id，可空
    private Integer obsId;
    // 状态：DRAFT（草稿）/ PENDING（待审核）/ PUBLISHED（已发布）/ REJECTED（已驳回）/ OFFLINE（已下架）
    private String  status;
    // 审核意见/驳回原因
    private String  auditComment;
    // 通过审核并对外发布的时间，未发布时为空
    private LocalDateTime publishedAt;
    // 创建时间（LocalDateTime）
    private LocalDateTime createdAt;
    // 最后更新时间（LocalDateTime）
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
    // 展示扩展字段：浏览量，由访问统计或子查询填充
    private Integer viewCount;
    // 展示扩展字段：点赞数，由 community_like 统计得出
    private Integer likeCount;
    // 展示扩展字段：评论数，由 community_comment 统计得出
    private Integer commentCount;
    // 展示扩展字段：当前登录用户是否已点赞（true 已赞 / false 未赞）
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
