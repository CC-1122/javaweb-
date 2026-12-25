package com.senzhi.mapper;

import com.senzhi.entity.SysRole;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 角色 Mapper */
/**
 * SysRoleMapper —— 对应数据库 sys_role 表（角色表），按用户查角色时联 sys_user_role 表。
 * <p>SQL 实现位于 resources/mapper/SysRoleMapper.xml。</p>
 * <p>主要用途：权限管理模块，维护角色定义（超级管理员、单位管理员、专家、普通用户等）与用户角色归属。</p>
 * <p>作者：森知团队</p>
 */
public interface SysRoleMapper {
    /**
     * 查询全部角色。
     *
     * @return 角色列表
     */
    List<SysRole> selectList();
    /**
     * 按主键查询角色。
     *
     * @param roleId 角色主键（sys_role.role_id）
     * @return 角色实体；不存在时返回 null
     */
    SysRole selectById(@Param("roleId") Integer roleId);
    /**
     * 按角色编码查询角色。
     *
     * @param roleCode 角色编码（如 SUPER_ADMIN、ORG_MGR、EXPERT、USER）
     * @return 角色实体；编码不存在时返回 null
     */
    SysRole selectByCode(@Param("roleCode") String roleCode);
    /**
     * 查询某个用户已分配的全部角色（联 sys_user_role）。
     *
     * @param userId 用户 ID（sys_user.user_id）
     * @return 角色列表
     */
    List<SysRole> selectByUserId(@Param("userId") Integer userId);
    /**
     * 新增角色。
     *
     * @param entity 角色实体，含编码、名称、描述
     * @return 影响行数，1 表示成功
     */
    int insert(SysRole entity);
    /**
     * 按主键更新角色。
     *
     * @param entity 角色实体，按 roleId 定位
     * @return 影响行数
     */
    int update(SysRole entity);
    /**
     * 按主键删除角色。
     *
     * @param roleId 角色主键
     * @return 影响行数
     */
    int deleteById(@Param("roleId") Integer roleId);
}
