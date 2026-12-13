package com.senzhi.service;

import java.util.Map;

/** 超级管理员概览统计服务 */
// 职责：为管理员首页大屏提供聚合指标（统计卡片、地图点位、任务状态分布、物种 TopN）。
// 调用方：OverviewController；依赖：OverviewStatsService 及各类统计 Mapper。
// 关键规则：本接口面向全平台（不按单位隔离），仅管理员角色可调用；统计口径与带筛选的 OverviewStatsService 保持一致。
// 作者：森知团队
public interface OverviewService {
    /** 统计卡片全部数据 */
    // 返回：Map 形式的卡片指标（如单位数、任务数、样本数、物种数等键值对），前端按 key 直接渲染。
    Map<String, Object> getSummary();

    /** 地理分布（物种/观察记录点位） */
    // 入参 type：点位类型（如 species 物种分布 / observation 观察记录）；orgId、areaId：单位与作业区过滤，null 表示全平台。
    // 返回：点位列表，每项至少含经纬度，供地图打点。
    java.util.List<Map<String, Object>> getGeoPoints(String type, Integer orgId, Integer areaId);

    /** 按状态统计任务 */
    // 返回：状态编码 -> 任务数量 的映射（如 DRAFT/IN_PROGRESS/COMPLETED），用于环形图。
    Map<String, Integer> getTaskStatusCounts();

    /** 物种样本数 TOP */
    // 入参 limit：取前多少名；返回：每项含物种名称与样本数的列表，按样本数倒序。
    java.util.List<Map<String, Object>> getSampleBySpecies(int limit);
}
