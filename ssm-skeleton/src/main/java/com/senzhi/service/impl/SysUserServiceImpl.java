package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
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
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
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
        // update 语句不包含 password_hash，需单独更新
        return userMapper.updatePassword(userId, user.getPasswordHash()) > 0;
    }

    @Override
    public boolean disable(Integer userId) {
        return userMapper.logicDelete(userId) > 0;
    }

    @Override
    public List<String> getRoleCodesByUserId(Integer userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        return roles == null ? new ArrayList<>()
            : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }
}
