package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.FieldProject;
import com.senzhi.entity.OrgMember;
import com.senzhi.entity.OrgOrganization;

import java.util.List;

/** 单位 + 成员 + 项目 服务接口 */
// 职责：维护多租户的组织主体——单位（OrgOrganization）、单位成员（OrgMember）与调查项目（FieldProject），是"数据按单位隔离"的基础。
// 调用方：OrgController、ProjectController；依赖：OrgOrganizationMapper、OrgMemberMapper、FieldProjectMapper、SysUserRoleService。
// 关键规则：写操作要求 ADMIN/SUPER_ADMIN 或本单位 ORG_MGR；*ForUser 系列方法按当前账号的数据范围过滤（管理员全量、其他仅本单位）。
// 作者：森知团队
public interface OrgService {

    /** 创建单位（由 Controller 传入完整实体 + 操作者 userId） */
    // 入参 org：单位实体（名称、类型、状态等）；userId：操作者，用于权限校验与审计。
    // 返回：落库后的单位（带 orgId）；异常：无权限、名称重复或必填项缺失时抛 BusinessException。
    OrgOrganization createOrg(OrgOrganization org, Integer userId);

    /**
     * 变更单位状态（启用/停用）。
     * @param orgId 单位主键
     * @param status 目标状态，1=启用，0=停用
     * @param operatorId 操作者用户主键，需具备管理员或本单位管理者权限
     * @throws com.senzhi.common.result.BusinessException 单位不存在或无权限时抛出
     */
    void changeOrgStatus(Integer orgId, Integer status, Integer operatorId);

    /** 分页查询单位列表（支持 keyword 模糊） */
    // 入参 keyword：单位名称模糊匹配，null 表示不过滤；pageNum/pageSize：页码与每页条数。
    // 返回：分页单位列表；说明：不做数据权限过滤，下拉选择等公开场景使用。
    PageInfo<OrgOrganization> listOrgs(String keyword, int pageNum, int pageSize);

    /**
     * 按当前登录账号的数据权限分页查询单位。
     * <p>管理员可见全部单位；其他角色仅可见自己所属单位。</p>
     * @param keyword 单位名称模糊匹配关键字，null 表示不过滤
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @param userId 当前登录用户主键
     * @return 分页单位列表
     */
    PageInfo<OrgOrganization> listOrgsForUser(String keyword, int pageNum, int pageSize, Integer userId);

    /** 查询单位成员列表 */
    // 入参 orgId：单位主键；返回：该单位在册成员（含职务 duty、加入时间），无成员时返回空列表。
    List<OrgMember> listMembers(Integer orgId);

    /**
     * 查询单位成员列表，并校验当前用户是否有权查看该单位。
     * @param orgId 单位主键
     * @param userId 当前登录用户主键
     * @return 单位成员列表
     * @throws com.senzhi.common.result.BusinessException 单位不存在或用户不属该单位且非管理员（403）时抛出
     */
    List<OrgMember> listMembersForUser(Integer orgId, Integer userId);

    /** 添加单位成员（userId=被添加人, operatorId=操作者） */
    // 返回：新建的成员记录；异常：被添加人不存在、已在单位内、操作者无权限时抛 BusinessException。
    OrgMember addMember(Integer orgId, Integer userId, String duty, Integer operatorId);

    /** 移除单位成员（按成员记录 id） */
    // 入参 id：org_member 记录主键（不是用户主键）；operatorId：操作者，需具备管理该单位的权限；异常：记录不存在或无权限。
    void removeMember(Integer id, Integer operatorId);

    /** 创建调查项目 */
    // 入参 project：项目实体（名称、所属单位 orgId、起止时间等）；userId：操作者，用于权限校验。
    // 返回：落库后的项目（带 projectId）；异常：无权限或必填项缺失时抛 BusinessException。
    FieldProject createProject(FieldProject project, Integer userId);

    /** 分页查询项目列表 */
    // 入参 orgId：按单位过滤，null 表示不限；pageNum/pageSize：页码与每页条数；返回：分页项目列表（不校验数据权限）。
    PageInfo<FieldProject> listProjects(Integer orgId, int pageNum, int pageSize);

    /**
     * 按当前登录账号的数据权限分页查询项目。
     * @param orgId 单位过滤，null 表示不限
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @param userId 当前登录用户主键
     * @return 分页项目列表（管理员全量，其他角色仅本单位）
     */
    PageInfo<FieldProject> listProjectsForUser(Integer orgId, int pageNum, int pageSize, Integer userId);
}
