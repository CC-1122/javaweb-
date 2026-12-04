package com.senzhi.controller;

import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 认证 Controller —— 覆盖 Servlet / Session 课程知识点 */
@RestController
@RequestMapping("/api/auth")
public class AuthController extends BaseController {

    @Autowired private SysUserService userService;
    private final BCryptPasswordEncoder bpe = new BCryptPasswordEncoder();

    /** 登录 */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestParam String username,
                                              @RequestParam String password,
                                              HttpServletRequest req) {
        // 1. 查用户
        SysUser user = userService.getByUsername(username);
        if (user == null) throw new BusinessException(401, "用户不存在");
        if (user.getStatus() != 1) throw new BusinessException(403, "账号已被禁用");

        // 2. BCrypt 校验密码
        boolean ok = bpe.matches(password, user.getPasswordHash());
        if (!ok) throw new BusinessException(401, "密码错误");

        // 3. 写 Session + 查角色
        HttpSession session = req.getSession(true);
        List<String> roleCodes = userService.getRoleCodesByUserId(user.getUserId());
        List<SysRole> roleList = new java.util.ArrayList<SysRole>();
        for (String code : roleCodes) {
            SysRole role = new SysRole();
            role.setRoleCode(code);
            roleList.add(role);
        }
        user.setRoles(roleList);
        SessionUtil.putUser(session, user);
        session.setAttribute("LOGIN_ROLE", roleCodes.isEmpty() ? "" : roleCodes.get(0));

        // 4. 返回
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getUserId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("avatarUrl", user.getAvatarUrl());
        data.put("roles", roleCodes);
        return Result.ok(data);
    }

    /** 注册（自动登录） */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestParam String username,
                                    @RequestParam String password,
                                    @RequestParam(required = false) String realName,
                                    @RequestParam(required = false) String email,
                                    HttpServletRequest req) {
        SysUser u = new SysUser();
        u.setUsername(username); u.setRealName(realName); u.setEmail(email);
        userService.registerPublic(u, password);
        List<String> roleCodes = userService.getRoleCodesByUserId(u.getUserId());
        List<SysRole> roleList = new java.util.ArrayList<SysRole>();
        for (String code : roleCodes) {
            SysRole role = new SysRole();
            role.setRoleCode(code);
            roleList.add(role);
        }
        u.setRoles(roleList);
        HttpSession session = req.getSession(true);
        SessionUtil.putUser(session, u);
        session.setAttribute("LOGIN_ROLE", roleCodes.isEmpty() ? "USER" : roleCodes.get(0));
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("userId", u.getUserId());
        data.put("username", u.getUsername());
        data.put("realName", u.getRealName());
        data.put("roles", roleCodes);
        return Result.ok(data);
    }

    /** 用注册邮箱核对后重置密码。核对失败不会改原密码。 */
    @PostMapping("/reset-password")
    public Result<?> resetPassword(@RequestParam String username,
                                   @RequestParam String email,
                                   @RequestParam String newPassword) {
        userService.resetPasswordByEmail(username, email, newPassword);
        return Result.ok();
    }

    /** 退出 */
    @PostMapping("/logout")
    public Result<?> logout(HttpSession session) {
        SessionUtil.logout(session);
        return Result.ok();
    }

    /** 退出（GET 重载，供 <a href> 按钮使用） */
    @GetMapping("/logout")
    public void logoutAndRedirect(HttpSession session, HttpServletRequest request, HttpServletResponse response) throws IOException {
        SessionUtil.logout(session);
        response.sendRedirect(request.getContextPath() + "/page/login");
    }

    /** 当前登录用户 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        List<String> roleCodes = userService.getRoleCodesByUserId(user.getUserId());
        Map<String, Object> m = new HashMap<>();
        m.put("userId", user.getUserId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("email", user.getEmail());
        m.put("phone", user.getPhone());
        m.put("avatarUrl", user.getAvatarUrl());
        m.put("bio", user.getBio());
        m.put("roles", roleCodes);
        return Result.ok(m);
    }

    /** 修改密码 */
    @PostMapping("/change-password")
    public Result<?> changePassword(@RequestParam String oldPassword,
                                    @RequestParam String newPassword,
                                    HttpServletRequest req) {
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
        if (realName != null) user.setRealName(realName);
        if (email != null) user.setEmail(email);
        if (phone != null) user.setPhone(phone);
        if (bio != null) user.setBio(bio);
        userService.update(user);
        // 更新 session
        SessionUtil.putUser(req.getSession(false), user);
        return Result.ok();
    }
}
