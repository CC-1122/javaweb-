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
@Service
@Transactional
public class OrgServiceImpl implements OrgService {

    @Autowired private OrgOrganizationMapper orgMapper;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private FieldProjectMapper projectMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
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
    public void changeOrgStatus(Integer orgId, Integer status, Integer operatorId) {
        if (!isAdmin(operatorId)) throw new BusinessException(403, "仅系统管理员可以启停单位");
        if (status == null || (status != 0 && status != 1)) throw new BusinessException("单位状态不正确");
        OrgOrganization org = orgMapper.selectById(orgId);
        if (org == null) throw new BusinessException(404, "单位不存在");
        org.setStatus(status);
        orgMapper.update(org);
    }

    @Override
    public PageInfo<OrgOrganization> listOrgs(String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        // keyword 作为 name 模糊查询参数
        List<OrgOrganization> list = orgMapper.selectList(keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<OrgOrganization> listOrgsForUser(String keyword, int pageNum, int pageSize, Integer userId) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<OrgOrganization> list = orgMapper.selectAccessible(keyword, userId, isAdmin(userId));
        return new PageInfo<OrgOrganization>(list);
    }

    @Override
    public List<OrgMember> listMembers(Integer orgId) {
        return memberMapper.selectList(orgId, null, 1);
    }

    @Override
    public List<OrgMember> listMembersForUser(Integer orgId, Integer userId) {
        if (!isAdmin(userId) && !isMember(orgId, userId)) {
            throw new BusinessException(403, "无权查看其他单位成员");
        }
        return listMembers(orgId);
    }

    @Override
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
    public PageInfo<FieldProject> listProjects(Integer orgId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldProject> list = projectMapper.selectList(orgId, null, null, 1);
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<FieldProject> listProjectsForUser(Integer orgId, int pageNum, int pageSize, Integer userId) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldProject> list = projectMapper.selectAccessible(orgId, userId, isAdmin(userId));
        return new PageInfo<FieldProject>(list);
    }

    private void assertManager(Integer orgId, Integer userId) {
        if (isAdmin(userId)) return;
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null || !roles.contains("ORG_MGR") || !isMember(orgId, userId)) {
            throw new BusinessException(403, "仅本单位管理者可执行此操作");
        }
    }

    private boolean isMember(Integer orgId, Integer userId) {
        return orgId != null && userId != null && !memberMapper.selectList(orgId, userId, 1).isEmpty();
    }

    private boolean isAdmin(Integer userId) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }
}
