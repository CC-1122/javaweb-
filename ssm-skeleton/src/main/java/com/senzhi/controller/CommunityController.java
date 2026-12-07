package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;
import com.senzhi.entity.SysUser;
import com.senzhi.service.CommunityService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

    /** 列表：非管理员只能看到已发布内容 */
    @GetMapping("/list")
    public Result<PageInfo<CommunityPost>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (!isAdmin(user)) {
            status = "PUBLISHED";   // 防止普通用户通过 status 参数查看草稿/待审内容
        }
        PageInfo<CommunityPost> info = communityService.listPosts(category, status, keyword, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 我的草稿、待审核、退回与已发布内容。 */
    @GetMapping("/my")
    public Result<PageInfo<CommunityPost>> myPosts(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(communityService.listMyPosts(user.getUserId(), status, pageNum, pageSize));
    }

    /** 帖子详情：未发布内容仅作者与管理员可见 */
    @GetMapping("/{postId}")
    public Result<Map<String, Object>> detail(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser viewer = SessionUtil.getUser(req);
        CommunityPost p = communityService.getPost(postId);
        if (p == null) return Result.notFound();
        if (!canView(p, viewer)) return Result.forbidden();
        if (viewer != null) {
            p.setLiked(communityService.isLiked(postId, viewer.getUserId()));
        }

        Map<String, Object> m = new HashMap<String, Object>();
        m.put("post", p);
        return Result.ok(m);
    }

    /** 帖子评论列表：与详情同权限 */
    @GetMapping("/{postId}/comments")
    public Result<List<CommunityComment>> comments(@PathVariable Integer postId,
                                                   HttpServletRequest req) {
        CommunityPost p = communityService.getPost(postId);
        if (p == null) return Result.notFound();
        if (!canView(p, SessionUtil.getUser(req))) return Result.forbidden();
        return Result.ok(communityService.listCommentsByPost(postId));
    }

    // ============== 帖子 CRUD ==============

    /** 创建草稿帖子 */
    @PostMapping
    public Result<CommunityPost> create(@RequestParam String category,
                                         @RequestParam String title,
                                         @RequestParam String content,
                                         @RequestParam Integer imageFileId,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityPost p = communityService.createPost(
            user.getUserId(), category, title, content, imageFileId);
        return Result.ok("草稿已创建", p);
    }

    /** 编辑（仅 DRAFT 状态可改） */
    @PutMapping("/{postId}")
    public Result<?> update(@PathVariable Integer postId,
                             @RequestParam(required = false) String title,
                             @RequestParam(required = false) String content,
                             @RequestParam(required = false) Integer imageFileId,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityPost existing = communityService.getPost(postId);
        if (existing == null || !existing.getAuthorId().equals(user.getUserId())) {
            return Result.forbidden();
        }
        communityService.updatePost(postId, user.getUserId(), title, content, imageFileId);
        return Result.ok();
    }

    @DeleteMapping("/{postId}")
    public Result<?> delete(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.deletePost(postId, user.getUserId());
        return Result.ok("分享已删除");
    }

    @PostMapping("/batch-delete")
    public Result<BatchResult> batchDelete(@RequestParam("ids") List<Integer> ids,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BatchResult result = new BatchResult();
        for (Integer id : ids) {
            try {
                communityService.deletePost(id, user.getUserId());
                result.success();
            } catch (BusinessException e) {
                result.fail(id, e.getMessage());
            }
        }
        return Result.ok(result);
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

    /**
     * 举报帖子或评论。
     * targetType 缺省按 POST；兼容旧参数 postId。
     */
    @PostMapping("/report")
    public Result<CommunityReport> report(
            @RequestParam(required = false) Integer targetId,
            @RequestParam(required = false) Integer postId,
            @RequestParam(required = false) String targetType,
            @RequestParam String reason,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer id = targetId != null ? targetId : postId;
        CommunityReport r = communityService.report(targetType, id, user.getUserId(), reason);
        return Result.ok("举报已提交", r);
    }

    @GetMapping("/report/list")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<PageInfo<CommunityReport>> reports(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(communityService.listReports(status, pageNum, pageSize));
    }

    @PostMapping("/report/{reportId}/handle")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> handleReport(@PathVariable Integer reportId,
                                  @RequestParam Integer status,
                                  @RequestParam String result,
                                  @RequestParam(defaultValue = "false") boolean offline,
                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.handleReport(reportId, user.getUserId(), status, result, offline);
        return Result.ok("举报处理结果已保存");
    }

    // ============== 权限工具 ==============

    private boolean isAdmin(SysUser user) {
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }

    /** 已发布内容所有人可见；未发布内容仅作者/管理员可见 */
    private boolean canView(CommunityPost post, SysUser user) {
        if (post == null) return false;
        if ("PUBLISHED".equals(post.getStatus())) return true;
        if (user == null) return false;
        if (post.getAuthorId() != null && post.getAuthorId().equals(user.getUserId())) return true;
        return isAdmin(user);
    }
}
