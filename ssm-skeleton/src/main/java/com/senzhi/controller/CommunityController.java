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

/**
 * 社区控制器 —— 科普社区里帖子的浏览、发布、审核、评论、点赞与举报处理。
 * <p>调用链：社区列表/详情/我的分享页、后台审核页 → 本类 → CommunityService → CommunityPostMapper / CommunityCommentMapper
 * / CommunityReportMapper → community_post、community_comment、community_report 等表。</p>
 * <p>权限：帖子列表与详情游客可看（但只能看到已发布内容，非管理员传 status 也会被强制改成 PUBLISHED）；
 * 发帖、编辑、删除、评论、点赞、举报都要求登录；审核、发布、下线、举报列表、举报处理需要 ADMIN 或 SUPER_ADMIN。
 * 未发布的帖子只有作者本人和管理员能看。</p>
 * <p>作者：森知团队</p>
 */
/** 社区 Controller —— 帖子 / 评论 / 点赞 / 举报 */
@RestController
@RequestMapping("/api/community/post")
public class CommunityController extends BaseController {

    @Autowired private CommunityService communityService;
    @Autowired private SysUserRoleService userRoleService;

    // ============== 帖子列表 / 详情 ==============

    /**
     * GET /api/community/post/list 分页浏览社区帖子（游客可访问，但只能看到已发布内容）。
     * @param category 帖子分类，可选（如植物、鸟类等）
     * @param status 状态筛选，可选；非管理员传任何值都会被强制改成 PUBLISHED，避免看到草稿/待审内容
     * @param keyword 标题/内容关键字，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于取登录用户判断是否管理员
     * @return Result.data 为 PageInfo，list 是 CommunityPost 列表（标题、摘要、封面图、作者、点赞数、发布时间等）
     */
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

    /**
     * GET /api/community/post/my 我的分享（草稿、待审核、被退回、已发布都在这里）。
     * @param status 状态筛选，可选（DRAFT/PENDING/PUBLISHED/REJECTED 等）
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageInfo，list 是我自己发布的 CommunityPost 列表
     */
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

    /**
     * GET /api/community/post/{postId} 帖子详情（登录用户会额外返回“我是否点过赞”）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于取登录用户（可为空表示游客）
     * @return Result.data 为 Map，键 post 是 CommunityPost（含 liked 标记）；帖子不存在返回 404，无权查看返回 403
     */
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

    /**
     * GET /api/community/post/{postId}/comments 取某帖子的全部评论（权限与帖子详情一致）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于取登录用户判断可见性
     * @return Result.data 为 List&lt;CommunityComment&gt;（评论内容、评论人、时间等）；帖子不存在 404，无权查看 403
     */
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

    /**
     * POST /api/community/post 创建一篇帖子，初始状态为草稿（之后需提交审核）。
     * @param category 帖子分类，必填
     * @param title 标题，必填
     * @param content 正文内容，必填
     * @param imageFileId 配图文件 ID，必填（先调上传接口拿到 fileId）
     * @param req 当前请求，用于从 Session 取登录用户作为作者
     * @return Result.data 为新建的 CommunityPost（状态 DRAFT）
     */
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
    /**
     * PUT /api/community/post/{postId} 修改自己的帖子（仅草稿状态可改）。
     * @param postId 帖子 ID（路径参数）
     * @param title 新标题，可选
     * @param content 新正文，可选
     * @param imageFileId 新配图文件 ID，可选
     * @param req 当前请求，用于从 Session 取登录用户（校验作者身份）
     * @return Result.data 为空；帖子不存在或不是本人帖子返回 403，非草稿状态的修改会被 Service 拒绝
     */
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

    /**
     * DELETE /api/community/post/{postId} 删除我自己的帖子。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验作者身份）
     * @return Result.data 为提示文案“分享已删除”
     */
    @DeleteMapping("/{postId}")
    public Result<?> delete(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.deletePost(postId, user.getUserId());
        return Result.ok("分享已删除");
    }

    /**
     * POST /api/community/post/batch-delete 批量删除我自己的帖子（逐条校验，失败原因逐条返回）。
     * @param ids 帖子 ID 列表（表单参数 ids）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每条失败原因，如不是本人帖子）
     */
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

    /**
     * POST /api/community/post/{postId}/submit 我把草稿提交审核（状态改为待审核）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验作者身份）
     * @return Result.data 为提示文案“已提交审核”
     */
    /** 提交审核 */
    @PostMapping("/{postId}/submit")
    public Result<?> submitAudit(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.submitForReview(postId, user.getUserId());
        return Result.ok("已提交审核");
    }

    /**
     * POST /api/community/post/{postId}/audit 管理员审核帖子。
     * @param postId 帖子 ID（路径参数）
     * @param pass 审核结果，必填，1 通过 / 其他值视为驳回
     * @param comment 审核意见/驳回原因，可选
     * @param req 当前请求，用于从 Session 取管理员身份
     * @return Result.data 为提示文案“审核通过”或“已驳回”
     */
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

    /**
     * POST /api/community/post/{postId}/publish 管理员把审核通过的帖子正式发布（之后游客可见）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取管理员身份
     * @return Result.data 为提示文案“已发布”
     */
    /** 管理员发布 */
    @PostMapping("/{postId}/publish")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> publish(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.publishPost(postId, user.getUserId());
        return Result.ok("已发布");
    }

    /**
     * POST /api/community/post/{postId}/offline 管理员把已发布的帖子下线（违规内容处理）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取管理员身份
     * @return Result.data 为提示文案“已下线”
     */
    /** 管理员下线 */
    @PostMapping("/{postId}/offline")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> offline(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.offlinePost(postId, user.getUserId());
        return Result.ok("已下线");
    }

    // ============== 评论 / 点赞 ==============

    /**
     * POST /api/community/post/{postId}/comment 给帖子发表一条评论。
     * @param postId 帖子 ID（路径参数）
     * @param content 评论内容，必填
     * @param req 当前请求，用于从 Session 取登录用户作为评论人
     * @return Result.data 为新建的 CommunityComment
     */
    /** 发表评论 */
    @PostMapping("/{postId}/comment")
    public Result<CommunityComment> comment(@PathVariable Integer postId,
                                             @RequestParam String content,
                                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        CommunityComment c = communityService.addComment(postId, user.getUserId(), content);
        return Result.ok("评论已发布", c);
    }

    /**
     * DELETE /api/community/post/comment/{commentId} 删除一条评论（评论作者或管理员可删）。
     * @param commentId 评论 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示删除成功
     */
    /** 删除评论 */
    @DeleteMapping("/comment/{commentId}")
    public Result<?> deleteComment(@PathVariable Integer commentId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.deleteComment(commentId, user.getUserId());
        return Result.ok();
    }

    /**
     * POST /api/community/post/{postId}/like 给帖子点赞（重复点赞由 Service 幂等处理）。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示点赞成功
     */
    /** 点赞 */
    @PostMapping("/{postId}/like")
    public Result<?> like(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.likePost(postId, user.getUserId());
        return Result.ok();
    }

    /**
     * DELETE /api/community/post/{postId}/like 取消点赞。
     * @param postId 帖子 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示取消成功
     */
    /** 取消点赞 */
    @DeleteMapping("/{postId}/like")
    public Result<?> unlike(@PathVariable Integer postId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        communityService.unlikePost(postId, user.getUserId());
        return Result.ok();
    }

    // ============== 举报 ==============

    /**
     * POST /api/community/post/report 举报帖子或评论（兼容旧参数 postId）。
     * @param targetId 被举报对象 ID，可选；与 postId 二选一
     * @param postId 旧版参数：被举报帖子 ID，可选；targetId 为空时用它
     * @param targetType 被举报对象类型，可选，缺省按 POST（帖子），也可传 COMMENT
     * @param reason 举报理由，必填
     * @param req 当前请求，用于从 Session 取登录用户作为举报人
     * @return Result.data 为新建的 CommunityReport
     */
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

    /**
     * GET /api/community/post/report/list 管理员分页查看举报记录。
     * @param status 处理状态，可选（如 0 待处理 / 1 已处理）
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 PageInfo，list 是 CommunityReport 列表（举报对象、理由、举报人、处理状态等）
     */
    @GetMapping("/report/list")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<PageInfo<CommunityReport>> reports(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(communityService.listReports(status, pageNum, pageSize));
    }

    /**
     * POST /api/community/post/report/{reportId}/handle 管理员处理一条举报。
     * @param reportId 举报记录 ID（路径参数）
     * @param status 处理状态，必填（如 1 已处理）
     * @param result 处理结果说明，必填
     * @param offline 是否同时把被举报内容下线，默认 false
     * @param req 当前请求，用于从 Session 取管理员身份作为处理人
     * @return Result.data 为提示文案“举报处理结果已保存”
     */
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

    /** 私有辅助：判断当前用户是否 ADMIN 或 SUPER_ADMIN（游客按非管理员处理）。 */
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
