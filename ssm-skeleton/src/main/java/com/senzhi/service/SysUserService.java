package com.senzhi.service;

import com.senzhi.entity.SysUser;

import java.util.List;

/** 用户服务 */
public interface SysUserService {
    SysUser getById(Integer userId);
    SysUser getByUsername(String username);
    List<SysUser> list(String username, String realName, Integer status, int pageNum, int pageSize);
    boolean create(SysUser user, String plainPassword);
    boolean update(SysUser user);
    boolean changePassword(Integer userId, String oldPwd, String newPwd);
    boolean disable(Integer userId);
    List<String> getRoleCodesByUserId(Integer userId);
}
