package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;
import com.senzhi.entity.SysUser;
import com.senzhi.service.CommunityService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 社区 Controller —— 帖子 / 评论 / 点赞 / 举报 */
@RestController
@RequestMapping("/api/community/post")
public class CommunityController extends BaseController {

    @Autowired private CommunityService communityService;
    @Autowired private SysUserRoleService userRoleService;

    // ============== 帖子列表 / 详情 ==============

    /** 列表（可按 category / status 筛选 + 分页） */
    @GetMapping("/list")
    public Result<PageInfo<CommunityPost>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        PageInfo<CommunityPost> info = communityService.listPosts(category, status, keyword, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 我的帖子（草稿、待审、已发布） */
    @GetMapping("/mine")
    public Result<PageInfo<CommunityPost>> mine(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(communityService.listMine(user.getUserId(), status, pageNum, pageSize));
    }

    /** 帖子详情。未发布内容只对作者和管理员可见，游客只看到已发布正文 */
    @GetMapping("/{postId:\\d+}")
    public Result<CommunityPost> detail(@PathVariable Integer postId, HttpServletRequest req) {
        CommunityPost p = communityService.getPost(postId);
        SysUser user = SessionUtil.getUser(req);
        boolean owner = user != null && user.getUserId().equals(p.getAuthorId());
        boolean staff = isStaff(user);
        if (!"PUBLISHED".equals(p.getStatus()) && !owner && !staff) {
            return Result.forbidden();
        }
        if (!owner && !staff) {
            p.setPendingTitle(null);
            p.setPendingContent(null);
            p.setPendingCategory(null);
        }
        p.setLikeCount(communityService.countLikes(postId));
        p.setLiked(user != null && communityService.hasLiked(postId, user.getUserId()));
        return Result.ok(p);
    }

    /** 帖子评论列表 */
    @GetMapping("/{postId}/comments")
    public Result<List<CommunityComment>> comments(@PathVariable Integer postId) {
        return Result.ok(communityService.listCommentsByPost(postId));
    }

    // ============== 帖子 CRUD ==============

    /** 创建草稿帖子 */
    @PostMapping
    public Result<CommunityPost> create(@RequestParam String category,
                                         @RequestParam String title,
                                         @RequestParam String content,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityPost p = communityService.createPost(
            user.getUserId(), category, title, content);
        return Result.ok("草稿已创建", p);
    }

    /** 编辑（仅 DRAFT 状态可改） */
    @PutMapping("/{postId:\\d+}")
    public Result<?> update(@PathVariable Integer postId,
                             @RequestParam(required = false) String category,
                             @RequestParam(required = false) String title,
                             @RequestParam(required = false) String content,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.updatePost(postId, user.getUserId(), category, title, content);
        CommunityPost existing = communityService.getPost(postId);
        if ("PUBLISHED".equals(existing.getStatus()) && existing.getHasPending() != null && existing.getHasPending() == 1) {
            return Result.ok("修改已保存为待审版本，通过后才会替换公开内容", null);
        }
        return Result.ok("已保存", null);
    }

    // ============== 提审 / 审核 / 发布 / 下线 ==============

    /** 提交审核 */
    @PostMapping("/{postId}/submit")
    public Result<?> submitAudit(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.submitForReview(postId, user.getUserId());
        return Result.ok("已提交审核");
    }

    /** 管理员审核 */
    @PostMapping("/{postId}/audit")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> audit(@PathVariable Integer postId,
                            @RequestParam Integer pass,
                            @RequestParam(required = false) String comment,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.auditPost(postId, user.getUserId(), pass, comment);
        return Result.ok(pass == 1 ? "审核通过" : "已驳回");
    }

    /** 管理员发布 */
    @PostMapping("/{postId}/publish")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> publish(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.publishPost(postId, user.getUserId());
        return Result.ok("已发布");
    }

    /** 管理员下线 */
    @PostMapping("/{postId}/offline")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> offline(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.offlinePost(postId, user.getUserId());
        return Result.ok("已下线");
    }

    // ============== 评论 / 点赞 ==============

    /** 发表评论 */
    @PostMapping("/{postId}/comment")
    public Result<CommunityComment> comment(@PathVariable Integer postId,
                                             @RequestParam String content,
                                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityComment c = communityService.addComment(postId, user.getUserId(), content);
        return Result.ok("评论已发布", c);
    }

    /** 删除评论 */
    @DeleteMapping("/comment/{commentId}")
    public Result<?> deleteComment(@PathVariable Integer commentId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.deleteComment(commentId, user.getUserId());
        return Result.ok();
    }

    /** 点赞 */
    @PostMapping("/{postId}/like")
    public Result<?> like(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.likePost(postId, user.getUserId());
        return Result.ok();
    }

    /** 取消点赞 */
    @DeleteMapping("/{postId}/like")
    public Result<?> unlike(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.unlikePost(postId, user.getUserId());
        return Result.ok();
    }

    // ============== 举报 ==============

    /** 举报 */
    @PostMapping("/report")
    public Result<CommunityReport> report(@RequestParam Integer postId,
                                           @RequestParam String reason,
                                           HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityReport r = communityService.report(postId, user.getUserId(), reason);
        return Result.ok("举报已提交", r);
    }

    /** 待处理举报 */
    @GetMapping("/report/list")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<List<CommunityReport>> reportList(@RequestParam(required = false) Integer status) {
        return Result.ok(communityService.listReports(status));
    }

    /** 处理举报。offline=1 时同时下架帖子 */
    @PostMapping("/report/{reportId}/handle")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> handleReport(@PathVariable Integer reportId,
                                   @RequestParam String result,
                                   @RequestParam(defaultValue = "0") Integer offline,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.handleReport(reportId, user.getUserId(), result, offline != null && offline == 1);
        return Result.ok("举报已处理");
    }

    private boolean isStaff(SysUser user) {
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        return roles.contains("ADMIN") || roles.contains("SUPER_ADMIN");
    }
}
