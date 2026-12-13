package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.OrgService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 单位 + 成员 + 项目 Service 实现 */
// 职责：OrgService 的实现。单位（organization）、单位成员（member）、调查项目（project）的增改查与权限判定都在这里。
// 调用方：OrgController、ProjectController；依赖：OrgOrganizationMapper、OrgMemberMapper、FieldProjectMapper、SysUserMapper、SysUserRoleService。
// 关键规则：类上有 @Transactional；"启停单位"只有系统管理员能做，成员/项目的增删改要求本单位管理者；移除成员是 status=0 逻辑删除。
// 作者：森知团队
@Service
@Transactional
public class OrgServiceImpl implements OrgService {

    @Autowired private OrgOrganizationMapper orgMapper;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private FieldProjectMapper projectMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
    // 关键步骤：1. 校验名称非空；2. 置默认状态（status=1、deletedFlag=0）与创建时间；3. 插入并返回带主键的实体。
    public OrgOrganization createOrg(OrgOrganization org, Integer userId) {
        if (org.getName() == null || org.getName().trim().isEmpty()) {
            throw new BusinessException("单位名称不能为空");
        }
        org.setStatus(1);
        org.setDeletedFlag(0);
        org.setCreatedAt(LocalDateTime.now());
        orgMapper.insert(org);
        return org;
    }

    @Override
    // 关键步骤：1. 校验操作者是系统管理员（403）；2. 校验状态只能是 0/1；3. 查单位（404 兜底）；4. 更新状态。
    public void changeOrgStatus(Integer orgId, Integer status, Integer operatorId) {
        if (!isAdmin(operatorId)) throw new BusinessException(403, "仅系统管理员可以启停单位");
        if (status == null || (status != 0 && status != 1)) throw new BusinessException("单位状态不正确");
        OrgOrganization org = orgMapper.selectById(orgId);
        if (org == null) throw new BusinessException(404, "单位不存在");
        org.setStatus(status);
        orgMapper.update(org);
    }

    @Override
    // 关键步骤：1. 纠正每页条数；2. PageHelper 分页；3. 按名称模糊查询未删除单位（不做数据权限过滤）。
    public PageInfo<OrgOrganization> listOrgs(String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        // keyword 作为 name 模糊查询参数
        List<OrgOrganization> list = orgMapper.selectList(keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    // 关键步骤：1. 纠正每页条数并分页；2. 走 selectAccessible：管理员看全部，其他用户只看自己所属单位。
    public PageInfo<OrgOrganization> listOrgsForUser(String keyword, int pageNum, int pageSize, Integer userId) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<OrgOrganization> list = orgMapper.selectAccessible(keyword, userId, isAdmin(userId));
        return new PageInfo<OrgOrganization>(list);
    }

    @Override
    // 简单委托：查该单位下 status=1（在册）的成员。
    public List<OrgMember> listMembers(Integer orgId) {
        return memberMapper.selectList(orgId, null, 1);
    }

    @Override
    // 关键步骤：1. 管理员放行，其他用户必须是该单位成员，否则抛 403；2. 复用 listMembers 查询。
    public List<OrgMember> listMembersForUser(Integer orgId, Integer userId) {
        if (!isAdmin(userId) && !isMember(orgId, userId)) {
            throw new BusinessException(403, "无权查看其他单位成员");
        }
        return listMembers(orgId);
    }

    @Override
    // 关键步骤：1. 校验操作者是本单位管理者；2. 校验单位存在且未删除；3. 校验被添加用户存在且为启用状态；
    // 4. 若该用户已有记录：在册则报"已是成员"，已移除则复活并更新职务；5. 无记录则新建成员行。
    public OrgMember addMember(Integer orgId, Integer userId, String duty, Integer operatorId) {
        assertManager(orgId, operatorId);
        // 校验单位
        OrgOrganization org = orgMapper.selectById(orgId);
        if (org == null || org.getDeletedFlag() == 1) {
            throw new BusinessException("单位不存在或已删除");
        }
        // 校验用户
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != 1) throw new BusinessException("禁用账号不能加入单位");
        // 检查是否已加入
        List<OrgMember> existing = memberMapper.selectList(orgId, userId, null);
        if (!existing.isEmpty()) {
            OrgMember member = existing.get(0);
            if (member.getStatus() != null && member.getStatus() == 1) {
                throw new BusinessException("该用户已是单位成员");
            }
            member.setDuty(duty);
            member.setStatus(1);
            memberMapper.update(member);
            return member;
        }
        OrgMember m = new OrgMember();
        m.setOrgId(orgId);
        m.setUserId(userId);
        m.setDuty(duty);
        m.setStatus(1);
        m.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(m);
        return m;
    }

    @Override
    // 关键步骤：1. 按成员记录 id 查记录；2. 校验操作者是该单位管理者；3. status 置 0 完成移除（逻辑删除，保留历史）。
    public void removeMember(Integer id, Integer operatorId) {
        OrgMember m = memberMapper.selectById(id);
        if (m == null) {
            throw new BusinessException("成员记录不存在");
        }
        assertManager(m.getOrgId(), operatorId);
        m.setStatus(0);
        memberMapper.update(m);
    }

    @Override
    // 关键步骤：1. 校验所属单位存在且未删除；2. 校验本单位管理者权限；3. 校验名称非空、开始日期不晚于结束日期；
    // 4. 负责人缺省为当前用户，置启用状态后插入。
    public FieldProject createProject(FieldProject project, Integer userId) {
        // 校验单位
        OrgOrganization org = orgMapper.selectById(project.getOrgId());
        if (org == null || org.getDeletedFlag() == 1) {
            throw new BusinessException("单位不存在或已删除");
        }
        assertManager(project.getOrgId(), userId);
        if (project.getName() == null || project.getName().trim().isEmpty()) {
            throw new BusinessException("项目名称不能为空");
        }
        if (project.getLeaderId() == null) project.setLeaderId(userId);
        if (project.getStartDate() != null && project.getEndDate() != null
                && project.getStartDate().isAfter(project.getEndDate())) {
            throw new BusinessException("开始日期不能晚于结束日期");
        }
        project.setStatus(1);
        project.setCreatedAt(LocalDateTime.now());
        projectMapper.insert(project);
        return project;
    }

    @Override
    // 关键步骤：1. 纠正每页条数并分页；2. 按单位查启用项目（不做数据权限过滤）。
    public PageInfo<FieldProject> listProjects(Integer orgId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldProject> list = projectMapper.selectList(orgId, null, null, 1);
        return new PageInfo<>(list);
    }

    @Override
    // 关键步骤：1. 纠正每页条数并分页；2. 走 selectAccessible：管理员看全部，其他用户仅本单位。
    public PageInfo<FieldProject> listProjectsForUser(Integer orgId, int pageNum, int pageSize, Integer userId) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldProject> list = projectMapper.selectAccessible(orgId, userId, isAdmin(userId));
        return new PageInfo<FieldProject>(list);
    }

    // 断言"本单位管理者"：管理员直接通过，否则必须同时具备 ORG_MGR 角色且是该单位成员。
    private void assertManager(Integer orgId, Integer userId) {
        if (isAdmin(userId)) return;
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null || !roles.contains("ORG_MGR") || !isMember(orgId, userId)) {
            throw new BusinessException(403, "仅本单位管理者可执行此操作");
        }
    }

    // 判断是否为该单位的在册成员（status=1）。
    private boolean isMember(Integer orgId, Integer userId) {
        return orgId != null && userId != null && !memberMapper.selectList(orgId, userId, 1).isEmpty();
    }

    // 判断是否平台管理员（ADMIN 或 SUPER_ADMIN）。
    private boolean isAdmin(Integer userId) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }
}
