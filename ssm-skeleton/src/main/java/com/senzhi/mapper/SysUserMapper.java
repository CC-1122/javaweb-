package com.senzhi.mapper;

import com.senzhi.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户 Mapper 接口 */
/**
 * SysUserMapper —— 对应数据库 sys_user 表（用户账号表）。
 * <p>SQL 实现位于 resources/mapper/SysUserMapper.xml。</p>
 * <p>主要用途：用户与登录模块，负责账号查询、注册、资料修改、密码重置与逻辑删除。</p>
 * <p>作者：森知团队</p>
 */
public interface SysUserMapper {
    /**
     * 按账号、真实姓名、状态查询用户。
     *
     * @param username 登录账号关键字，null 表示不限
     * @param realName 真实姓名关键字，null 表示不限
     * @param status 账号状态：1 正常 / 0 停用，null 表示不限
     * @return 用户列表
     */
    List<SysUser> selectList(@Param("username") String username,
                             @Param("realName") String realName,
                             @Param("status") Integer status);

    /**
     * 按主键查询用户。
     *
     * @param userId 用户主键（sys_user.user_id）
     * @return 用户实体；不存在时返回 null
     */
    SysUser selectById(@Param("userId") Integer userId);
    /**
     * 按登录账号查询用户（登录校验用）。
     *
     * @param username 登录账号（唯一）
     * @return 用户实体；账号不存在时返回 null
     */
    SysUser selectByUsername(@Param("username") String username);

    /**
     * 新增用户（注册）。
     *
     * @param user 用户实体，含账号、密码散列、真实姓名、联系方式等
     * @return 影响行数，1 表示成功
     */
    int insert(SysUser user);
    /**
     * 按主键更新用户资料（不含密码字段）。
     *
     * @param user 用户实体，按 userId 定位
     * @return 影响行数
     */
    int update(SysUser user);

    /** 单独更新密码散列（update 不含 password_hash 字段） */
    /**
     * 单独更新密码散列（通用 update 不包含 password_hash 字段）。
     *
     * @param userId 用户 ID
     * @param passwordHash 新的密码散列值（已加密，不要传明文）
     * @return 影响行数
     */
    int updatePassword(@Param("userId") Integer userId,
                       @Param("passwordHash") String passwordHash);
    /**
     * 逻辑删除用户（停用并标记删除，数据保留）。
     *
     * @param userId 用户 ID
     * @return 影响行数
     */
    int logicDelete(@Param("userId") Integer userId);
}
