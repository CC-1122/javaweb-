package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityLike;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;
import com.senzhi.mapper.CommunityCommentMapper;
import com.senzhi.mapper.CommunityLikeMapper;
import com.senzhi.mapper.CommunityPostMapper;
import com.senzhi.mapper.CommunityReportMapper;
import com.senzhi.service.CommunityService;
import com.senzhi.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 社区 Service 实现 —— 帖子/评论/点赞/举报 */
@Service
public class CommunityServiceImpl implements CommunityService {

    @Autowired private CommunityPostMapper postMapper;
    @Autowired private CommunityCommentMapper commentMapper;
    @Autowired private CommunityLikeMapper likeMapper;
    @Autowired private CommunityReportMapper reportMapper;
    @Autowired private NotificationService notificationService;

    // ---- 帖子 ----

    @Override
    @Transactional
    public CommunityPost createPost(Integer authorId, String category, String title, String content) {
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException("帖子标题不能为空");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("帖子内容不能为空");
        }
        CommunityPost post = new CommunityPost();
        post.setAuthorId(authorId);
        post.setCategory(category);
        post.setTitle(title);
        post.setContent(content);
        post.setStatus("DRAFT");
        post.setCreatedAt(LocalDateTime.now());
        postMapper.insert(post);
        return post;
    }

    @Override
    @Transactional
    public void updatePost(Integer postId, Integer authorId, String category, String title, String content) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!post.getAuthorId().equals(authorId)) {
            throw new BusinessException("无权修改该帖子");
        }
        if ("PUBLISHED".equals(post.getStatus())) {
            post.setPendingCategory(category == null ? post.getCategory() : category);
            post.setPendingTitle(title == null ? post.getTitle() : title);
            post.setPendingContent(content == null ? post.getContent() : content);
            post.setHasPending(1);
            postMapper.update(post);
            return;
        }
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus()) && !"PENDING".equals(post.getStatus())) {
            throw new BusinessException("当前状态不允许修改");
        }
        if (category != null) post.setCategory(category);
        if (title != null) post.setTitle(title);
        if (content != null) post.setContent(content);
        postMapper.update(post);
    }

    @Override
    @Transactional
    public void submitForReview(Integer postId, Integer authorId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!post.getAuthorId().equals(authorId)) {
            throw new BusinessException("无权操作该帖子");
        }
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus())) {
            throw new BusinessException("当前状态不允许提交审核");
        }
        post.setStatus("PENDING");
        post.setAuditComment(null);
        postMapper.update(post);
    }

    @Override
    public PageInfo<CommunityPost> listPosts(String category, String status, String keyword, int pageNum, int pageSize) {
        String title = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();
        PageHelper.startPage(pageNum, pageSize);
        List<CommunityPost> list;
        if (status != null && "REVIEW".equals(status.trim())) {
            list = postMapper.selectReview(title);
        } else {
            String effectiveStatus = (status == null || status.trim().isEmpty()) ? "PUBLISHED" : status.trim();
            list = postMapper.selectList(null, category, effectiveStatus, title);
        }
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<CommunityPost> listMine(Integer authorId, String status, int pageNum, int pageSize) {
        String effectiveStatus = (status == null || status.trim().isEmpty()) ? null : status.trim();
        PageHelper.startPage(pageNum, pageSize);
        List<CommunityPost> list = postMapper.selectList(authorId, null, effectiveStatus, null);
        return new PageInfo<>(list);
    }

    @Override
    public int countLikes(Integer postId) {
        return likeMapper.count(postId, null);
    }

    @Override
    public boolean hasLiked(Integer postId, Integer userId) {
        if (userId == null) return false;
        return likeMapper.count(postId, userId) > 0;
    }

    @Override
    public CommunityPost getPost(Integer postId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        return post;
    }

    @Override
    @Transactional
    public void auditPost(Integer postId, Integer operatorId, Integer auditStatus, String auditComment) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (auditStatus == null) throw new BusinessException("审核结果不能为空");
        boolean pendingEdit = post.getHasPending() != null && post.getHasPending() == 1;
        boolean pendingNew = "PENDING".equals(post.getStatus());
        if (!pendingEdit && !pendingNew) {
            throw new BusinessException("当前没有待审核内容");
        }
        post.setAuditorId(operatorId);
        post.setAuditComment(auditComment);

        if (auditStatus == 1) {
            if (pendingEdit) {
                postMapper.applyPending(post);
            }
            if (pendingNew) {
                post.setStatus("PUBLISHED");
                post.setPublishedAt(LocalDateTime.now());
                postMapper.update(post);
            }
        } else if (auditStatus == 2) {
            if (pendingEdit) {
                postMapper.clearPending(post);
            }
            if (pendingNew) {
                post.setStatus("REJECTED");
                postMapper.update(post);
            }
            String reason = (auditComment == null || auditComment.trim().isEmpty()) ? "未填写原因" : auditComment.trim();
            notificationService.send(post.getAuthorId(),
                    "你的帖子《" + post.getTitle() + "》未通过审核：" + reason,
                    "POST", post.getPostId());
        } else {
            throw new BusinessException("未知审核结果: " + auditStatus);
        }
    }

    @Override
    @Transactional
    public void publishPost(Integer postId, Integer operatorId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!"PENDING".equals(post.getStatus())) {
            throw new BusinessException("仅待审核状态可发布");
        }
        post.setStatus("PUBLISHED");
        post.setPublishedAt(LocalDateTime.now());
        postMapper.update(post);
    }

    @Override
    @Transactional
    public void offlinePost(Integer postId, Integer operatorId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        post.setStatus("OFFLINE");
        post.setAuditorId(operatorId);
        postMapper.update(post);
    }

    @Override
    @Transactional
    public void deletePost(Integer postId, Integer authorOrAdminId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!post.getAuthorId().equals(authorOrAdminId)) {
            throw new BusinessException("无权删除该帖子");
        }
        postMapper.deleteById(postId);
    }

    // ---- 评论 ----

    @Override
    @Transactional
    public CommunityComment addComment(Integer postId, Integer userId, String content) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!"PUBLISHED".equals(post.getStatus())) {
            throw new BusinessException("仅已发布的帖子可评论");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("评论内容不能为空");
        }
        CommunityComment comment = new CommunityComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setStatus(1);
        comment.setCreatedAt(LocalDateTime.now());
        commentMapper.insert(comment);
        return comment;
    }

    @Override
    @Transactional
    public void deleteComment(Integer commentId, Integer userId) {
        CommunityComment comment = commentMapper.selectById(commentId);
        if (comment == null) throw new BusinessException("评论不存在");
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException("无权删除该评论");
        }
        commentMapper.deleteById(commentId);
    }

    @Override
    public List<CommunityComment> listCommentsByPost(Integer postId) {
        return commentMapper.selectList(postId, null, 1);
    }

    // ---- 点赞 ----

    @Override
    @Transactional
    public void likePost(Integer postId, Integer userId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        try {
            CommunityLike like = new CommunityLike();
            like.setPostId(postId);
            like.setUserId(userId);
            like.setCreatedAt(LocalDateTime.now());
            likeMapper.insert(like);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("您已经点过赞了");
        }
    }

    @Override
    @Transactional
    public void unlikePost(Integer postId, Integer userId) {
        List<CommunityLike> list = likeMapper.selectList(postId, userId);
        if (list.isEmpty()) throw new BusinessException("尚未点赞，无法取消");
        likeMapper.deleteById(list.get(0).getId());
    }

    // ---- 举报 ----

    @Override
    @Transactional
    public CommunityReport report(Integer postOrCommentId, Integer userId, String reason) {
        // 推断 targetType：先查帖子，再查评论
        String targetType;
        CommunityPost post = postMapper.selectById(postOrCommentId);
        if (post != null) {
            targetType = "POST";
        } else {
            CommunityComment comment = commentMapper.selectById(postOrCommentId);
            if (comment != null) {
                targetType = "COMMENT";
            } else {
                throw new BusinessException("被举报对象不存在");
            }
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessException("举报理由不能为空");
        }
        CommunityReport report = new CommunityReport();
        report.setTargetType(targetType);
        report.setTargetId(postOrCommentId);
        report.setReporterId(userId);
        report.setReason(reason);
        report.setStatus(0);
        report.setCreatedAt(LocalDateTime.now());
        reportMapper.insert(report);
        return report;
    }

    @Override
    @Transactional
    public void handleReport(Integer reportId, Integer handlerId, String handleResult, boolean offline) {
        CommunityReport report = reportMapper.selectById(reportId);
        if (report == null) throw new BusinessException("举报不存在");
        if (handleResult == null || handleResult.trim().isEmpty()) {
            throw new BusinessException("处理说明不能为空");
        }
        report.setStatus(1);
        report.setHandlerId(handlerId);
        report.setHandleResult(handleResult.trim());
        report.setHandledAt(LocalDateTime.now());
        reportMapper.update(report);
        if (offline && "POST".equals(report.getTargetType())) {
            offlinePost(report.getTargetId(), handlerId);
        }
    }

    @Override
    public List<CommunityReport> listReports(Integer status) {
        return reportMapper.selectList(null, null, null, status);
    }
}
