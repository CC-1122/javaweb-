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

/**
 * SysUserRoleServiceImpl 业务实现 —— 用户角色查询与"全量覆盖式"角色分配。
 * <p>调用方：SysUserController（角色分配页）；依赖：SysUserRoleMapper、SysRoleMapper。</p>
 * <p>关键规则：assignRoles 在一个事务里先 delete 再 insert，保证角色不重复；至少保留一个角色，且角色主键必须存在。</p>
 * <p>作者：森知团队</p>
 */
@Service
public class SysUserRoleServiceImpl implements SysUserRoleService {

    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysRoleMapper roleMapper;

    @Override
    // 委托 roleMapper 联查用户角色，再把 roleCode 抽成字符串列表；查不到时返回空列表而不是 null，避免调用方空指针。
    public List<String> getRoleCodesByUserId(Integer userId) {
        List<SysRole> roles = roleMapper.selectByUserId(userId);
        return roles == null ? new ArrayList<>() : roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
    }

    @Override
    // 简单委托：直接返回 user_role 表中的角色主键集合，用于角色分配页回显。
    public List<Integer> getRoleIdsByUserId(Integer userId) {
        return userRoleMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    @Transactional
    // 关键步骤：1. 校验角色列表非空；2. 查出全部合法角色主键；3. 先删除该用户原有角色；4. 去重后逐个插入，遇到非法角色抛异常触发回滚。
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
