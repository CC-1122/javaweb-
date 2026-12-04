package com.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 概览统计服务（带筛选）。
 * 所有查询共用同一套筛选口径：日期、单位、作业区、动植物；
 * 统计与明细使用相同的逻辑删除与去重规则。
 */
public interface OverviewStatsService {

    Map<String, Object> summary(String startDate, String endDate,
                                Integer orgId, Integer areaId, String category);

    Map<String, Integer> taskStatus(Integer orgId, Integer areaId,
                                    String startDate, String endDate);

    List<Map<String, Object>> geo(String type, Integer orgId, Integer areaId,
                                  String category, String startDate, String endDate);

    List<Map<String, Object>> sampleBySpecies(String category, Integer orgId, Integer areaId,
                                              String startDate, String endDate, int limit);

    List<Map<String, Object>> sampleByMedia(String category, Integer orgId, Integer areaId,
                                            String startDate, String endDate);

    List<Map<String, Object>> speciesMedia(String category, Integer orgId, Integer areaId,
                                           String startDate, String endDate);
}
