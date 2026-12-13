package com.senzhi.mapper;

import com.senzhi.entity.OrgOrganization;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 单位 Mapper */
/**
 * OrgOrganizationMapper —— 对应数据库 org_organization 表（单位/机构表），权限过滤时联 org_member 表。
 * <p>SQL 实现位于 resources/mapper/OrgOrganizationMapper.xml。</p>
 * <p>主要用途：组织架构模块，负责单位信息维护与“当前用户可见单位”的权限过滤。</p>
 * <p>作者：森知团队</p>
 */
public interface OrgOrganizationMapper {
    /**
     * 按数据权限查询单位：平台管理员看全部未删除单位，普通用户只看自己所属的在职单位且仅启用状态。
     *
     * @param name 单位名称关键字（模糊匹配），null 表示不限
     * @param userId 当前登录用户 ID，用于成员身份判断
     * @param admin 是否平台管理员；true 时不做成员与启用状态过滤
     * @return 当前用户可见的单位列表
     */
    List<OrgOrganization> selectAccessible(@Param("name") String name,
                                           @Param("userId") Integer userId,
                                           @Param("admin") boolean admin);
    /**
     * 按名称、状态查询单位（管理端使用，不做权限过滤）。
     *
     * @param name 单位名称关键字（模糊匹配），null 表示不限
     * @param status 单位状态：1 启用 / 0 停用，null 表示不限
     * @return 单位列表
     */
    List<OrgOrganization> selectList(@Param("name") String name,
                                     @Param("status") Integer status);

    /**
     * 按主键查询单位。
     *
     * @param orgId 单位主键（org_organization.org_id）
     * @return 单位实体；不存在时返回 null
     */
    OrgOrganization selectById(@Param("orgId") Integer orgId);

    /**
     * 新增单位。
     *
     * @param entity 单位实体，含名称、简介、联系人、联系电话、状态
     * @return 影响行数，1 表示成功
     */
    int insert(OrgOrganization entity);
    /**
     * 按主键更新单位信息。
     *
     * @param entity 单位实体，按 orgId 定位
     * @return 影响行数
     */
    int update(OrgOrganization entity);
    /**
     * 逻辑删除单位（deleted_flag 置 1，数据保留）。
     *
     * @param orgId 单位主键
     * @return 影响行数
     */
    int logicDelete(@Param("orgId") Integer orgId);
    /**
     * 统计单位数量（用于后台统计）。
     *
     * @param name 单位名称关键字，null 表示不限
     * @param status 单位状态，null 表示不限
     * @return 单位条数
     */
    int count(@Param("name") String name,
              @Param("status") Integer status);
}
