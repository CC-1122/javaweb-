package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.FieldProject;
import com.senzhi.entity.OrgMember;
import com.senzhi.entity.OrgOrganization;

import java.util.List;

/** 单位 + 成员 + 项目 服务接口 */
public interface OrgService {

    /** 创建单位（由 Controller 传入完整实体 + 操作者 userId） */
    OrgOrganization createOrg(OrgOrganization org, Integer userId);

    void changeOrgStatus(Integer orgId, Integer status, Integer operatorId);

    /** 分页查询单位列表（支持 keyword 模糊） */
    PageInfo<OrgOrganization> listOrgs(String keyword, int pageNum, int pageSize);

    PageInfo<OrgOrganization> listOrgsForUser(String keyword, int pageNum, int pageSize, Integer userId);

    /** 查询单位成员列表 */
    List<OrgMember> listMembers(Integer orgId);

    List<OrgMember> listMembersForUser(Integer orgId, Integer userId);

    /** 添加单位成员（userId=被添加人, operatorId=操作者） */
    OrgMember addMember(Integer orgId, Integer userId, String duty, Integer operatorId);

    /** 移除单位成员（按成员记录 id） */
    void removeMember(Integer id, Integer operatorId);

    /** 创建调查项目 */
    FieldProject createProject(FieldProject project, Integer userId);

    /** 分页查询项目列表 */
    PageInfo<FieldProject> listProjects(Integer orgId, int pageNum, int pageSize);

    PageInfo<FieldProject> listProjectsForUser(Integer orgId, int pageNum, int pageSize, Integer userId);
}
