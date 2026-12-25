package com.senzhi.mapper;

import com.senzhi.entity.OrgMember;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 单位成员 Mapper */
/**
 * OrgMemberMapper —— 对应数据库 org_member 表（单位成员关系表），查询时联 sys_user 取成员信息。
 * <p>SQL 实现位于 resources/mapper/OrgMemberMapper.xml。</p>
 * <p>主要用途：组织架构模块，维护“用户属于哪个单位”的关系，是各类数据权限过滤的依据。</p>
 * <p>作者：森知团队</p>
 */
public interface OrgMemberMapper {
    /**
     * 按单位、用户、状态查询成员关系。
     *
     * @param orgId 单位 ID，null 表示不限
     * @param userId 用户 ID，null 表示不限
     * @param status 成员状态：1 在职 / 0 离职，null 表示不限
     * @return 成员关系列表
     */
    List<OrgMember> selectList(@Param("orgId") Integer orgId,
                               @Param("userId") Integer userId,
                               @Param("status") Integer status);

    /**
     * 按主键查询成员关系。
     *
     * @param id 关系主键（org_member.id）
     * @return 成员关系实体；不存在时返回 null
     */
    OrgMember selectById(@Param("id") Integer id);

    /**
     * 新增成员关系（把用户加入单位）。
     *
     * @param entity 成员关系实体，含单位 ID、用户 ID、身份/状态
     * @return 影响行数，1 表示成功
     */
    int insert(OrgMember entity);
    /**
     * 按主键更新成员关系（状态、身份等）。
     *
     * @param entity 成员关系实体，按 id 定位
     * @return 影响行数
     */
    int update(OrgMember entity);
    /**
     * 按主键删除成员关系（把用户移出单位）。
     *
     * @param id 关系主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Integer id);
    /**
     * 统计成员关系条数，可用于判断用户是否已在该单位、或统计单位人数。
     *
     * @param orgId 单位 ID，null 表示不限
     * @param userId 用户 ID，null 表示不限
     * @return 关系条数
     */
    int count(@Param("orgId") Integer orgId,
              @Param("userId") Integer userId);
}
