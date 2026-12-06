package com.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 数据导出服务：按当前登录用户的数据权限范围返回导出数据。
 * 数据归属逻辑复用 TaskServiceImpl 的 admin / 本单位 / 本人分支。
 */
public interface ExportService {

    /** 计划/采集点位，支持 taskId / workAreaId 过滤。 */
    List<Map<String, Object>> listPointsForExport(Integer taskId, Integer workAreaId, Integer userId);

    /** 样本，支持 workAreaId 过滤。 */
    List<Map<String, Object>> listSamplesForExport(Integer workAreaId, Integer userId);

    /** 观察定位，支持 taskId / workAreaId 过滤。 */
    List<Map<String, Object>> listObservationsForExport(Integer taskId, Integer workAreaId, Integer userId);

    /** 任务验收结果（含无验收记录的任务）。 */
    List<Map<String, Object>> listTasksForAcceptanceExport(Integer userId);
}
