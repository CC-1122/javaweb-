package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizVerification;
import com.senzhi.entity.ExpertProfile;
import com.senzhi.entity.ExpertQuestion;
import com.senzhi.entity.ExpertReply;
import com.senzhi.entity.SysUser;
import com.senzhi.service.ExpertService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 专家全链路 Controller —— 认证 / 问题 / 复核 */
@RestController
@RequestMapping("/api/expert")
public class ExpertController extends BaseController {

    @Autowired private ExpertService expertService;
    @Autowired private SysUserRoleService userRoleService;

    // ============== 专家认证 ==============

    /** 专家申请 */
    @PostMapping("/apply")
    public Result<ExpertProfile> apply(@RequestParam String fieldDirection,
                                        @RequestParam(required = false) String bio,
                                        @RequestParam(required = false) Integer certFileId,
                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.apply(user.getUserId(), fieldDirection, bio, certFileId);
        return Result.ok("申请已提交，等待审核", p);
    }

    /** 我的专家资料 */
    @GetMapping("/my-profile")
    public Result<ExpertProfile> myProfile(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        return Result.ok(p);
    }

    /** 管理员审核专家申请 */
    @PutMapping("/{profileId}/audit")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> audit(@PathVariable Integer profileId,
                            @RequestParam Integer auditStatus,
                            @RequestParam(required = false) String auditComment,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.auditExpert(profileId, auditStatus, auditComment, user.getUserId());
        return Result.ok("审核完成");
    }

    /** 管理员：待审核专家申请列表 */
    @GetMapping("/pending-audit")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<List<ExpertProfile>> pendingAudit(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPendingAudit(pageNum, pageSize));
    }

    @GetMapping("/available")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<List<ExpertProfile>> availableExperts() {
        return Result.ok(expertService.listAvailableExperts());
    }

    /** 管理员：把问题分派给专家（expertId 为专家档案ID） */
    @PostMapping("/question/{qId}/assign")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> assign(@PathVariable Integer qId,
                            @RequestParam Integer expertId,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.assignQuestion(qId, expertId, user.getUserId());
        return Result.ok("问题已分派");
    }

    /** 管理员：关闭问题 */
    @PostMapping("/question/{qId}/close")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> close(@PathVariable Integer qId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.closeQuestion(qId, user.getUserId());
        return Result.ok("问题已关闭");
    }

    /** 待核实列表（专家/管理员查看待复核的记录） */
    @GetMapping("/verification/pending")
    @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})
    public Result<List<Map<String, Object>>> pendingVerification(
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        List<Map<String, Object>> pending = expertService.getPendingVerifications(
            p != null ? p.getExpertId() : null);
        return Result.ok(pending);
    }

    /** 专家提交核实结论 */
    @PostMapping("/verification")
    @RequireRole({"EXPERT"})
    public Result<BizVerification> submitVerification(@RequestParam String targetType,
                                                       @RequestParam Integer targetId,
                                                       @RequestParam String conclusion,
                                                       @RequestParam(required = false) String opinion,
                                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        BizVerification v = expertService.verify(
            p != null ? p.getExpertId() : null, targetType, targetId, conclusion, opinion);
        return Result.ok("核实结论已提交", v);
    }

    // ============== 专家问题处理 ==============

    /** 我的待处理问题（专家视角） */
    @GetMapping("/questions")
    @RequireRole({"EXPERT"})
    public Result<PageInfo<ExpertQuestion>> myQuestions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        PageInfo<ExpertQuestion> info = expertService.getQuestionsByExpert(
            p != null ? p.getExpertId() : null, status, keyword, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 接受问题 */
    @PostMapping("/question/{qId}/accept")
    @RequireRole({"EXPERT"})
    public Result<?> accept(@PathVariable Integer qId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        // acceptQuestion 内部按 userId 查专家档案，这里必须传 userId
        expertService.acceptQuestion(qId, user.getUserId());
        return Result.ok("已接受该问题");
    }

    /** 拒绝问题 */
    @PostMapping("/question/{qId}/reject")
    @RequireRole({"EXPERT"})
    public Result<?> reject(@PathVariable Integer qId,
                             @RequestParam(required = false) String reason,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        // rejectQuestion 内部按 userId 查专家档案
        expertService.rejectQuestion(qId, user.getUserId(), reason);
        return Result.ok("已拒绝该问题");
    }

    /** 回复问题 */
    @PostMapping("/question/{qId}/reply")
    @RequireRole({"EXPERT"})
    public Result<ExpertReply> reply(@PathVariable Integer qId,
                                      @RequestParam String content,
                                      HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        ExpertReply r = expertService.replyQuestion(
            qId, p != null ? p.getExpertId() : null, content);
        return Result.ok("回复已提交", r);
    }

    @PostMapping("/question/{qId}/need-supply")
    @RequireRole({"EXPERT"})
    public Result<?> needSupply(@PathVariable Integer qId,
                                @RequestParam String content,
                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.requestSupply(qId, user.getUserId(), content);
        return Result.ok("已通知提问人补充材料");
    }

    @PostMapping("/question/{qId}/supply")
    public Result<?> supply(@PathVariable Integer qId,
                            @RequestParam String content,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.supplyQuestion(qId, user.getUserId(), content);
        return Result.ok("补充材料已提交，专家可以继续处理");
    }

    // ============== 公开问题 API ==============

    /** 公开问题列表（无 @RequireRole，任何人可访问） */
    @GetMapping("/question/list")
    public Result<PageInfo<ExpertQuestion>> publicQuestions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPublicQuestions(status, keyword, pageNum, pageSize));
    }

    @GetMapping("/question/my")
    public Result<PageInfo<ExpertQuestion>> mySubmittedQuestions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(expertService.listMyQuestions(user.getUserId(), status, keyword, pageNum, pageSize));
    }

    @GetMapping("/question/pending-assign")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<PageInfo<ExpertQuestion>> pendingAssignments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPendingAssignments(pageNum, pageSize));
    }

    /** 问题详情 */
    @GetMapping("/question/{qId}")
    public Result<Map<String, Object>> questionDetail(@PathVariable Integer qId,
                                                       HttpServletRequest req) {
        ExpertQuestion q = expertService.getQuestion(qId);
        if (q == null) return Result.notFound();
        SysUser user = SessionUtil.getUser(req);
        if (!canViewQuestion(q, user)) return Result.forbidden();
        List<ExpertReply> replies = expertService.listReplies(qId);
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("question", q);
        m.put("replies", replies);
        return Result.ok(m);
    }

    /** 用户提问 */
    @PostMapping("/question")
    public Result<ExpertQuestion> askQuestion(@RequestParam String title,
                                               @RequestParam(required = false) String background,
                                               @RequestParam(defaultValue = "false") boolean isPublic,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertQuestion q = expertService.createQuestion(user.getUserId(), title, background, isPublic);
        return Result.ok("问题已提交，等待专家接单", q);
    }

    /** 提问人决定问答是否公开展示。 */
    @PostMapping("/question/{qId}/visibility")
    public Result<?> questionVisibility(@PathVariable Integer qId,
                                        @RequestParam boolean isPublic,
                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertQuestion q = expertService.getQuestion(qId);
        if (q == null) return Result.notFound();
        if (!user.getUserId().equals(q.getAskerId()) && !hasRole(user, "ADMIN", "SUPER_ADMIN")) {
            return Result.forbidden();
        }
        q.setIsPublic(isPublic ? 1 : 0);
        expertService.updateQuestionVisibility(q);
        return Result.ok(isPublic ? "问答已公开" : "问答已设为私密");
    }

    private boolean canViewQuestion(ExpertQuestion q, SysUser user) {
        if (q.getIsPublic() != null && q.getIsPublic() == 1) return true;
        if (user == null) return false;
        if (user.getUserId().equals(q.getAskerId())) return true;
        if (hasRole(user, "ADMIN", "SUPER_ADMIN")) return true;
        ExpertProfile profile = expertService.getProfileByUser(user.getUserId());
        return profile != null && profile.getExpertId().equals(q.getExpertId());
    }

    private boolean hasRole(SysUser user, String... expected) {
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null) return false;
        for (String role : expected) if (roles.contains(role)) return true;
        return false;
    }
}
