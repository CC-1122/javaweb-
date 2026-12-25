package com.senzhi.service;

import com.senzhi.entity.SysUser;

import java.util.List;

/** 用户服务 */
// 职责：平台账号（sys_user）的查询、新建、修改、改密、停用以及角色编码读取。
// 调用方：AuthController（登录）、SysUserController（用户管理）、TaskService/AreaService 等（取当前用户信息）。
// 关键规则：密码在服务端加盐哈希后落库、绝不明文保存；登录成功判定依赖 status 是否启用；停用是置状态位而非物理删除。
// 作者：森知团队
public interface SysUserService {

    /**
     * 按主键查询用户。
     * @param userId 用户主键
     * @return 用户实体（不含明文密码），不存在时返回 null
     */
    SysUser getById(Integer userId);

    /**
     * 按登录名查询用户，登录鉴权时使用。
     * @param username 登录名（唯一）
     * @return 用户实体，不存在时返回 null
     */
    SysUser getByUsername(String username);

    /**
     * 用户列表分页查询（管理后台）。
     * @param username 登录名模糊条件，null 表示不限
     * @param realName 真实姓名模糊条件，null 表示不限
     * @param status 账号状态（1=启用，0=停用），null 表示不限
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的用户列表
     */
    List<SysUser> list(String username, String realName, Integer status, int pageNum, int pageSize);

    /**
     * 新建用户。
     * @param user 用户实体（登录名、真实姓名等）
     * @param plainPassword 前端传入的明文初始密码，服务端负责加盐哈希
     * @return true 表示创建成功
     * @throws com.senzhi.common.result.BusinessException 登录名已存在或必填项缺失时抛出
     */
    boolean create(SysUser user, String plainPassword);

    /**
     * 修改用户基础信息（不包含密码）。
     * @param user 待更新实体，userId 必填
     * @return true 表示更新成功
     */
    boolean update(SysUser user);

    /**
     * 用户自助修改密码。
     * @param userId 用户主键
     * @param oldPwd 原密码明文，服务端校验哈希是否匹配
     * @param newPwd 新密码明文，服务端重新哈希后保存
     * @return true 表示修改成功；false 表示原密码不正确或用户不存在
     */
    boolean changePassword(Integer userId, String oldPwd, String newPwd);

    /**
     * 停用账号（置状态位，账号随即无法登录，但保留全部历史数据）。
     * @param userId 用户主键
     * @return true 表示停用成功
     */
    boolean disable(Integer userId);

    /**
     * 查询用户拥有的角色编码，用于前端菜单/按钮权限渲染。
     * @param userId 用户主键
     * @return 角色编码集合，如 ["ADMIN","ORG_MGR"]
     */
    List<String> getRoleCodesByUserId(Integer userId);
}
