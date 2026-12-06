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

    /** 退出 */
    @PostMapping("/logout")
    public Result<?> logout(HttpSession session) {
        SessionUtil.logout(session);
        return Result.ok();
    }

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
    private String primaryRole(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) return "";
        for (String role : ROLE_ORDER) {
            if (roleCodes.contains(role)) return role;
        }
        return roleCodes.get(0);
    }

    private void validatePassword(String password) {
        if (password == null || !password.matches("^(?=.*[A-Za-z])(?=.*[0-9]).{8,128}$")) {
            throw new BusinessException(400, "密码须为 8-128 位，且同时包含字母和数字");
        }
    }

    private void checkAttempts(java.util.concurrent.ConcurrentHashMap<String, long[]> attempts,
                               String key, String message) {
        long[] rec = attempts.get(key);
        long now = System.currentTimeMillis();
        if (rec != null && now - rec[0] <= FORGOT_WINDOW && rec[1] >= FORGOT_MAX) {
            throw new BusinessException(429, message);
        }
    }

    private void recordFailure(java.util.concurrent.ConcurrentHashMap<String, long[]> attempts, String key) {
        long now = System.currentTimeMillis();
        long[] rec = attempts.get(key);
        if (rec == null || now - rec[0] > FORGOT_WINDOW) rec = new long[]{now, 0L};
        rec[1]++;
        attempts.put(key, rec);
    }
}
