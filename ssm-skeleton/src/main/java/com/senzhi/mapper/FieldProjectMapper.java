package com.senzhi.mapper;

import com.senzhi.entity.FieldProject;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 调查项目 Mapper */
/**
 * FieldProjectMapper —— 对应数据库 field_project 表（调查项目表），权限过滤时联 org_member 表。
 * <p>SQL 实现位于 resources/mapper/FieldProjectMapper.xml。</p>
 * <p>主要用途：项目管理模块，负责调查项目的维护与“当前用户可访问项目”的权限过滤。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldProjectMapper {
    /**
     * 查询当前用户可访问的项目：仅取进行中的项目（status = 1），非管理员还必须是项目所属单位的在职成员。
     *
     * @param orgId 单位 ID 过滤条件，null 表示不限
     * @param userId 当前登录用户 ID，用于成员身份判断
     * @param admin 是否平台管理员；true 时不做成员过滤
     * @return 可访问的项目列表
     */
    List<FieldProject> selectAccessible(@Param("orgId") Integer orgId,
                                        @Param("userId") Integer userId,
                                        @Param("admin") boolean admin);
    /**
     * 按单位、负责人、名称、状态查询项目（管理端使用，不做权限过滤）。
     *
     * @param orgId 所属单位 ID，null 表示不限
     * @param leaderId 项目负责人 ID，null 表示不限
     * @param name 项目名称关键字（模糊匹配），null 表示不限
     * @param status 项目状态：1 进行中 / 0 已停用，null 表示不限
     * @return 项目列表
     */
    List<FieldProject> selectList(@Param("orgId") Integer orgId,
                                  @Param("leaderId") Integer leaderId,
                                  @Param("name") String name,
                                  @Param("status") Integer status);

    /**
     * 按主键查询项目。
     *
     * @param projectId 项目主键（field_project.project_id）
     * @return 项目实体；不存在时返回 null
     */
    FieldProject selectById(@Param("projectId") Integer projectId);

    /**
     * 新增调查项目。
     *
     * @param entity 项目实体，含单位、名称、负责人、起止日期、状态
     * @return 影响行数，1 表示成功
     */
    int insert(FieldProject entity);
    /**
     * 按主键动态更新项目信息。
     *
     * @param entity 项目实体，按 projectId 定位
     * @return 影响行数
     */
    int update(FieldProject entity);
    /**
     * 按主键删除项目。
     *
     * @param projectId 项目主键
     * @return 影响行数
     */
    int deleteById(@Param("projectId") Integer projectId);
    /**
     * 统计项目数量。
     *
     * @param orgId 所属单位 ID，null 表示不限
     * @param status 项目状态，null 表示不限
     * @return 项目条数
     */
    int count(@Param("orgId") Integer orgId,
              @Param("status") Integer status);
}
