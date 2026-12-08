package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.BizFile;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityLike;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;
import com.senzhi.mapper.BizFileMapper;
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
    @Autowired private BizFileMapper fileMapper;
    @Autowired private CommunityCommentMapper commentMapper;
    @Autowired private CommunityLikeMapper likeMapper;
    @Autowired private CommunityReportMapper reportMapper;
    @Autowired private NotificationService notificationService;

    private Integer requireOwnImage(Integer authorId, Integer imageFileId) {
        if (imageFileId == null) {
            throw new BusinessException("请上传观察照片");
        }
        BizFile file = fileMapper.selectById(imageFileId);
        if (file == null || file.getFileType() == null || !"IMAGE".equals(file.getFileType())) {
            throw new BusinessException("请上传图片文件");
        }
        if (file.getUploaderId() == null || !file.getUploaderId().equals(authorId)) {
            throw new BusinessException("只能使用自己上传的照片");
        }
        return imageFileId;
    }

    // ---- 帖子 ----

    @Override
    @Transactional
    public CommunityPost createPost(Integer authorId, String category, String title, String content, Integer imageFileId) {
        if (!"NOTE".equals(category) && !"SCIENCE".equals(category) && !"IDENTIFY_REQUEST".equals(category)) {
            throw new BusinessException("分享分类只能是 NOTE、SCIENCE 或 IDENTIFY_REQUEST");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException("帖子标题不能为空");
        }
        if (title.trim().length() > 100) throw new BusinessException("帖子标题不能超过 100 个字符");
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("帖子内容不能为空");
        }
        if (content.trim().length() > 10000) throw new BusinessException("帖子正文不能超过 10000 个字符");
        CommunityPost post = new CommunityPost();
        post.setAuthorId(authorId);
        post.setCategory(category);
        post.setTitle(title.trim());
        post.setContent(content.trim());
        post.setImageFileId(requireOwnImage(authorId, imageFileId));
        post.setStatus("DRAFT");
        post.setCreatedAt(LocalDateTime.now());
        postMapper.insert(post);
        return post;
    }

    @Override
    @Transactional
    public void updatePost(Integer postId, Integer authorId, String title, String content, Integer imageFileId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        if (!post.getAuthorId().equals(authorId)) {
            throw new BusinessException("无权修改该帖子");
        }
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus())) {
            throw new BusinessException("仅草稿或退回的分享可以修改");
        }
        post.setTitle(title);
        post.setContent(content);
        if (imageFileId != null) {
            post.setImageFileId(requireOwnImage(authorId, imageFileId));
        } else if (post.getImageFileId() == null) {
            throw new BusinessException("请上传观察照片");
        }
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
        postMapper.clearAuditComment(postId);
    }

    @Override
    public PageInfo<CommunityPost> listPosts(String category, String status, String keyword, int pageNum, int pageSize) {
        // 游客不传 status 时默认仅查已发布
        String effectiveStatus = (status == null) ? "PUBLISHED" : status;
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<CommunityPost> list = postMapper.selectList(null, category, effectiveStatus,
                keyword == null ? null : keyword.trim());
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<CommunityPost> listMyPosts(Integer authorId, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<CommunityPost>(postMapper.selectList(authorId, null, status, null));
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
        if (auditStatus == 2 && (auditComment == null || auditComment.trim().isEmpty())) {
            throw new BusinessException("退回修改时必须填写具体原因");
        }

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
        notificationService.send(post.getAuthorId(),
                auditStatus == 1 ? "您的社区分享已审核通过" : "您的社区分享被退回：" + auditComment,
                "POST", postId);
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
        if (!"DRAFT".equals(post.getStatus()) && !"REJECTED".equals(post.getStatus())) {
            throw new BusinessException("仅草稿或退回修改的分享可以删除");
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
        if (!"PUBLISHED".equals(post.getStatus())) throw new BusinessException("仅已发布内容可以点赞");
        if (likeMapper.count(postId, userId) > 0) {
            throw new BusinessException("您已经点过赞了");
        }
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

    @Override
    public boolean isLiked(Integer postId, Integer userId) {
        if (postId == null || userId == null) return false;
        return likeMapper.count(postId, userId) > 0;
    }

    // ---- 举报 ----

    @Override
    @Transactional
    public CommunityReport report(String targetType, Integer targetId, Integer userId, String reason) {
        if (targetId == null) throw new BusinessException("举报对象不能为空");
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessException("举报理由不能为空");
        }
        // targetType 由调用方明确指定，避免帖子/评论 ID 冲突时误判
        String type = (targetType == null || targetType.trim().isEmpty())
                ? "POST" : targetType.trim().toUpperCase();
        if ("POST".equals(type)) {
            if (postMapper.selectById(targetId) == null) {
                throw new BusinessException("被举报的帖子不存在");
            }
        } else if ("COMMENT".equals(type)) {
            if (commentMapper.selectById(targetId) == null) {
                throw new BusinessException("被举报的评论不存在");
            }
        } else {
            throw new BusinessException("举报类型只能是 POST 或 COMMENT");
        }

        CommunityReport report = new CommunityReport();
        report.setTargetType(type);
        report.setTargetId(targetId);
        report.setReporterId(userId);
        report.setReason(reason.trim());
        report.setStatus(0);
        report.setCreatedAt(LocalDateTime.now());
        reportMapper.insert(report);
        return report;
    }

    @Override
    public PageInfo<CommunityReport> listReports(Integer status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<CommunityReport>(reportMapper.selectList(null, null, null, status));
    }

    @Override
    @Transactional
    public void handleReport(Integer reportId, Integer operatorId, Integer status, String result, boolean offline) {
        CommunityReport report = reportMapper.selectById(reportId);
        if (report == null) throw new BusinessException("举报记录不存在");
        if (report.getStatus() != null && report.getStatus() != 0) throw new BusinessException("该举报已处理");
        if (status == null || (status != 1 && status != 2)) throw new BusinessException("处理状态不正确");
        if (result == null || result.trim().isEmpty()) throw new BusinessException("处理意见不能为空");
        if (offline && !"POST".equals(report.getTargetType())) {
            throw new BusinessException("当前仅支持下架被举报帖子");
        }
        if (offline) {
            CommunityPost post = postMapper.selectById(report.getTargetId());
            if (post == null) throw new BusinessException("被举报帖子不存在");
            offlinePost(post.getPostId(), operatorId);
        }
        report.setStatus(status);
        report.setHandlerId(operatorId);
        report.setHandleResult(result.trim());
        report.setHandledAt(LocalDateTime.now());
        reportMapper.update(report);
        notificationService.send(report.getReporterId(), "您的社区举报已有处理结果：" + result.trim(),
                "REPORT", reportId);
    }
}
