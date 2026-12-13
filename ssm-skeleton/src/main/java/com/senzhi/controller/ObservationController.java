package com.senzhi.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizObservation;
import com.senzhi.entity.ObservationView;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizObservationMapper;
import com.senzhi.mapper.ObservationQueryMapper;
import com.senzhi.service.NotificationService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 观察记录控制器 —— 野外观察记录的查询、详情、专家核实、附件补传、手工补位审批与删除。
 * <p>调用链：我的观察页/任务详情页/专家审核页 → 本类 → ObservationQueryMapper / BizObservationMapper / TaskService / NotificationService
 * → biz_observation、biz_sample、org_member、sys_notification 等表。</p>
 * <p>权限：列表与详情接口只要求登录，但内部按角色收敛数据范围——普通用户只能看自己的，ORG_MGR 能看本单位的，
 * ADMIN/SUPER_ADMIN/EXPERT 能看全部；核实接口需 EXPERT/ADMIN/SUPER_ADMIN，补传附件需 WORKER/ADMIN/SUPER_ADMIN，
 * 补位查询与审批需 ORG_MGR/ADMIN/SUPER_ADMIN；删除只允许本人且未核实的记录。游客无法访问任何接口。</p>
 * <p>作者：森知团队</p>
 */
/** 观察记录中心：我的观察、详情、专家核实、删除 */
@RestController
@RequestMapping("/api/observation")
public class ObservationController extends BaseController {

    @Autowired private ObservationQueryMapper queryMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private SysUserRoleService userRoleService;
    @Autowired private NotificationService notificationService;
    @Autowired private com.senzhi.mapper.OrgMemberMapper memberMapper;
    @Autowired private com.senzhi.service.TaskService taskService;

    /**
     * GET /api/observation/list 分页查询观察记录，并按当前用户角色自动收敛可见范围。
     * @param observerId 观察人 ID，可选；只有管理员/专家能按人筛选，普通用户的该参数会被忽略
     * @param taskId 所属任务 ID，可选
     * @param auditStatus 审核状态，可选（1 已通过 / 2 已驳回 / 0 待审核）
     * @param keyword 关键字，可选，模糊搜索物种名/地点等
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10；非法值（≤0 或 &gt;100）会被纠正为 10
     * @param req 当前请求，用于从 Session 取登录用户并判断其角色
     * @return Result.data 为 PageInfo，list 是 ObservationView 列表（观察人、物种、地点、经纬度、时间、审核状态等）
     */
    /** 观察记录列表：普通用户只看自己；管理员/专家/单位管理者可看全部或按人筛选 */
    @GetMapping("/list")
    public Result<PageInfo<ObservationView>> list(
            @RequestParam(required = false) Integer observerId,
            @RequestParam(required = false) Integer taskId,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        boolean broad = hasAny(user.getUserId(), "ADMIN", "SUPER_ADMIN", "EXPERT");
        boolean orgManager = hasAny(user.getUserId(), "ORG_MGR");
        List<Integer> orgIds = orgManager ? accessibleOrgIds(user.getUserId()) : java.util.Collections.<Integer>emptyList();

        Integer target = broad ? observerId : user.getUserId();
        if (!broad) target = user.getUserId();

        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<ObservationView> list;
        if (broad) {
            list = queryMapper.selectViewList(target, taskId, auditStatus, keyword, null);
        } else if (orgManager) {
            list = new java.util.ArrayList<ObservationView>();
            for (Integer orgId : orgIds) {
                list.addAll(queryMapper.selectViewList(observerId, taskId, auditStatus, keyword, orgId));
            }
        } else {
            list = queryMapper.selectViewList(target, taskId, auditStatus, keyword, null);
        }
        if (orgManager && observerId != null) {
            final Integer requestedObserver = observerId;
            list.removeIf(item -> !requestedObserver.equals(item.getObserverId()));
        }
        return Result.ok(new PageInfo<ObservationView>(list));
    }

    /**
     * GET /api/observation/{obsId} 查看一条观察记录详情。
     * @param obsId 观察记录 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（判断是否有权查看）
     * @return Result.data 为 ObservationView（含物种、地点、经纬度、生境、审核状态、附件等）
     * @throws BusinessException 404 记录不存在；403 既不是本人、也不是本单位管理者、也不是专家/管理员
     */
    /** 详情：本人 / 专家 / 管理员可见 */
    @GetMapping("/{obsId}")
    public Result<ObservationView> detail(@PathVariable Integer obsId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ObservationView v = queryMapper.selectViewById(obsId);
        if (v == null) throw new BusinessException(404, "观察记录不存在");
        boolean owner = v.getObserverId() != null && v.getObserverId().equals(user.getUserId());
        boolean orgAllowed = v.getOrgId() != null && accessibleOrgIds(user.getUserId()).contains(v.getOrgId())
                && hasAny(user.getUserId(), "ORG_MGR");
        if (!owner && !orgAllowed && !hasAny(user.getUserId(), "ADMIN", "SUPER_ADMIN", "EXPERT")) {
            throw new BusinessException(403, "无权查看该观察记录");
        }
        return Result.ok(v);
    }

    /**
     * POST /api/observation/{obsId}/audit 专家/管理员核实观察记录，并给观察人发一条站内通知。
     * @param obsId 观察记录 ID（路径参数）
     * @param status 审核结果，必填，1 通过 / 2 驳回
     * @param req 当前请求，用于从 Session 取登录用户（通知记录用）
     * @return Result.data 为提示文案“已核实”或“已驳回”
     * @throws BusinessException 400 审核结果不是 1 或 2；404 记录不存在或已删除
     */
    /** 专家/管理员核实（1=通过 2=驳回） */
    @PostMapping("/{obsId}/audit")
    @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})
    public Result<?> audit(@PathVariable Integer obsId,
                           @RequestParam Integer status,
                           HttpServletRequest req) {
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException(400, "审核结果只能是 1（通过）或 2（驳回）");
        }
        BizObservation o = obsMapper.selectById(obsId);
        if (o == null || (o.getDeletedFlag() != null && o.getDeletedFlag() == 1)) {
            throw new BusinessException(404, "观察记录不存在");
        }
        o.setAuditStatus(status);
        obsMapper.update(o);

        if (o.getObserverId() != null) {
            notificationService.send(o.getObserverId(),
                    status == 1 ? "您的观察记录已通过核实" : "您的观察记录被驳回，请核对",
                    "OBSERVATION", obsId);
        }
        return Result.ok(status == 1 ? "已核实" : "已驳回");
    }

    /**
     * POST /api/observation/{obsId}/attach 给观察记录补传附件（把已上传文件登记为样本并关联观察）。
     * @param obsId 观察记录 ID（路径参数）
     * @param fileIds 文件 ID 串，可选，多个用逗号或分号分隔（如 "12,13;14"）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每个失败文件的原因，便于前端重试）
     * @throws BusinessException 400 文件编号不是合法整数
     */
    /** 补传附件：建立样本并关联观察，返回逐项成功/失败，便于前端重试 */
    @PostMapping("/{obsId}/attach")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
    public Result<BatchResult> attach(@PathVariable Integer obsId,
                                      @RequestParam(required = false) String fileIds,
                                      HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        List<Integer> ids = new java.util.ArrayList<Integer>();
        if (fileIds != null) {
            for (String part : fileIds.split("[,;]+")) {
                String t = part.trim();
                if (t.isEmpty()) continue;
                try {
                    ids.add(Integer.valueOf(t));
                } catch (NumberFormatException e) {
                    throw new BusinessException(400, "附件编号不合法：" + t);
                }
            }
        }
        return Result.ok("补传完成", taskService.attachFiles(obsId, ids, user));
    }

    /**
     * GET /api/observation/fix/pending 列出待审批的“手工补位”观察记录。
     * @param req 当前请求，用于从 Session 取登录用户：管理员看全部，单位管理者只能看本单位
     * @return Result.data 为 List&lt;BizObservation&gt; 待审批的补位记录列表
     */
    /** 待审批的手工补位记录：单位管理者看本单位，管理员看全部 */
    @GetMapping("/fix/pending")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<List<BizObservation>> pendingFix(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        List<BizObservation> list = new java.util.ArrayList<BizObservation>();
        if (hasAny(user.getUserId(), "ADMIN", "SUPER_ADMIN")) {
            list.addAll(obsMapper.selectPendingFix(null, null));
        } else {
            for (Integer orgId : accessibleOrgIds(user.getUserId())) {
                list.addAll(obsMapper.selectPendingFix(orgId, null));
            }
        }
        return Result.ok(list);
    }

    /**
     * POST /api/observation/{obsId}/fix-audit 审批手工补位申请（核对原始位置与修正位置），结果通知观察人。
     * @param obsId 观察记录 ID（路径参数）
     * @param status 审批结果，必填，2 通过 / 3 驳回
     * @param reason 驳回原因，驳回时必填
     * @param req 当前请求，用于从 Session 取登录用户（校验审批范围）
     * @return Result.data 为提示文案“补位已通过”或“补位已驳回”
     * @throws BusinessException 400 结果非法、记录不是待审批状态、驳回未填原因；403 跨单位审批；404 记录不存在
     */
    /** 补位审批（2=通过 3=驳回），由任务管理者核对原始位置与修正位置 */
    @PostMapping("/{obsId}/fix-audit")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> fixAudit(@PathVariable Integer obsId,
                              @RequestParam Integer status,
                              @RequestParam(required = false) String reason,
                              HttpServletRequest req) {
        if (status == null || (status != 2 && status != 3)) {
            throw new BusinessException(400, "补位审批结果只能是 2（通过）或 3（驳回）");
        }
        SysUser user = SessionUtil.requireUser(req);
        BizObservation o = obsMapper.selectById(obsId);
        if (o == null) throw new BusinessException(404, "观察记录不存在");
        if (o.getFixStatus() == null || o.getFixStatus() != 1) {
            throw new BusinessException(400, "该记录不是待审批的补位记录");
        }
        if (!hasAny(user.getUserId(), "ADMIN", "SUPER_ADMIN")
                && (o.getOrgId() == null || !accessibleOrgIds(user.getUserId()).contains(o.getOrgId()))) {
            throw new BusinessException(403, "只能审批本单位的补位记录");
        }
        if (status == 3 && (reason == null || reason.trim().isEmpty())) {
            throw new BusinessException(400, "驳回时必须填写原因");
        }
        o.setFixStatus(status);
        obsMapper.update(o);
        if (o.getObserverId() != null) {
            notificationService.send(o.getObserverId(),
                    status == 2 ? "您的手工补位申请已通过" : "您的手工补位申请被驳回，请重新采集（原因：" + reason + "）",
                    "OBSERVATION", obsId);
        }
        return Result.ok(status == 2 ? "补位已通过" : "补位已驳回");
    }

    /**
     * DELETE /api/observation/{obsId} 删除（逻辑删除）自己的一条观察记录。
     * @param obsId 观察记录 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“已删除”
     * @throws BusinessException 404 记录不存在；403 不是本人的记录；400 记录已核实不能删除
     */
    /** 删除（仅本人、且未核实） */
    @DeleteMapping("/{obsId}")
    public Result<?> delete(@PathVariable Integer obsId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BizObservation o = obsMapper.selectById(obsId);
        if (o == null) throw new BusinessException(404, "观察记录不存在");
        if (!user.getUserId().equals(o.getObserverId())) {
            throw new BusinessException(403, "只能删除自己的观察记录");
        }
        if (o.getAuditStatus() != null && o.getAuditStatus() == 1) {
            throw new BusinessException(400, "已核实的记录不能删除");
        }
        obsMapper.logicDelete(obsId);
        return Result.ok("已删除");
    }

    /** 私有辅助：判断某用户是否拥有给定角色码中的任意一个。 */
    private boolean hasAny(Integer userId, String... codes) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null) return false;
        for (String c : codes) {
            if (roles.contains(c)) return true;
        }
        return false;
    }

    /** 私有辅助：查出该用户作为成员所在的所有单位 ID（数据权限范围）。 */
    private List<Integer> accessibleOrgIds(Integer userId) {
        List<Integer> ids = new java.util.ArrayList<Integer>();
        for (com.senzhi.entity.OrgMember member : memberMapper.selectList(null, userId, 1)) {
            ids.add(member.getOrgId());
        }
        return ids;
    }
}
