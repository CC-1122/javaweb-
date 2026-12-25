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

/**
 * 专家问答控制器 —— 覆盖“申请成为专家 → 管理员审核 → 用户提问 → 分派/接单 → 回复/要求补充 → 公开或私密”的完整链路，以及专家复核结论。
 * <p>调用链：专家申请页、专家工作台、我的提问页、后台分派页 → 本类 → ExpertService → ExpertProfileMapper / ExpertQuestionMapper /
 * ExpertReplyMapper / BizVerificationMapper → expert_profile、expert_question、expert_reply、biz_verification 表。</p>
 * <p>权限：公开问题列表、问题详情中的已公开内容游客可看；申请专家、我的资料、提问、补充材料、改可见性需要登录；
 * 专家审核、待审核列表、可用专家、分派与关闭问题、待分派列表需要 ADMIN/SUPER_ADMIN；待核实列表需要 EXPERT/ADMIN/SUPER_ADMIN；
 * 提交核实结论、我的问题、接单、拒绝、回复、要求补充材料仅 EXPERT 可用。私密问题只有提问人、管理员和该问题指派的专家能看。</p>
 * <p>作者：森知团队</p>
 */
/** 专家全链路 Controller —— 认证 / 问题 / 复核 */
@RestController
@RequestMapping("/api/expert")
public class ExpertController extends BaseController {

    @Autowired private ExpertService expertService;
    @Autowired private SysUserRoleService userRoleService;

    // ============== 专家认证 ==============

    /**
     * POST /api/expert/apply 提交“申请成为专家”，进入待审核状态。
     * @param fieldDirection 擅长领域/研究方向，必填
     * @param bio 个人简介，可选
     * @param certFileId 资质证明材料文件 ID，可选（先走文件上传接口）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为新建的 ExpertProfile（状态为待审核）
     */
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

    /**
     * GET /api/expert/my-profile 查我自己的专家档案。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 ExpertProfile（含 expertId、领域、审核状态）；没申请过则为 null
     */
    /** 我的专家资料 */
    @GetMapping("/my-profile")
    public Result<ExpertProfile> myProfile(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ExpertProfile p = expertService.getProfileByUser(user.getUserId());
        return Result.ok(p);
    }

    /**
     * PUT /api/expert/{profileId}/audit 管理员审核专家申请（通过后会授予 EXPERT 角色）。
     * @param profileId 专家档案 ID（路径参数）
     * @param auditStatus 审核结果，必填（1 通过 / 2 驳回，具体取值由 ExpertService 解释）
     * @param auditComment 审核意见/驳回原因，可选
     * @param req 当前请求，用于从 Session 取管理员身份作为审核人
     * @return Result.data 为提示文案“审核完成”
     */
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

    /**
     * GET /api/expert/pending-audit 管理员查看待审核的专家申请列表。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 List&lt;ExpertProfile&gt;（待审核申请）
     */
    /** 管理员：待审核专家申请列表 */
    @GetMapping("/pending-audit")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<List<ExpertProfile>> pendingAudit(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPendingAudit(pageNum, pageSize));
    }

    /**
     * GET /api/expert/available 管理员查看当前可接单的专家，用于分派问题。
     * @return Result.data 为 List&lt;ExpertProfile&gt;（状态正常、可接受问题的专家档案）
     */
    @GetMapping("/available")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<List<ExpertProfile>> availableExperts() {
        return Result.ok(expertService.listAvailableExperts());
    }

    /**
     * POST /api/expert/question/{qId}/assign 管理员把某个问题分派给指定专家。
     * @param qId 问题 ID（路径参数）
     * @param expertId 专家档案 ID（注意不是用户 ID），必填
     * @param req 当前请求，用于从 Session 取管理员身份作为分派人
     * @return Result.data 为提示文案“问题已分派”
     */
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

    /**
     * POST /api/expert/question/{qId}/close 管理员关闭问题，不再接受回复。
     * @param qId 问题 ID（路径参数）
     * @param req 当前请求，用于从 Session 取管理员身份
     * @return Result.data 为提示文案“问题已关闭”
     */
    /** 管理员：关闭问题 */
    @PostMapping("/question/{qId}/close")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> close(@PathVariable Integer qId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.closeQuestion(qId, user.getUserId());
        return Result.ok("问题已关闭");
    }

    /**
     * GET /api/expert/verification/pending 专家/管理员查看待复核的识别结果列表。
     * @param req 当前请求，用于从 Session 取登录用户；若其有专家档案则只取分给本人的待复核项
     * @return Result.data 为列表，每项是待复核信息的 Map（被复核对象类型、ID、内容摘要等）
     */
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

    /**
     * POST /api/expert/verification 专家提交对某个识别结果/观察记录的核实结论。
     * @param targetType 被核实对象类型，必填（如 IDENTIFY 识别结果、OBSERVATION 观察记录）
     * @param targetId 被核实对象 ID，必填
     * @param conclusion 核实结论，必填（如认可/更正为某物种）
     * @param opinion 补充意见，可选
     * @param req 当前请求，用于从 Session 取登录用户并解析其专家档案
     * @return Result.data 为新建的 BizVerification
     */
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

    /**
     * GET /api/expert/questions 专家查看分派给自己或待自己处理的问题。
     * @param status 问题状态，可选（如 PENDING_ASSIGN/ACCEPTED/REPLIED 等）
     * @param keyword 标题/内容关键字，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户并解析专家档案
     * @return Result.data 为 PageInfo，list 是 ExpertQuestion 列表
     */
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

    /**
     * POST /api/expert/question/{qId}/accept 专家接受问题（进入处理中）。
     * @param qId 问题 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（服务内部按 userId 查专家档案，必须传 userId）
     * @return Result.data 为提示文案“已接受该问题”
     */
    /** 接受问题 */
    @PostMapping("/question/{qId}/accept")
    @RequireRole({"EXPERT"})
    public Result<?> accept(@PathVariable Integer qId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        // acceptQuestion 内部按 userId 查专家档案，这里必须传 userId
        expertService.acceptQuestion(qId, user.getUserId());
        return Result.ok("已接受该问题");
    }

    /**
     * POST /api/expert/question/{qId}/reject 专家拒绝问题（可填拒绝原因）。
     * @param qId 问题 ID（路径参数）
     * @param reason 拒绝原因，可选
     * @param req 当前请求，用于从 Session 取登录用户（服务内部按 userId 查专家档案）
     * @return Result.data 为提示文案“已拒绝该问题”
     */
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

    /**
     * POST /api/expert/question/{qId}/reply 专家回复问题，回复成功后通知提问人。
     * @param qId 问题 ID（路径参数）
     * @param content 回复正文，必填
     * @param req 当前请求，用于从 Session 取登录用户并解析专家档案
     * @return Result.data 为新建的 ExpertReply
     */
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

    /**
     * POST /api/expert/question/{qId}/need-supply 专家要求提问人补充材料（如更清晰的照片、采集地点）。
     * @param qId 问题 ID（路径参数）
     * @param content 需要补充什么材料，必填
     * @param req 当前请求，用于从 Session 取登录用户（服务内部按 userId 查专家档案）
     * @return Result.data 为提示文案“已通知提问人补充材料”
     */
    @PostMapping("/question/{qId}/need-supply")
    @RequireRole({"EXPERT"})
    public Result<?> needSupply(@PathVariable Integer qId,
                                @RequestParam String content,
                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.requestSupply(qId, user.getUserId(), content);
        return Result.ok("已通知提问人补充材料");
    }

    /**
     * POST /api/expert/question/{qId}/supply 提问人提交专家要求的补充材料，问题回到专家可继续处理的状态。
     * @param qId 问题 ID（路径参数）
     * @param content 补充的材料说明，必填
     * @param req 当前请求，用于从 Session 取登录用户（服务层校验是否为提问人）
     * @return Result.data 为提示文案“补充材料已提交，专家可以继续处理”
     */
    @PostMapping("/question/{qId}/supply")
    public Result<?> supply(@PathVariable Integer qId,
                            @RequestParam String content,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        expertService.supplyQuestion(qId, user.getUserId(), content);
        return Result.ok("补充材料已提交，专家可以继续处理");
    }

    // ============== 公开问题 API ==============

    /**
     * GET /api/expert/question/list 公开问答列表（游客可访问，只含标记为公开的问题）。
     * @param status 问题状态，可选
     * @param keyword 标题/内容关键字，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 PageInfo，list 是公开的 ExpertQuestion 列表
     */
    /** 公开问题列表（无 @RequireRole，任何人可访问） */
    @GetMapping("/question/list")
    public Result<PageInfo<ExpertQuestion>> publicQuestions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPublicQuestions(status, keyword, pageNum, pageSize));
    }

    /**
     * GET /api/expert/question/my 我提过的问题（含私密问题）。
     * @param status 问题状态，可选
     * @param keyword 标题/内容关键字，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户作为提问人
     * @return Result.data 为 PageInfo，list 是我提交的 ExpertQuestion 列表
     */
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

    /**
     * GET /api/expert/question/pending-assign 管理员查看待分派专家的问题。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 PageInfo，list 是待分派（PENDING_ASSIGN）的 ExpertQuestion 列表
     */
    @GetMapping("/question/pending-assign")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<PageInfo<ExpertQuestion>> pendingAssignments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(expertService.listPendingAssignments(pageNum, pageSize));
    }

    /**
     * GET /api/expert/question/{qId} 问题详情：问题本体 + 全部专家回复。
     * @param qId 问题 ID（路径参数）
     * @param req 当前请求，用于取登录用户判断可见性（游客也可看公开问题）
     * @return Result.data 为 Map：question（ExpertQuestion）、replies（List&lt;ExpertReply&gt;）；
     *         问题不存在返回 404，私密问题且不是提问人/管理员/受理专家则返回 403
     */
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

    /**
     * POST /api/expert/question 提交一个专家问题，等待管理员分派或专家接单。
     * @param title 问题标题，必填
     * @param background 问题背景/补充说明，可选
     * @param isPublic 是否公开展示，默认 false（私密）
     * @param req 当前请求，用于从 Session 取登录用户作为提问人
     * @return Result.data 为新建的 ExpertQuestion
     */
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

    /**
     * POST /api/expert/question/{qId}/visibility 提问人（或管理员）切换问题是否公开。
     * @param qId 问题 ID（路径参数）
     * @param isPublic 是否公开，必填，true 公开 / false 私密
     * @param req 当前请求，用于从 Session 取登录用户（校验是否为提问人或管理员）
     * @return Result.data 为提示文案“问答已公开”或“问答已设为私密”；问题不存在 404，无权操作 403
     */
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

    /** 私有辅助：判断能否查看某问题——公开问题任何人可看，否则限提问人、管理员、该问题指派的专家。 */
    private boolean canViewQuestion(ExpertQuestion q, SysUser user) {
        if (q.getIsPublic() != null && q.getIsPublic() == 1) return true;
        if (user == null) return false;
        if (user.getUserId().equals(q.getAskerId())) return true;
        if (hasRole(user, "ADMIN", "SUPER_ADMIN")) return true;
        ExpertProfile profile = expertService.getProfileByUser(user.getUserId());
        return profile != null && profile.getExpertId().equals(q.getExpertId());
    }

    /** 私有辅助：判断用户是否拥有给定角色码中的任意一个。 */
    private boolean hasRole(SysUser user, String... expected) {
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null) return false;
        for (String role : expected) if (roles.contains(role)) return true;
        return false;
    }
}
