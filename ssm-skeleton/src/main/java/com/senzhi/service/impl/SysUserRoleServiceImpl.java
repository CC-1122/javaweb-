package com.senzhi.service.impl;

import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUserRole;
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
        if (roleIds == null || roleIds.isEmpty()) {
            throw new com.senzhi.common.result.BusinessException("至少保留一个有效角色");
        }
        List<Integer> validRoleIds = roleMapper.selectList().stream()
                .map(SysRole::getRoleId).collect(Collectors.toList());
        // 先清空再重新分配（简化）
        userRoleMapper.deleteByUserId(userId);
        for (Integer roleId : new java.util.LinkedHashSet<Integer>(roleIds)) {
            if (!validRoleIds.contains(roleId)) {
                throw new com.senzhi.common.result.BusinessException("角色不存在: " + roleId);
            }
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            ur.setAssignedBy(operatorId);
            ur.setAssignedAt(LocalDateTime.now());
            userRoleMapper.insert(ur);
        }
    }
}
