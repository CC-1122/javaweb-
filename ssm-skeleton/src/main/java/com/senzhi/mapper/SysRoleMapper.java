package com.senzhi.mapper;

import com.senzhi.entity.SysRole;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 角色 Mapper */
public interface SysRoleMapper {
    List<SysRole> selectList();
    SysRole selectById(@Param("roleId") Integer roleId);
    SysRole selectByCode(@Param("roleCode") String roleCode);
    List<SysRole> selectByUserId(@Param("userId") Integer userId);
    int insert(SysRole entity);
    int update(SysRole entity);
    int deleteById(@Param("roleId") Integer roleId);
}
