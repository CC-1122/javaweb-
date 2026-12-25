package com.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 数据导出服务：按当前登录用户的数据权限范围返回导出数据。
 * 数据归属逻辑复用 TaskServiceImpl 的 admin / 本单位 / 本人分支。
 * <p>调用方：ExportController；依赖：各业务查询（点位、样本、观察、验收）及其 Mapper。</p>
 * <p>关键规则：三档数据权限（ADMIN/SUPER_ADMIN 全平台、本单位 ORG_MGR/成员、仅本人）；本服务只读不写库，CSV 由 Controller 负责落盘。</p>
 * <p>作者：森知团队</p>
 */
public interface ExportService {

    /** 计划/采集点位，支持 taskId / workAreaId 过滤。 */
    // 入参 taskId：只导出该任务的点位，null 表示不限任务；workAreaId：只导出该作业区的点位，null 表示不限。
    // 入参 userId：当前登录用户，决定可见数据范围（管理员全平台 / 本单位 / 仅本人）。
    // 返回：可直接序列化为 CSV 行的 Map 列表，key 为中文列名。
    List<Map<String, Object>> listPointsForExport(Integer taskId, Integer workAreaId, Integer userId);

    /** 样本，支持 workAreaId 过滤。 */
    // 入参 workAreaId：按作业区过滤，null 表示不限；userId：当前用户，用于数据范围裁剪。
    // 返回：样本导出数据（含物种、采集时间、经纬度、采集人等列）。
    List<Map<String, Object>> listSamplesForExport(Integer workAreaId, Integer userId);

    /** 观察定位，支持 taskId / workAreaId 过滤。 */
    // 入参 taskId/workAreaId：任务与作业区过滤条件，null 表示不限；userId：当前用户，用于数据范围裁剪。
    // 返回：带定位信息（经纬度、精度、定位来源）的观察记录导出数据。
    List<Map<String, Object>> listObservationsForExport(Integer taskId, Integer workAreaId, Integer userId);

    /** 任务验收结果（含无验收记录的任务）。 */
    // 入参 userId：当前用户，用于数据范围裁剪；返回：每个任务一行的验收结果数据，未验收任务对应列为空。
    List<Map<String, Object>> listTasksForAcceptanceExport(Integer userId);
}
