package com.senzhi.controller;

import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.SysUserRole;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证控制器 —— 账号的登录、注册、退出、当前用户信息、改密、资料修改、忘记密码。
 * <p>调用链：登录页/注册页/个人中心/忘记密码页 → 本类 → SysUserService / SysUserMapper / SysRoleMapper / SysUserRoleMapper
 * → sys_user、sys_role、sys_user_role 表；登录成功后把用户对象写入 Session（会话）。</p>
 * <p>权限：login、register、forgot-password 三个接口游客可访问（不需要登录）；logout、me、change-password、update-profile
 * 在方法内用 SessionUtil.requireUser(req) 要求已登录。本类没有使用 @RequireRole，任何角色登录后都能调用。</p>
 * <p>作者：森知团队</p>
 */
/** 认证 Controller —— 覆盖 Servlet / Session 课程知识点 */
@RestController
@RequestMapping("/api/auth")
public class AuthController extends BaseController {

    @Autowired private SysUserService userService;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;

    /** 忘记密码尝试次数（单机内存版，生产应放 Redis） */
    private static final java.util.concurrent.ConcurrentHashMap<String, long[]> FORGOT_ATTEMPTS
            = new java.util.concurrent.ConcurrentHashMap<String, long[]>();
    private static final java.util.concurrent.ConcurrentHashMap<String, long[]> LOGIN_ATTEMPTS
            = new java.util.concurrent.ConcurrentHashMap<String, long[]>();
    private static final int  FORGOT_MAX    = 5;
    private static final long FORGOT_WINDOW = 10 * 60 * 1000L;

    private final BCryptPasswordEncoder bpe = new BCryptPasswordEncoder();

    /** 角色优先级：用于 session 中的“当前身份”展示 */
    private static final String[] ROLE_ORDER = {
            "SUPER_ADMIN", "ADMIN", "EXPERT", "ORG_MGR", "WORKER", "USER"
    };

    /**
     * POST /api/auth/login 账号密码登录，成功后写入 Session 并返回基本信息。
     * <p>流程：参数非空 → 按“IP+账号”检查失败次数（10 分钟内超过 5 次则限流）→ 查用户 → 校验状态 → BCrypt 比对密码
     * → 查角色 → 更换 SessionId（防会话固定攻击）→ 把用户存入 Session。</p>
     * @param username 登录账号（对应 sys_user.username）
     * @param password 登录密码明文，服务端与库里的 BCrypt 散列比对
     * @param req 当前请求，用于取客户端 IP（限流用）、创建/更换 Session
     * @return Result.data 为 Map：userId、username、realName、avatarUrl、roles（角色码列表）
     * @throws BusinessException 400 账号或密码为空；401 用户不存在或密码错误；403 账号已被禁用；429 失败次数过多
     */
    /** 登录 */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestParam String username,
                                              @RequestParam String password,
                                              HttpServletRequest req) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            throw new BusinessException(400, "账号和密码不能为空");
        }
        String attemptKey = req.getRemoteAddr() + ":" + username.trim().toLowerCase();
        checkAttempts(LOGIN_ATTEMPTS, attemptKey, "登录失败次数过多，请 10 分钟后再试");

        // 1. 查用户
        SysUser user = userService.getByUsername(username.trim());
        if (user == null) {
            recordFailure(LOGIN_ATTEMPTS, attemptKey);
            throw new BusinessException(401, "用户不存在或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已被禁用");
        }

        // 2. BCrypt 校验密码
        if (!bpe.matches(password, user.getPasswordHash())) {
            recordFailure(LOGIN_ATTEMPTS, attemptKey);
            throw new BusinessException(401, "用户不存在或密码错误");
        }
        LOGIN_ATTEMPTS.remove(attemptKey);

        // 3. 查角色并回填到用户对象（首页按 roles 显示管理入口）
        List<String> roleCodes = userService.getRoleCodesByUserId(user.getUserId());
        List<SysRole> roles = roleMapper.selectByUserId(user.getUserId());
        user.setRoles(roles);

        // 4. 会话固定攻击防护：登录成功后更换 SessionId
        HttpSession session = req.getSession(true);
        try {
            req.changeSessionId();
        } catch (Exception ignore) {
            // 容器不支持时忽略
        }
        SessionUtil.putUser(session, user);
        session.setAttribute("LOGIN_ROLE", primaryRole(roleCodes));

        // 5. 返回
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("userId", user.getUserId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("avatarUrl", user.getAvatarUrl());
        data.put("roles", roleCodes);
        return Result.ok(data);
    }

    /**
     * POST /api/auth/register 注册普通用户，成功后自动授予 USER 角色并直接登录。
     * @param username 登录账号，必填，3-32 位字母/数字/下划线
     * @param password 登录密码，必填，8-128 位且同时含字母和数字
     * @param realName 真实姓名，必填，不超过 40 字符
     * @param email 注册邮箱，必填，用于找回密码，需符合邮箱格式
     * @param req 当前请求，用于创建 Session 实现注册即登录
     * @return Result.data 为新建的 SysUser（passwordHash 已被置空，不会泄露密码散列）
     * @throws BusinessException 400 账号/密码/姓名/邮箱格式不合法，或账号已存在（由 Service 抛出）
     */
    /** 注册（默认 USER 角色，注册后自动登录） */
    @PostMapping("/register")
    public Result<SysUser> register(@RequestParam String username,
                                    @RequestParam String password,
                                    @RequestParam String realName,
                                    @RequestParam(required = false) String email,
                                    HttpServletRequest req) {
        if (username == null || !username.trim().matches("^[A-Za-z0-9_]{3,32}$")) {
            throw new BusinessException(400, "账号须为 3-32 位字母、数字或下划线");
        }
        validatePassword(password);
        if (realName == null || realName.trim().isEmpty() || realName.trim().length() > 40) {
            throw new BusinessException(400, "姓名不能为空且不能超过 40 个字符");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException(400, "请填写有效的注册邮箱，用于找回密码");
        }

        SysUser u = new SysUser();
        u.setUsername(username.trim());
        u.setRealName(realName.trim());
        u.setEmail(email.trim());
        userService.create(u, password);

        // 注册用户默认授予 USER 角色（任务书：注册用户承接个人识别/收藏/发帖/提问）
        SysRole userRole = roleMapper.selectByCode("USER");
        if (userRole != null) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(u.getUserId());
            ur.setRoleId(userRole.getRoleId());
            ur.setAssignedAt(LocalDateTime.now());
            userRoleMapper.insert(ur);
            u.setRoles(java.util.Collections.singletonList(userRole));
        }

        HttpSession session = req.getSession(true);
        try {
            req.changeSessionId();
        } catch (Exception ignore) {
            // 忽略
        }
        SessionUtil.putUser(session, u);
        session.setAttribute("LOGIN_ROLE", "USER");

        // 不把密码散列返回给前端
        u.setPasswordHash(null);
        return Result.ok(u);
    }

    /**
     * POST /api/auth/logout 退出登录，销毁 Session 中的登录信息。
     * @param session 当前 HttpSession，由 Spring 直接注入
     * @return Result.data 为空，仅表示退出成功
     */
    /** 退出 */
    @PostMapping("/logout")
    public Result<?> logout(HttpSession session) {
        SessionUtil.logout(session);
        return Result.ok();
    }

    /**
     * GET /api/auth/me 取当前登录用户的详细信息（个人中心、页面右上角用户信息用）。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 Map：userId、username、realName、email、phone、avatarUrl、bio、createdAt、roles（角色码列表）
     * @throws BusinessException 未登录时由 SessionUtil.requireUser 抛出
     */
    /** 当前登录用户 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        List<String> roleCodes = userService.getRoleCodesByUserId(user.getUserId());
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("userId", user.getUserId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("email", user.getEmail());
        m.put("phone", user.getPhone());
        m.put("avatarUrl", user.getAvatarUrl());
        m.put("bio", user.getBio());
        m.put("createdAt", user.getCreatedAt());
        m.put("roles", roleCodes);
        return Result.ok(m);
    }

    /**
     * POST /api/auth/change-password 登录用户自己修改密码（需验证旧密码）。
     * @param oldPassword 当前密码明文
     * @param newPassword 新密码明文，8-128 位且同时含字母和数字
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示修改成功
     * @throws BusinessException 400 新密码强度不足；旧密码不正确（由 Service 抛出）
     */
    /** 修改密码 */
    @PostMapping("/change-password")
    public Result<?> changePassword(@RequestParam String oldPassword,
                                    @RequestParam String newPassword,
                                    HttpServletRequest req) {
        validatePassword(newPassword);
        SysUser user = SessionUtil.requireUser(req);
        userService.changePassword(user.getUserId(), oldPassword, newPassword);
        return Result.ok();
    }

    /**
     * POST /api/auth/update-profile 更新个人资料（只更新传了的字段），并同步刷新 Session 里的用户对象。
     * @param realName 姓名，可选，最多 40 字符
     * @param email 邮箱，可选，需符合邮箱格式
     * @param phone 手机号，可选，5-20 位数字/加号/减号/空格
     * @param bio 个人简介，可选，最多 500 字符
     * @param req 当前请求，用于从 Session 取登录用户并在更新后回写
     * @return Result.data 为空，仅表示更新成功
     * @throws BusinessException 400 任一字段格式不合法
     */
    /** 更新个人资料 */
    @PostMapping("/update-profile")
    public Result<?> updateProfile(@RequestParam(required = false) String realName,
                                   @RequestParam(required = false) String email,
                                   @RequestParam(required = false) String phone,
                                   @RequestParam(required = false) String bio,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        if (realName != null && (realName.trim().isEmpty() || realName.trim().length() > 40)) {
            throw new BusinessException(400, "姓名不能为空且不能超过 40 个字符");
        }
        if (email != null && !email.trim().isEmpty()
                && !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException(400, "邮箱格式不正确");
        }
        if (phone != null && !phone.trim().isEmpty() && !phone.trim().matches("^[0-9+\\- ]{5,20}$")) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        if (bio != null && bio.length() > 500) {
            throw new BusinessException(400, "个人简介不能超过 500 个字符");
        }
        if (realName != null) user.setRealName(realName);
        if (email != null) user.setEmail(email);
        if (phone != null) user.setPhone(phone);
        if (bio != null) user.setBio(bio);
        userService.update(user);
        SessionUtil.putUser(req.getSession(false), user);
        return Result.ok();
    }

    /**
     * POST /api/auth/forgot-password 忘记密码：用“账号 + 注册邮箱”校验身份后直接重置密码。
     * <p>带 10 分钟内最多 5 次的失败限制（单机内存计数，生产环境应换 Redis），且失败提示统一为“账号与注册邮箱不匹配”，避免被用来探测账号是否存在。</p>
     * @param username 登录账号
     * @param email 该账号注册时填写的邮箱，需与库里一致（忽略大小写）
     * @param newPassword 新密码明文，8-128 位且同时含字母和数字
     * @return Result.data 为提示文案“密码已重置，请用新密码登录”
     * @throws BusinessException 400 密码强度不足或账号与邮箱不匹配；429 尝试次数过多
     */
    /**
     * 忘记密码：账号 + 注册邮箱校验后重置。
     * 带失败次数限制，且不区分“账号不存在/邮箱不匹配”，避免账号枚举。
     */
    @PostMapping("/forgot-password")
    public Result<?> forgotPassword(@RequestParam String username,
                                    @RequestParam String email,
                                    @RequestParam String newPassword) {
        validatePassword(newPassword);
        String key = username == null ? "" : username.trim().toLowerCase();
        long now = System.currentTimeMillis();
        long[] rec;
        synchronized (FORGOT_ATTEMPTS) {
            rec = FORGOT_ATTEMPTS.get(key);
            if (rec == null || now - rec[0] > FORGOT_WINDOW) {
                rec = new long[]{now, 0L};
                FORGOT_ATTEMPTS.put(key, rec);
            }
            if (rec[1] >= FORGOT_MAX) {
                throw new BusinessException(429, "尝试次数过多，请 10 分钟后再试");
            }
            rec[1]++;
        }

        SysUser user = userService.getByUsername(username == null ? "" : username.trim());
        boolean matched = user != null
                && user.getStatus() != null && user.getStatus() == 1
                && user.getEmail() != null && email != null
                && user.getEmail().trim().equalsIgnoreCase(email.trim());
        if (!matched) {
            throw new BusinessException(400, "账号与注册邮箱不匹配");
        }

        userMapper.updatePassword(user.getUserId(), bpe.encode(newPassword));
        FORGOT_ATTEMPTS.remove(key);
        return Result.ok("密码已重置，请用新密码登录");
    }

    /** 取优先级最高的角色码，供页面展示“当前身份” */
    /** 私有辅助：按 ROLE_ORDER 的优先级从角色码列表里挑出“当前身份”，用于 Session 展示。 */
    private String primaryRole(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) return "";
        for (String role : ROLE_ORDER) {
            if (roleCodes.contains(role)) return role;
        }
        return roleCodes.get(0);
    }

    /** 私有辅助：校验密码强度（8-128 位且同时含字母和数字），不合规则抛 400。 */
    private void validatePassword(String password) {
        if (password == null || !password.matches("^(?=.*[A-Za-z])(?=.*[0-9]).{8,128}$")) {
            throw new BusinessException(400, "密码须为 8-128 位，且同时包含字母和数字");
        }
    }

    /** 私有辅助：限流检查——同一 IP+账号在窗口期内失败次数达到上限就抛 429。 */
    private void checkAttempts(java.util.concurrent.ConcurrentHashMap<String, long[]> attempts,
                               String key, String message) {
        long[] rec = attempts.get(key);
        long now = System.currentTimeMillis();
        if (rec != null && now - rec[0] <= FORGOT_WINDOW && rec[1] >= FORGOT_MAX) {
            throw new BusinessException(429, message);
        }
    }

    /** 私有辅助：记录一次失败（超出窗口期则重新计数），用于登录限流。 */
    private void recordFailure(java.util.concurrent.ConcurrentHashMap<String, long[]> attempts, String key) {
        long now = System.currentTimeMillis();
        long[] rec = attempts.get(key);
        if (rec == null || now - rec[0] > FORGOT_WINDOW) rec = new long[]{now, 0L};
        rec[1]++;
        attempts.put(key, rec);
    }
}
