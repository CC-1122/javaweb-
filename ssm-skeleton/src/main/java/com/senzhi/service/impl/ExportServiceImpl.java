package com.senzhi.service.impl;

import com.senzhi.mapper.ExportMapper;
import com.senzhi.service.ExportService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 数据导出服务实现：权限范围下推到 Mapper SQL，避免内存过滤与越权导出。 */
// 职责：ExportService 的实现。本身不写业务逻辑，只负责先把"当前用户是管理员/单位管理者"翻译成 SQL 参数，再交给 ExportMapper。
// 调用方：ExportController；依赖：ExportMapper（各导出查询 SQL）、SysUserRoleService（取角色编码）。
// 关键规则：数据权限在一条 SQL 的 where 条件里完成（不做内存过滤），所以导出结果与列表页口径一致、也不会越权。
// 作者：森知团队
@Service
public class ExportServiceImpl implements ExportService {

    @Autowired private ExportMapper exportMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Override
    // 关键步骤：1. 判断是否管理员、是否单位管理者；2. 把这两个布尔值连同 userId 传给 Mapper，由 SQL 决定能看到哪些点位。
    public List<Map<String, Object>> listPointsForExport(Integer taskId, Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectSitesForExport(taskId, workAreaId, userId, orgManager, admin);
    }

    @Override
    // 关键步骤：与点位导出一致，先算出角色标记，再由 Mapper 的 SQL 按"全平台/本单位/仅本人"裁剪样本数据。
    public List<Map<String, Object>> listSamplesForExport(Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectSamplesForExport(workAreaId, userId, orgManager, admin);
    }

    @Override
    // 关键步骤：与点位导出一致，先算出角色标记，再由 Mapper 的 SQL 裁剪观察记录并带出定位字段。
    public List<Map<String, Object>> listObservationsForExport(Integer taskId, Integer workAreaId, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectObservationsForExport(taskId, workAreaId, userId, orgManager, admin);
    }

    @Override
    // 关键步骤：先算出角色标记，再由 Mapper 用 LEFT JOIN 取验收记录，保证没有验收数据的任务也能导出。
    public List<Map<String, Object>> listTasksForAcceptanceExport(Integer userId) {
        boolean admin = isAdmin(userId);
        boolean orgManager = isOrgManager(userId);
        return exportMapper.selectTasksForAcceptanceExport(userId, orgManager, admin);
    }

    // ===== 数据归属判定（与 TaskServiceImpl 保持一致） =====

    // 管理员判定：拥有 ADMIN 或 SUPER_ADMIN 任一角色即视为管理员（可导出全平台数据）。
    private boolean isAdmin(Integer userId) {
        return hasRole(userId, "ADMIN") || hasRole(userId, "SUPER_ADMIN");
    }

    // 单位管理者判定：拥有 ORG_MGR 角色则可导出本单位数据（SQL 里再叠加单位条件）。
    private boolean isOrgManager(Integer userId) {
        return hasRole(userId, "ORG_MGR");
    }

    // 通用角色判断：取用户角色编码列表后做 contains 判断，列表为空时返回 false。
    private boolean hasRole(Integer userId, String role) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(role);
    }
}
