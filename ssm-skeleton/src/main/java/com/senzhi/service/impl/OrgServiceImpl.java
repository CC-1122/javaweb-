package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.OrgService;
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
    public PageInfo<OrgOrganization> listOrgs(String keyword, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        // keyword 作为 name 模糊查询参数
        List<OrgOrganization> list = orgMapper.selectList(keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    public List<OrgMember> listMembers(Integer orgId) {
        return memberMapper.selectList(orgId, null, 1);
    }

    @Override
    public OrgMember addMember(Integer orgId, Integer userId, String duty, Integer operatorId) {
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
        // 检查是否已加入
        int cnt = memberMapper.count(orgId, userId);
        if (cnt > 0) {
            throw new BusinessException("该用户已是单位成员");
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
    public void removeMember(Integer id) {
        OrgMember m = memberMapper.selectById(id);
        if (m == null) {
            throw new BusinessException("成员记录不存在");
        }
        memberMapper.deleteById(id);
    }

    @Override
    public FieldProject createProject(FieldProject project, Integer userId) {
        // 校验单位
        OrgOrganization org = orgMapper.selectById(project.getOrgId());
        if (org == null || org.getDeletedFlag() == 1) {
            throw new BusinessException("单位不存在或已删除");
        }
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
        PageHelper.startPage(pageNum, pageSize);
        List<FieldProject> list = projectMapper.selectList(orgId, null, null, 1);
        return new PageInfo<>(list);
    }
}
