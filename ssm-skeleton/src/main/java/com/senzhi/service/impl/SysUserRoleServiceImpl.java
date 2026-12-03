package com.senzhi.service.impl;

import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.SysUserRole;
import com.senzhi.mapper.SysUserMapper;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.SysUserRoleMapper;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SysUserRoleServiceImpl implements SysUserRoleService {

    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysUserMapper userMapper;

    @Override
    public List<String> getRoleCodesByUserId(Integer userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        return roles == null ? new ArrayList<>() : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }

    @Override
    public List<Integer> getRoleIdsByUserId(Integer userId) {
        return userRoleMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    @Transactional
    public void assignRoles(Integer userId, List<Integer> roleIds, Integer operatorId) {
        SysRole superRole = roleMapper.selectByCode("SUPER_ADMIN");
        boolean hadSuper = getRoleCodesByUserId(userId).contains("SUPER_ADMIN");
        boolean keepSuper = false;
        if (superRole != null && roleIds != null) {
            for (Integer roleId : roleIds) {
                if (superRole.getRoleId().equals(roleId)) keepSuper = true;
            }
        }
        if (hadSuper && !keepSuper && countActiveSuperAdmins(superRole) <= 1) {
            throw new BusinessException("不能降权最后一个超级管理员");
        }
        userRoleMapper.deleteByUserId(userId);
        for (Integer roleId : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            ur.setAssignedBy(operatorId);
            ur.setAssignedAt(LocalDateTime.now());
            userRoleMapper.insert(ur);
        }
    }

    private int countActiveSuperAdmins(SysRole superRole) {
        if (superRole == null) return 0;
        List<SysUserRole> links = userRoleMapper.selectList(null, superRole.getRoleId());
        int count = 0;
        if (links == null) return 0;
        for (SysUserRole link : links) {
            SysUser u = userMapper.selectById(link.getUserId());
            if (u != null && u.getStatus() != null && u.getStatus() == 1) count++;
        }
        return count;
    }
}
