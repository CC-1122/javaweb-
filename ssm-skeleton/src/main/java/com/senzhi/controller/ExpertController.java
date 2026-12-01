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

    // ============== 专家认证 ==============

    /** 专家申请 */
    @PostMapping("/apply")
    public Result<ExpertProfile> apply(@RequestParam String fieldDirection,
                                        @RequestParam(required = false) String bio,
                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.applyExpert(user.getUserId(), fieldDirection, bio);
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

    /** 待核实列表（管理员/运营查看待复核的记录） */
    @GetMapping("/verification/pending")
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
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        PageInfo<ExpertQuestion> info = expertService.getQuestionsByExpert(
            p != null ? p.getExpertId() : null, status, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 接受问题 */
    @PostMapping("/question/{qId}/accept")
    @RequireRole({"EXPERT"})
    public Result<?> accept(@PathVariable Integer qId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        expertService.acceptQuestion(qId, p != null ? p.getExpertId() : null);
        return Result.ok("已接受该问题");
    }

    /** 拒绝问题 */
    @PostMapping("/question/{qId}/reject")
    @RequireRole({"EXPERT"})
    public Result<?> reject(@PathVariable Integer qId,
                             @RequestParam(required = false) String reason,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        expertService.rejectQuestion(qId, p != null ? p.getExpertId() : null, reason);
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

    // ============== 公开问题 API ==============

    /** 公开问题列表（无 @RequireRole，任何人可访问） */
    @GetMapping("/question/list")
    public Result<PageInfo<ExpertQuestion>> publicQuestions(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPublicQuestions(status, pageNum, pageSize));
    }

    /** 问题详情 */
    @GetMapping("/question/{qId}")
    public Result<Map<String, Object>> questionDetail(@PathVariable Integer qId) {
        ExpertQuestion q = expertService.getQuestion(qId);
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
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertQuestion q = expertService.createQuestion(user.getUserId(), title, background);
        return Result.ok("问题已提交，等待专家接单", q);
    }
}
