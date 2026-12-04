package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;

import java.util.List;

/** 社区服务 —— 帖子/评论/点赞/举报 */
public interface CommunityService {

    /** 创建帖子，状态 DRAFT */
    CommunityPost createPost(Integer authorId, String category, String title, String content);

    /** 更新帖子。草稿直接改；已发布帖子写入待审版本，不替换公开内容 */
    void updatePost(Integer postId, Integer authorId, String category, String title, String content);

    /** 提交审核：DRAFT → PENDING */
    void submitForReview(Integer postId, Integer authorId);

    /** 帖子列表分页（不传 status 时默认仅 PUBLISHED；status=REVIEW 为待审队列） */
    PageInfo<CommunityPost> listPosts(String category, String status, String keyword, int pageNum, int pageSize);

    /** 我的帖子，可按状态筛选 */
    PageInfo<CommunityPost> listMine(Integer authorId, String status, int pageNum, int pageSize);

    /** 点赞数 */
    int countLikes(Integer postId);

    /** 当前用户是否已点赞 */
    boolean hasLiked(Integer postId, Integer userId);

    /** 处理举报，可同时下架帖子 */
    void handleReport(Integer reportId, Integer handlerId, String handleResult, boolean offline);

    /** 举报列表，status 为空则查全部 */
    List<CommunityReport> listReports(Integer status);

    /** 获取帖子详情 */
    CommunityPost getPost(Integer postId);

    /** 审核帖子：auditStatus 1=通过(PUBLISHED) / 2=驳回(REJECTED) */
    void auditPost(Integer postId, Integer operatorId, Integer auditStatus, String auditComment);

    /** 发布：PENDING → PUBLISHED */
    void publishPost(Integer postId, Integer operatorId);

    /** 下线帖子：→ OFFLINE */
    void offlinePost(Integer postId, Integer operatorId);

    /** 删除帖子（作者本人或管理员） */
    void deletePost(Integer postId, Integer authorOrAdminId);

    /** 新增评论 */
    CommunityComment addComment(Integer postId, Integer userId, String content);

    /** 删除评论（评论作者） */
    void deleteComment(Integer commentId, Integer userId);

    /** 按帖子查评论列表（游客可见，仅正常状态） */
    List<CommunityComment> listCommentsByPost(Integer postId);

    /** 点赞（重复点赞因唯一约束抛 BusinessException） */
    void likePost(Integer postId, Integer userId);

    /** 取消点赞 */
    void unlikePost(Integer postId, Integer userId);

    /** 举报帖子或评论：targetType 由调用方传入 */
    CommunityReport report(Integer postOrCommentId, Integer userId, String reason);
}
