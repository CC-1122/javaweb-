package com.senzhi.service;

import com.senzhi.entity.SysUser;

import java.util.List;

/** 用户服务 */
public interface SysUserService {
    SysUser getById(Integer userId);
    SysUser getByUsername(String username);
    List<SysUser> list(String username, String realName, Integer status, int pageNum, int pageSize);
    boolean create(SysUser user, String plainPassword);

    /** 公开注册，只授予注册用户角色，不能获得超级管理员 */
    SysUser registerPublic(SysUser user, String plainPassword);

    /** 凭注册邮箱重置密码，不改动未通过校验的账号 */
    void resetPasswordByEmail(String username, String email, String newPassword);
    boolean update(SysUser user);
    boolean changePassword(Integer userId, String oldPwd, String newPwd);
    boolean disable(Integer userId);
    List<String> getRoleCodesByUserId(Integer userId);
}
