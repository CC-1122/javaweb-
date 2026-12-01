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
    public void updatePost(Integer postId, Integer authorId, String title, String content) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!post.getAuthorId().equals(authorId)) {
            throw new BusinessException("无权修改该帖子");
        }
        if (!"DRAFT".equals(post.getStatus())) {
            throw new BusinessException("仅草稿状态可修改");
        }
        post.setTitle(title);
        post.setContent(content);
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
    public PageInfo<CommunityPost> listPosts(String category, String status, int pageNum, int pageSize) {
        // 游客不传 status 时默认仅查已发布
        String effectiveStatus = (status == null) ? "PUBLISHED" : status;
        PageHelper.startPage(pageNum, pageSize);
        List<CommunityPost> list = postMapper.selectList(null, category, effectiveStatus, null);
        return new PageInfo<>(list);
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
        if (!"PENDING".equals(post.getStatus())) {
            throw new BusinessException("仅待审核状态可审核");
        }
        if (auditStatus == null) throw new BusinessException("审核结果不能为空");

        if (auditStatus == 1) {
            // 通过
            post.setStatus("PUBLISHED");
            post.setPublishedAt(LocalDateTime.now());
        } else if (auditStatus == 2) {
            // 驳回
            post.setStatus("REJECTED");
        } else {
            throw new BusinessException("未知审核结果: " + auditStatus);
        }
        post.setAuditComment(auditComment);
        postMapper.update(post);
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
}
