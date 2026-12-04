package com.senzhi.mapper;

import com.senzhi.entity.SysUserRole;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户角色关联 Mapper */
public interface SysUserRoleMapper {
    List<SysUserRole> selectList(@Param("userId") Integer userId,
                                 @Param("roleId") Integer roleId);

    SysUserRole selectById(@Param("id") Integer id);

    int insert(SysUserRole entity);
    int update(SysUserRole entity);
    int deleteById(@Param("id") Integer id);
    int count(@Param("userId") Integer userId,
              @Param("roleId") Integer roleId);

    /** 统计某角色的有效（启用）用户数，用于“最后一个超级管理员”保护 */
    int countActiveByRoleCode(@Param("roleCode") String roleCode);

    /** 查询用户所有角色 ID */
    List<Integer> selectRoleIdsByUserId(@Param("userId") Integer userId);

    /** 清空用户所有角色 */
    int deleteByUserId(@Param("userId") Integer userId);
}
