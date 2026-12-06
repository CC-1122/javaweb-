package com.senzhi.service.impl;

import com.senzhi.mapper.ExportMapper;
import com.senzhi.service.ExportService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 数据导出服务实现：权限范围下推到 Mapper SQL，避免内存过滤与越权导出。 */
@Service
public class ExportServiceImpl implements ExportService {

    @Autowired private ExportMapper exportMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
    public List<Map<String, Object>> listPointsForExport(Integer taskId, Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectSitesForExport(taskId, workAreaId, userId, orgManager, admin);
    }

    @Override
    public List<Map<String, Object>> listSamplesForExport(Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectSamplesForExport(workAreaId, userId, orgManager, admin);
    }

    @Override
    public List<Map<String, Object>> listObservationsForExport(Integer taskId, Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectObservationsForExport(taskId, workAreaId, userId, orgManager, admin);
    }

    @Override
    public List<Map<String, Object>> listTasksForAcceptanceExport(Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectTasksForAcceptanceExport(userId, orgManager, admin);
    }

    // ===== 数据归属判定（与 TaskServiceImpl 保持一致） =====

    private boolean isAdmin(Integer userId) {
        return hasRole(userId, "ADMIN") || hasRole(userId, "SUPER_ADMIN");
    }

    private boolean isOrgManager(Integer userId) {
        return hasRole(userId, "ORG_MGR");
    }

    private boolean hasRole(Integer userId, String role) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(role);
    }
}
