package com.senzhi.service;

import java.util.Map;

/** 超级管理员概览统计服务 */
public interface OverviewService {
    /** 统计卡片全部数据 */
    Map<String, Object> getSummary();

    /** 地理分布（物种/观察记录点位） */
    java.util.List<Map<String, Object>> getGeoPoints(String type, Integer orgId, Integer areaId);

    /** 按状态统计任务 */
    Map<String, Integer> getTaskStatusCounts();

    /** 物种样本数 TOP */
    java.util.List<Map<String, Object>> getSampleBySpecies(int limit);
}
