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
// 职责：CommunityService 的实现。帖子从草稿到发布的状态机、评论、点赞、举报处理全部在这里落地。
// 调用方：CommunityController、CommunityAdminController；依赖：CommunityPost/Comment/Like/Report 相关 Mapper、BizFileMapper（校验配图）、NotificationService（审核与举报结果通知）。
// 关键规则：写操作先查记录再校验"作者本人"；只有 DRAFT/REJECTED 能改、只有 PENDING 能审核、只有 PUBLISHED 能评论点赞；点赞同时做"先查后插 + 唯一约束兜底"防重。
// 作者：森知团队
@Service
public class CommunityServiceImpl implements CommunityService {

    @Autowired private CommunityPostMapper postMapper;
    @Autowired private BizFileMapper fileMapper;
    @Autowired private CommunityCommentMapper commentMapper;
    @Autowired private CommunityLikeMapper likeMapper;
    @Autowired private CommunityReportMapper reportMapper;
    @Autowired private NotificationService notificationService;

    // 配图校验：必须传、必须是 IMAGE 类型、必须是当前作者自己上传的文件，三项任一不满足直接抛业务异常。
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
    // 关键步骤：1. 校验分类属于 NOTE/SCIENCE/IDENTIFY_REQUEST；2. 校验标题非空且不超 100 字、正文非空且不超 10000 字；
    // 3. 校验配图归属；4. 置 status=DRAFT 后插入，等待作者提交审核。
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
    // 关键步骤：1. 查帖子（不存在抛异常）；2. 校验是作者本人；3. 校验状态是 DRAFT/REJECTED；
    // 4. 更新标题正文；5. 传了新图就校验归属并替换，没传新图且原帖无图则报错。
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
    // 关键步骤：1. 查帖子并校验作者本人；2. 只允许 DRAFT/REJECTED 提交；3. 状态改为 PENDING，并清空上一轮的审核意见（避免前端显示旧驳回理由）。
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
    // 关键步骤：1. status 为空时默认只查 PUBLISHED（游客视角）；2. 纠正每页条数并分页；3. 按分类 + 状态 + 关键字查询。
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
    // 关键步骤：1. 纠正每页条数并分页；2. 以 authorId 为过滤条件查"我的帖子"，状态可选，含草稿与驳回。
    public PageInfo<CommunityPost> listMyPosts(Integer authorId, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<CommunityPost>(postMapper.selectList(authorId, null, status, null));
    }

    @Override
    // 查帖子并做存在性兜底，不存在抛"帖子不存在"。
    public CommunityPost getPost(Integer postId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        return post;
    }

    @Override
    @Transactional
    // 关键步骤：1. 查帖子并要求状态为 PENDING；2. 校验审核结果值（驳回必须填原因）；3. 通过则置 PUBLISHED 并记发布时间，驳回则置 REJECTED；
    // 4. 写入审核意见；5. 给作者发站内通知（带 POST 类型与帖子 id，方便前端跳转）。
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
    // 关键步骤：1. 查帖子并要求状态为 PENDING；2. 置 PUBLISHED 并记录发布时间（不发通知，供管理端手工发布用）。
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
    // 关键步骤：1. 查帖子；2. 直接把状态改为 OFFLINE（数据保留，可追溯，不再出现在前台列表）。
    public void offlinePost(Integer postId, Integer operatorId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) throw new BusinessException("帖子不存在");
        post.setStatus("OFFLINE");
        postMapper.update(post);
    }

    @Override
    @Transactional
    // 关键步骤：1. 查帖子；2. 校验是作者本人（管理员删除走管理端其它入口）；3. 只允许 DRAFT/REJECTED 删除；4. 物理删除记录。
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
    // 关键步骤：1. 查帖子并要求状态为 PUBLISHED（草稿/驳回/下线不可评论）；2. 校验评论内容非空；3. 置 status=1 正常后插入。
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
    // 关键步骤：1. 查评论；2. 校验是评论作者本人；3. 物理删除该评论。
    public void deleteComment(Integer commentId, Integer userId) {
        CommunityComment comment = commentMapper.selectById(commentId);
        if (comment == null) throw new BusinessException("评论不存在");
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException("无权删除该评论");
        }
        commentMapper.deleteById(commentId);
    }

    @Override
    // 简单委托：只查 status=1（正常）的评论，已删除/隐藏的评论不出现在前台。
    public List<CommunityComment> listCommentsByPost(Integer postId) {
        return commentMapper.selectList(postId, null, 1);
    }

    // ---- 点赞 ----

    @Override
    @Transactional
    // 关键步骤：1. 查帖子并要求已发布；2. 先查是否已点赞；3. 插入点赞记录，若并发下仍触发唯一约束（DuplicateKeyException）则同样转成"已点过赞"的业务异常。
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
    // 关键步骤：1. 查该用户对该帖的点赞记录；2. 没有记录抛"尚未点赞"；3. 删除第一条点赞记录。
    public void unlikePost(Integer postId, Integer userId) {
        List<CommunityLike> list = likeMapper.selectList(postId, userId);
        if (list.isEmpty()) throw new BusinessException("尚未点赞，无法取消");
        likeMapper.deleteById(list.get(0).getId());
    }

    @Override
    // 入参任一为 null（游客未登录）直接返回 false，避免无意义查询。
    public boolean isLiked(Integer postId, Integer userId) {
        if (postId == null || userId == null) return false;
        return likeMapper.count(postId, userId) > 0;
    }

    // ---- 举报 ----

    @Override
    @Transactional
    // 关键步骤：1. 校验举报对象与理由非空；2. 归一化 targetType（缺省 POST）；3. 校验被举报的帖子/评论确实存在；
    // 4. 落库举报记录，状态 0 表示待处理。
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
    // 关键步骤：1. 纠正每页条数并分页；2. 按处理状态查举报列表（按时间倒序展示待处理在前）。
    public PageInfo<CommunityReport> listReports(Integer status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<CommunityReport>(reportMapper.selectList(null, null, null, status));
    }

    @Override
    @Transactional
    // 关键步骤：1. 查举报记录，已处理过的直接拒绝（防重复处理）；2. 校验处理状态与意见；3. 需要下架时先调 offlinePost 把帖子置 OFFLINE；
    // 4. 回填处理人、处理意见与处理时间；5. 通知举报人处理结果。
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
