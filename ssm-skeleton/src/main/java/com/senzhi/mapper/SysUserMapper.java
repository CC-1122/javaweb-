package com.senzhi.mapper;

import com.senzhi.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户 Mapper 接口 */
public interface SysUserMapper {
    List<SysUser> selectList(@Param("username") String username,
                             @Param("realName") String realName,
                             @Param("status") Integer status);

    SysUser selectById(@Param("userId") Integer userId);
    SysUser selectByUsername(@Param("username") String username);

    int insert(SysUser user);
    int update(SysUser user);

    /** 单独更新密码散列（update 不含 password_hash 字段） */
    int updatePassword(@Param("userId") Integer userId,
                       @Param("passwordHash") String passwordHash);
    int logicDelete(@Param("userId") Integer userId);
}
