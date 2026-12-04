package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.SysUserRole;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SysUserServiceImpl implements SysUserService {

    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysRoleMapper roleMapper;
    private final BCryptPasswordEncoder bpe = new BCryptPasswordEncoder();

    @Override
    public SysUser getById(Integer userId) {
        return userMapper.selectById(userId);
    }

    @Override
    public SysUser getByUsername(String username) {
        return userMapper.selectByUsername(username);
    }

    @Override
    public List<SysUser> list(String username, String realName, Integer status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return userMapper.selectList(username, realName, status);
    }

    @Override
    @Transactional
    public boolean create(SysUser user, String plainPassword) {
        SysUser exist = getByUsername(user.getUsername());
        if (exist != null) throw new BusinessException("用户名已存在: " + user.getUsername());
        user.setPasswordHash(bpe.encode(plainPassword));
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        return userMapper.insert(user) > 0;
    }

    @Override
    @Transactional
    public SysUser registerPublic(SysUser user, String plainPassword) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new BusinessException("请填写账号");
        }
        String name = user.getUsername().trim();
        if ("superadmin".equalsIgnoreCase(name)) {
            throw new BusinessException("超级管理员不能通过注册获得");
        }
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new BusinessException("密码至少 6 位");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new BusinessException("请填写邮箱，用于找回密码");
        }
        user.setUsername(name);
        user.setEmail(user.getEmail().trim());
        if (user.getRealName() == null || user.getRealName().trim().isEmpty()) {
            user.setRealName(name);
        } else {
            user.setRealName(user.getRealName().trim());
        }
        if (getByUsername(name) != null) {
            throw new BusinessException("该用户名已被注册");
        }
        if (userMapper.selectByEmail(user.getEmail()) != null) {
            throw new BusinessException("该邮箱已被注册");
        }
        create(user, plainPassword);
        SysRole role = roleMapper.selectByCode("USER");
        if (role == null) throw new BusinessException("系统未初始化注册用户角色");
        SysUserRole link = new SysUserRole();
        link.setUserId(user.getUserId());
        link.setRoleId(role.getRoleId());
        link.setAssignedBy(user.getUserId());
        link.setAssignedAt(LocalDateTime.now());
        userRoleMapper.insert(link);
        return user;
    }

    @Override
    public void resetPasswordByEmail(String username, String email, String newPassword) {
        if (username == null || username.trim().isEmpty()) throw new BusinessException("用户不存在");
        SysUser user = getByUsername(username.trim());
        if (user == null) throw new BusinessException(401, "用户不存在");
        if (user.getStatus() == null || user.getStatus() != 1) throw new BusinessException(403, "账号已被禁用");
        if (email == null || user.getEmail() == null || !user.getEmail().equalsIgnoreCase(email.trim())) {
            throw new BusinessException(401, "账号与注册邮箱不匹配");
        }
        if (newPassword == null || newPassword.length() < 6) throw new BusinessException("新密码至少 6 位");
        user.setPasswordHash(bpe.encode(newPassword));
        userMapper.update(user);
    }

    @Override
    public boolean update(SysUser user) {
        user.setUpdatedAt(LocalDateTime.now());
        return userMapper.update(user) > 0;
    }

    @Override
    @Transactional
    public boolean changePassword(Integer userId, String oldPwd, String newPwd) {
        SysUser user = getById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (!bpe.matches(oldPwd, user.getPasswordHash())) {
            throw new BusinessException("原密码错误");
        }
        user.setPasswordHash(bpe.encode(newPwd));
        return userMapper.update(user) > 0;
    }

    @Override
    public boolean disable(Integer userId) {
        if (getRoleCodesByUserId(userId).contains("SUPER_ADMIN") && countActiveSuperAdmins() <= 1) {
            throw new BusinessException("不能停用最后一个超级管理员");
        }
        return userMapper.logicDelete(userId) > 0;
    }

    private int countActiveSuperAdmins() {
        SysRole role = roleMapper.selectByCode("SUPER_ADMIN");
        if (role == null) return 0;
        List<com.senzhi.entity.SysUserRole> links = userRoleMapper.selectList(null, role.getRoleId());
        int count = 0;
        if (links == null) return 0;
        for (com.senzhi.entity.SysUserRole link : links) {
            SysUser u = userMapper.selectById(link.getUserId());
            if (u != null && u.getStatus() != null && u.getStatus() == 1) count++;
        }
        return count;
    }

    @Override
    public List<String> getRoleCodesByUserId(Integer userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        return roles == null ? new ArrayList<>()
            : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }
}
