package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.FieldTask;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.FieldTaskMapper;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 通用批量操作（任务书 1 号 D）：
 * 批量删除任务、批量禁用账号。逐条校验，返回成功数与失败明细。
 */
@RestController
@RequestMapping("/api/admin/batch")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class BatchController extends BaseController {

    private static final String TASK_DRAFT     = "DRAFT";
    private static final String TASK_CANCELLED = "CANCELLED";
    private static final String ROLE_SUPER     = "SUPER_ADMIN";

    @Autowired private FieldTaskMapper taskMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysUserRoleService userRoleService;

    /** 批量删除任务：仅草稿/已取消可删 */
    @PostMapping("/task-delete")
    public Result<BatchResult> deleteTasks(@RequestParam("ids") List<Integer> ids,
                                           HttpServletRequest req) {
        SysUser operator = SessionUtil.requireUser(req);
        if (ids == null || ids.isEmpty()) throw new BusinessException(400, "请选择要删除的任务");

        BatchResult result = new BatchResult();
        for (Integer id : ids) {
            if (id == null) continue;
            FieldTask t = taskMapper.selectById(id);
            if (t == null || (t.getDeletedFlag() != null && t.getDeletedFlag() == 1)) {
                result.fail(id, "任务不存在");
                continue;
            }
            if (!TASK_DRAFT.equals(t.getStatus()) && !TASK_CANCELLED.equals(t.getStatus())) {
                result.fail(id, "仅草稿或已取消的任务可删除，当前状态：" + t.getStatus());
                continue;
            }
            taskMapper.logicDelete(id);
            result.success();
        }
        return Result.ok("批量删除完成", result);
    }

    /** 批量禁用账号：不能禁用自己，不能禁用最后一个有效超管 */
    @PostMapping("/user-disable")
    public Result<BatchResult> disableUsers(@RequestParam("ids") List<Integer> ids,
                                            HttpServletRequest req) {
        SysUser operator = SessionUtil.requireUser(req);
        if (ids == null || ids.isEmpty()) throw new BusinessException(400, "请选择要禁用的账号");

        BatchResult result = new BatchResult();
        for (Integer id : ids) {
            if (id == null) continue;
            if (id.equals(operator.getUserId())) {
                result.fail(id, "不能禁用当前登录账号");
                continue;
            }
            SysUser user = userMapper.selectById(id);
            if (user == null) {
                result.fail(id, "账号不存在");
                continue;
            }
            if (isSuper(id) && userRoleMapper.countActiveByRoleCode(ROLE_SUPER) <= 1) {
                result.fail(id, "不能禁用最后一个有效超级管理员");
                continue;
            }
            if (isSuper(id) && !isSuper(operator.getUserId())) {
                result.fail(id, "只有超级管理员可以停用超级管理员");
                continue;
            }
            user.setStatus(0);
            userMapper.update(user);
            result.success();
        }
        return Result.ok("批量禁用完成", result);
    }

    private boolean isSuper(Integer userId) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(ROLE_SUPER);
    }
}
