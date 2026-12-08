package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.geo.GeoBoundaryValidator;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;
import com.senzhi.mapper.FieldSubAreaMapper;
import com.senzhi.mapper.FieldWorkAreaMapper;
import com.senzhi.mapper.OrgMemberMapper;
import com.senzhi.service.AreaService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 作业区 + 分区 Service 实现 */
@Service
@Transactional
public class AreaServiceImpl implements AreaService {

    @Autowired private FieldWorkAreaMapper areaMapper;
    @Autowired private FieldSubAreaMapper subAreaMapper;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
    public FieldWorkArea create(FieldWorkArea area, Integer userId) {
        if (area.getName() == null || area.getName().trim().isEmpty()) {
            throw new BusinessException("作业区名称不能为空");
        }
        assertManager(area.getOrgId(), userId);
        GeoBoundaryValidator.coordinate(area.getCenterLng(), area.getCenterLat());
        if (area.getBoundaryType() == null || area.getBoundaryType().isEmpty()) {
            area.setBoundaryType("POLYGON");
        }
        GeoBoundaryValidator.validate(area.getBoundaryType(), area.getBoundaryJson());
        area.setVersionNo(1);
        area.setStatus(1);
        area.setDeletedFlag(0);
        area.setCreatedAt(LocalDateTime.now());
        area.setUpdatedAt(LocalDateTime.now());
        areaMapper.insert(area);
        return area;
    }

    @Override
    public PageInfo<FieldWorkArea> listForUser(Integer orgId, String keyword, int pageNum, int pageSize, Integer userId) {
        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldWorkArea> list = areaMapper.selectAccessible(orgId,
                keyword == null ? null : keyword.trim(), userId, isAdmin(userId));
        return new PageInfo<FieldWorkArea>(list);
    }

    @Override
    public FieldWorkArea getForUser(Integer areaId, Integer userId) {
        FieldWorkArea area = getById(areaId);
        checkAccess(area, userId, false);
        return area;
    }

    @Override
    public PageInfo<FieldWorkArea> list(Integer orgId, String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldWorkArea> list = areaMapper.selectList(orgId, keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    public FieldWorkArea getById(Integer areaId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        return area;
    }

    @Override
    public void update(FieldWorkArea area, Integer userId) {
        FieldWorkArea existing = areaMapper.selectById(area.getAreaId());
        if (existing == null) {
            throw new BusinessException("作业区不存在");
        }
        assertManager(existing.getOrgId(), userId);
        GeoBoundaryValidator.coordinate(area.getCenterLng(), area.getCenterLat());
        if (area.getBoundaryType() == null) area.setBoundaryType(existing.getBoundaryType());
        if (area.getBoundaryJson() == null) area.setBoundaryJson(existing.getBoundaryJson());
        GeoBoundaryValidator.validate(area.getBoundaryType(), area.getBoundaryJson());
        area.setVersionNo(existing.getVersionNo() == null ? 1 : existing.getVersionNo() + 1);
        areaMapper.update(area);
    }

    @Override
    public void deactivate(Integer areaId, Integer userId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        assertManager(area.getOrgId(), userId);
        areaMapper.deactivate(areaId);
    }

    @Override
    public FieldSubArea addSubArea(FieldSubArea subArea, Integer userId) {
        FieldWorkArea area = areaMapper.selectById(subArea.getAreaId());
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        assertManager(area.getOrgId(), userId);
        if (subArea.getBoundaryJson() == null || subArea.getBoundaryJson().isEmpty()) {
            throw new BusinessException("分区边界数据不能为空");
        }
        subArea.setVersionNo(1);
        subArea.setStatus(1);
        subArea.setCreatedAt(LocalDateTime.now());
        GeoBoundaryValidator.validate("POLYGON", subArea.getBoundaryJson());
        subAreaMapper.insert(subArea);
        return subArea;
    }

    @Override
    public void updateSubArea(FieldSubArea subArea, Integer userId) {
        FieldSubArea existing = subAreaMapper.selectById(subArea.getSubAreaId());
        if (existing == null) {
            throw new BusinessException(404, "分区不存在");
        }
        FieldWorkArea area = areaMapper.selectById(existing.getAreaId());
        if (area == null) {
            throw new BusinessException(404, "所属作业区不存在");
        }
        assertManager(area.getOrgId(), userId);
        if (subArea.getName() == null || subArea.getName().trim().isEmpty()) {
            throw new BusinessException("分区名称不能为空");
        }
        if (subArea.getBoundaryJson() == null || subArea.getBoundaryJson().trim().isEmpty()) {
            throw new BusinessException("分区边界不能为空");
        }
        GeoBoundaryValidator.validate("POLYGON", subArea.getBoundaryJson());
        subArea.setAreaId(existing.getAreaId());
        subArea.setVersionNo(existing.getVersionNo() == null ? 1 : existing.getVersionNo() + 1);
        subArea.setStatus(existing.getStatus() == null ? 1 : existing.getStatus());
        subAreaMapper.update(subArea);
    }

    @Override
    public void deactivateSubArea(Integer subAreaId, Integer userId) {
        FieldSubArea existing = subAreaMapper.selectById(subAreaId);
        if (existing == null) {
            throw new BusinessException(404, "分区不存在");
        }
        FieldWorkArea area = areaMapper.selectById(existing.getAreaId());
        if (area == null) {
            throw new BusinessException(404, "所属作业区不存在");
        }
        assertManager(area.getOrgId(), userId);
        existing.setStatus(0);
        existing.setVersionNo(existing.getVersionNo() == null ? 1 : existing.getVersionNo() + 1);
        subAreaMapper.update(existing);
    }

    @Override
    public List<FieldSubArea> listSubAreas(Integer areaId) {
        return subAreaMapper.selectList(areaId, null, null);
    }

    private void checkAccess(FieldWorkArea area, Integer userId, boolean manage) {
        if (isAdmin(userId)) return;
        if (manage) {
            assertManager(area.getOrgId(), userId);
            return;
        }
        if (!isMember(area.getOrgId(), userId)) throw new BusinessException(403, "无权访问其他单位的作业区");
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
