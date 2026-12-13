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
// 职责：AreaService 的实现。作业区/分区的增改停用、边界几何校验与"本单位管理者"权限判定都在这里落地。
// 调用方：AreaController；依赖：FieldWorkAreaMapper、FieldSubAreaMapper、OrgMemberMapper、SysUserRoleService、GeoBoundaryValidator。
// 关键规则：类上有 @Transactional，任一写方法抛异常整体回滚；每次修改 versionNo 自增；停用只改 status 不动数据行。
// 作者：森知团队
@Service
@Transactional
public class AreaServiceImpl implements AreaService {

    @Autowired private FieldWorkAreaMapper areaMapper;
    @Autowired private FieldSubAreaMapper subAreaMapper;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
    // 关键步骤：1. 校验名称非空；2. 校验操作者是该单位管理者；3. 校验中心点坐标与边界几何；4. 补默认值（POLYGON、versionNo=1、status=1）后插入。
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
    // 关键步骤：1. 纠正非法的页码/每页条数；2. 开启 PageHelper 分页；3. 按"管理员全量 / 否则仅本人单位"查询可见作业区。
    public PageInfo<FieldWorkArea> listForUser(Integer orgId, String keyword, int pageNum, int pageSize, Integer userId) {
        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldWorkArea> list = areaMapper.selectAccessible(orgId,
                keyword == null ? null : keyword.trim(), userId, isAdmin(userId));
        return new PageInfo<FieldWorkArea>(list);
    }

    @Override
    // 关键步骤：1. 查作业区（不存在直接抛异常）；2. 校验当前用户是否属于该单位（管理员跳过）。
    public FieldWorkArea getForUser(Integer areaId, Integer userId) {
        FieldWorkArea area = getById(areaId);
        checkAccess(area, userId, false);
        return area;
    }

    @Override
    // 关键步骤：1. 纠正分页参数；2. PageHelper 分页查询（只取 status=1 的作业区，不做数据权限过滤）。
    public PageInfo<FieldWorkArea> list(Integer orgId, String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldWorkArea> list = areaMapper.selectList(orgId, keyword, 1);
        return new PageInfo<>(list);
    }

    @Override
    // 关键步骤：查库并做存在性兜底，查不到直接抛"作业区不存在"，避免上层拿到 null 继续处理。
    public FieldWorkArea getById(Integer areaId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        return area;
    }

    @Override
    // 关键步骤：1. 查原记录确认存在；2. 校验本单位管理者权限；3. 边界字段为 null 时沿用原值并重新校验几何；4. versionNo 取原值 +1 后更新。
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
    // 关键步骤：1. 查作业区；2. 校验本单位管理者权限；3. 调用 Mapper 的 deactivate 只置 status=0（逻辑删除），不删数据。
    public void deactivate(Integer areaId, Integer userId) {
        FieldWorkArea area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new BusinessException("作业区不存在");
        }
        assertManager(area.getOrgId(), userId);
        areaMapper.deactivate(areaId);
    }

    @Override
    // 关键步骤：1. 校验所属作业区存在；2. 校验本单位管理者权限；3. 校验边界非空且为合法 POLYGON；4. 初始化版本/状态后插入。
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
    // 关键步骤：1. 查分区与所属作业区（不存在抛 404）；2. 校验本单位管理者权限；3. 校验名称与边界；4. areaId 以库中为准、versionNo 自增后更新。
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
    // 关键步骤：1. 查分区与所属作业区；2. 校验本单位管理者权限；3. status 置 0、versionNo 自增后整体更新（逻辑删除）。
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
    // 直接委托 Mapper 查询该作业区下的分区，keyword/status 传 null 表示不过滤。
    public List<FieldSubArea> listSubAreas(Integer areaId) {
        return subAreaMapper.selectList(areaId, null, null);
    }

    // 统一的数据权限入口：管理员放行；manage=true 时要求本单位管理者，否则只要求是本单位成员。
    private void checkAccess(FieldWorkArea area, Integer userId, boolean manage) {
        if (isAdmin(userId)) return;
        if (manage) {
            assertManager(area.getOrgId(), userId);
            return;
        }
        if (!isMember(area.getOrgId(), userId)) throw new BusinessException(403, "无权访问其他单位的作业区");
    }

    // 断言"本单位管理者"：管理员直接通过，否则必须同时具备 ORG_MGR 角色且是该单位成员，否则抛 403。
    private void assertManager(Integer orgId, Integer userId) {
        if (isAdmin(userId)) return;
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null || !roles.contains("ORG_MGR") || !isMember(orgId, userId)) {
            throw new BusinessException(403, "仅本单位管理者可执行此操作");
        }
    }

    // 判断用户是否为该单位的有效成员（status=1），任一侧为空都返回 false。
    private boolean isMember(Integer orgId, Integer userId) {
        return orgId != null && userId != null && !memberMapper.selectList(orgId, userId, 1).isEmpty();
    }

    // 判断是否平台管理员：拥有 ADMIN 或 SUPER_ADMIN 角色即认为是管理员。
    private boolean isAdmin(Integer userId) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }
}
