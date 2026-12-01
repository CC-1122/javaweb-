package com.senzhi.service;

import java.util.List;

public interface SysUserRoleService {
    List<String> getRoleCodesByUserId(Integer userId);
    List<Integer> getRoleIdsByUserId(Integer userId);
    void assignRoles(Integer userId, List<Integer> roleIds, Integer operatorId);
}
