package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserRoleService;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 账号管理控制器（管理端）—— 查询账号、启用/禁用、分配角色、重置密码，并内置“最后一个超级管理员”保护。
 * <p>调用链：管理端用户管理页 → 本类 → SysUserService / SysUserMapper / SysRoleMapper / SysUserRoleMapper / SysUserRoleService
 * → sys_user、sys_role、sys_user_role 表。</p>
 * <p>权限：整类标注 @RequireRole({"ADMIN", "SUPER_ADMIN"})，游客和其他角色 403；此外凡是涉及超级管理员的停用、授权、改密操作，
 * 还会在方法内二次校验操作人本身必须是 SUPER_ADMIN（guardOperatorIsSuper），防止管理员越权动超管。</p>
 * <p>作者：森知团队</p>
 */
/**
 * 账号管理（管理端）：列表、禁用/启用、角色分配、重置密码。
 * 任务书 8(1)：管理员在授权范围内进行账号查询、角色授权、禁用与恢复；
 * 8(1) 数据完整性：禁止删除/停用/降权最后一个有效超级管理员。
 */
@RestController
@RequestMapping("/api/admin/user")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class UserAdminController extends BaseController {

    private static final String ROLE_SUPER = "SUPER_ADMIN";

    @Autowired private SysUserService userService;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysUserRoleService userRoleService;

    private final BCryptPasswordEncoder bpe = new BCryptPasswordEncoder();

    /**
     * GET /api/admin/user/list 分页查询账号列表（返回前会清空密码散列，避免泄露）。
     * @param keyword 关键字，可选，同时按账号和姓名模糊匹配
     * @param status 账号状态，可选，1 启用 / 0 禁用
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 PageInfo，list 是 SysUser 列表（账号、姓名、手机、部门、状态等，passwordHash 为 null）
     */
    /** 用户列表（账号/姓名模糊 + 状态筛选 + 分页），不返回密码散列 */
    @GetMapping("/list")
    public Result<PageInfo<SysUser>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        List<SysUser> list = userService.list(keyword, keyword, status, pageNum, pageSize);
        for (SysUser u : list) {
            u.setPasswordHash(null);
        }
        return Result.ok(new PageInfo<SysUser>(list));
    }

    /**
     * GET /api/admin/user/roles 列出系统里全部角色，供分配角色弹窗使用。
     * @return Result.data 为 List&lt;SysRole&gt;，元素含 roleId、roleCode（如 ADMIN、EXPERT）、角色名等
     */
    /** 全部角色（用于分配） */
    @GetMapping("/roles")
    public Result<List<SysRole>> roles() {
        return Result.ok(roleMapper.selectList());
    }

    /**
     * POST /api/admin/user/{userId}/status 启用或禁用某个账号。
     * @param userId 用户 ID（路径参数）
     * @param status 目标状态，必填，只能是 1（启用）或 0（禁用）
     * @param req 当前请求，用于从 Session 取当前操作人
     * @return Result.data 为提示文案“账号已启用”或“账号已禁用”
     * @throws BusinessException 400 状态值非法或要停用最后一个有效超管；403 非超管试图操作超管；404 用户不存在
     */
    /** 启用/禁用 */
    @PostMapping("/{userId}/status")
    public Result<?> changeStatus(@PathVariable Integer userId,
                                  @RequestParam Integer status,
                                  HttpServletRequest req) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态只能是 1（启用）或 0（禁用）");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "用户不存在");

        if (isSuper(userId)) {
            guardOperatorIsSuper(req, "只有超级管理员可以停用超级管理员");
            if (status == 0) {
                guardLastSuperAdmin(userId, "不能停用最后一个有效的超级管理员");
            }
        }
        user.setStatus(status);
        userMapper.update(user);
        return Result.ok(status == 1 ? "账号已启用" : "账号已禁用");
    }

    /**
     * POST /api/admin/user/{userId}/roles 全量覆盖某用户的角色（传什么就是什么，没传的会被移除）。
     * @param userId 用户 ID（路径参数）
     * @param roleIds 目标角色 ID 列表（表单参数 roleIds），为空表示清空所有角色
     * @param req 当前请求，用于从 Session 取当前操作人
     * @return Result.data 为提示文案“角色已更新”
     * @throws BusinessException 403 非超管想授予/移除超管角色；400 会移除最后一个有效超管的角色；404 用户不存在
     */
    /** 分配角色（全量覆盖） */
    @PostMapping("/{userId}/roles")
    public Result<?> assignRoles(@PathVariable Integer userId,
                                 @RequestParam("roleIds") List<Integer> roleIds,
                                 HttpServletRequest req) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "用户不存在");

        SysRole superRole = roleMapper.selectByCode(ROLE_SUPER);
        boolean willBeSuper = superRole != null && roleIds.contains(superRole.getRoleId());
        if (isSuper(userId) || willBeSuper) {
            guardOperatorIsSuper(req, "只有超级管理员可以授予或移除超级管理员角色");
        }
        if (!willBeSuper) {
            guardLastSuperAdmin(userId, "不能移除最后一个有效超级管理员的角色");
        }

        SysUser operator = SessionUtil.getUser(req);
        userRoleService.assignRoles(userId, roleIds,
                operator == null ? null : operator.getUserId());
        return Result.ok("角色已更新");
    }

    /**
     * POST /api/admin/user/{userId}/reset-password 管理员直接重置某账号密码（BCrypt 加密后写库）。
     * @param userId 用户 ID（路径参数）
     * @param newPassword 新密码明文，必填，要求 8-128 位且同时包含字母和数字
     * @param req 当前请求，用于从 Session 取当前操作人
     * @return Result.data 为提示文案“密码已重置”
     * @throws BusinessException 400 密码强度不符合要求；403 非超管试图重置超管密码；404 用户不存在
     */
    /** 管理员重置密码 */
    @PostMapping("/{userId}/reset-password")
    public Result<?> resetPassword(@PathVariable Integer userId,
                                   @RequestParam String newPassword,
                                   HttpServletRequest req) {
        if (newPassword == null || !newPassword.matches("^(?=.*[A-Za-z])(?=.*[0-9]).{8,128}$")) {
            throw new BusinessException(400, "新密码须为 8-128 位，且同时包含字母和数字");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(404, "用户不存在");
        if (isSuper(userId)) guardOperatorIsSuper(req, "只有超级管理员可以重置超级管理员密码");
        userMapper.updatePassword(userId, bpe.encode(newPassword));
        return Result.ok("密码已重置");
    }

    /**
     * GET /api/admin/user/{userId}/roles 查询某用户当前拥有的角色 ID 列表。
     * @param userId 用户 ID（路径参数）
     * @return Result.data 为 List&lt;Integer&gt; 角色 ID 列表
     */
    /** 某用户当前角色 ID 列表 */
    @GetMapping("/{userId}/roles")
    public Result<List<Integer>> userRoles(@PathVariable Integer userId) {
        return Result.ok(userRoleService.getRoleIdsByUserId(userId));
    }

    /** 私有辅助：判断某用户是否拥有 SUPER_ADMIN 角色。 */
    /** 是否超级管理员 */
    private boolean isSuper(Integer userId) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(ROLE_SUPER);
    }

    /** 私有辅助：守卫——当前操作人必须是超级管理员，否则抛 403。 */
    /** 操作人必须是超级管理员 */
    private void guardOperatorIsSuper(HttpServletRequest req, String message) {
        SysUser operator = SessionUtil.getUser(req);
        if (operator == null || !isSuper(operator.getUserId())) {
            throw new BusinessException(403, message);
        }
    }

    /** 私有辅助：守卫——若目标是超管且系统内有效超管只剩 1 个，则拒绝本次操作，避免把系统锁死。 */
    /** 超管保护：目标是超管且系统内有效超管只剩 1 个时拒绝 */
    private void guardLastSuperAdmin(Integer userId, String message) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null || !roles.contains(ROLE_SUPER)) return;
        int active = userRoleMapper.countActiveByRoleCode(ROLE_SUPER);
        if (active <= 1) throw new BusinessException(400, message);
    }
}
