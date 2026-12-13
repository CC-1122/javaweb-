package com.senzhi.mapper;

import com.senzhi.entity.SysUserRole;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户角色关联 Mapper */
/**
 * SysUserRoleMapper —— 对应数据库 sys_user_role 表（用户-角色关联表），统计角色人数时联 sys_role、sys_user 表。
 * <p>SQL 实现位于 resources/mapper/SysUserRoleMapper.xml。</p>
 * <p>主要用途：权限管理模块，负责给用户分配/回收角色，并提供角色人数统计与“最后一个超管”保护判断。</p>
 * <p>作者：森知团队</p>
 */
public interface SysUserRoleMapper {
    /**
     * 按用户、角色查询分配关系。
     *
     * @param userId 用户 ID，null 表示不限
     * @param roleId 角色 ID，null 表示不限
     * @return 用户角色关系列表
     */
    List<SysUserRole> selectList(@Param("userId") Integer userId,
                                 @Param("roleId") Integer roleId);

    /**
     * 按主键查询一条分配关系。
     *
     * @param id 关系主键（sys_user_role.id）
     * @return 关系实体；不存在时返回 null
     */
    SysUserRole selectById(@Param("id") Integer id);

    /**
     * 新增一条用户角色关系（给用户分配角色）。
     *
     * @param entity 关系实体，含 userId 与 roleId
     * @return 影响行数，1 表示成功
     */
    int insert(SysUserRole entity);
    /**
     * 按主键更新分配关系（调整角色或状态）。
     *
     * @param entity 关系实体，按 id 定位
     * @return 影响行数
     */
    int update(SysUserRole entity);
    /**
     * 按主键删除分配关系（回收某个角色）。
     *
     * @param id 关系主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Integer id);
    /**
     * 统计分配关系条数，可用于判断某用户是否已拥有某角色（防重复分配）。
     *
     * @param userId 用户 ID，null 表示不限
     * @param roleId 角色 ID，null 表示不限
     * @return 关系条数
     */
    int count(@Param("userId") Integer userId,
              @Param("roleId") Integer roleId);

    /** 统计某角色的有效（启用）用户数，用于“最后一个超级管理员”保护 */
    /**
     * 统计拥有指定角色的有效（启用）用户数，用于“最后一个超级管理员”不可移除的保护判断。
     *
     * @param roleCode 角色编码，如 SUPER_ADMIN
     * @return 有效用户数
     */
    int countActiveByRoleCode(@Param("roleCode") String roleCode);

    /** 查询用户所有角色 ID */
    /**
     * 查询某个用户拥有的全部角色 ID。
     *
     * @param userId 用户 ID
     * @return 角色 ID 列表
     */
    List<Integer> selectRoleIdsByUserId(@Param("userId") Integer userId);

    /** 清空用户所有角色 */
    /**
     * 清空某个用户的全部角色（重新分配角色前先清理）。
     *
     * @param userId 用户 ID
     * @return 影响行数
     */
    int deleteByUserId(@Param("userId") Integer userId);
}
