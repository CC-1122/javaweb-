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

    private boolean hasAny(Integer userId, String... codes) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null) return false;
        for (String c : codes) {
            if (roles.contains(c)) return true;
        }
        return false;
    }

    private List<Integer> accessibleOrgIds(Integer userId) {
        List<Integer> ids = new java.util.ArrayList<Integer>();
        for (com.senzhi.entity.OrgMember member : memberMapper.selectList(null, userId, 1)) {
            ids.add(member.getOrgId());
        }
        return ids;
    }
}
