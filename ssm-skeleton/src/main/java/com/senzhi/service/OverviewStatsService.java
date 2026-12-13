package com.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 概览统计服务（带筛选）。
 * 所有查询共用同一套筛选口径：日期、单位、作业区、动植物；
 * 统计与明细使用相同的逻辑删除与去重规则。
 * <p>调用方：OverviewStatsController（带筛选的概览页）；依赖：统计类 Mapper 的聚合 SQL。</p>
 * <p>关键规则：所有方法共用同一套筛选参数（startDate/endDate/orgId/areaId/category），保证卡片数字与图表明细能对得上。</p>
 * <p>作者：森知团队</p>
 */
public interface OverviewStatsService {

    /**
     * 概览页顶部统计卡片：任务总数、完成数、样本数、物种数、参与人数等汇总指标。
     * @param startDate 起始日期（yyyy-MM-dd），null 表示不限
     * @param endDate 结束日期（yyyy-MM-dd），null 表示不限
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param category 物种大类（动物/植物），null 表示不限
     * @return 指标名 -> 指标值 的 Map，前端按 key 渲染卡片
     */
    Map<String, Object> summary(String startDate, String endDate,
                                Integer orgId, Integer areaId, String category);

    /**
     * 按任务状态统计数量，用于状态分布图。
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param startDate 起始日期，null 表示不限
     * @param endDate 结束日期，null 表示不限
     * @return 任务状态编码 -> 数量，如 {"DRAFT":3,"COMPLETED":12}
     */
    Map<String, Integer> taskStatus(Integer orgId, Integer areaId,
                                    String startDate, String endDate);

    /**
     * 地理分布点位（物种分布或观察记录点位），供地图打点。
     * @param type 点位类型：species=物种分布，其它值按观察记录点位处理
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param category 物种大类过滤，null 表示不限
     * @param startDate 起始日期，null 表示不限
     * @param endDate 结束日期，null 表示不限
     * @return 每个元素含经纬度及名称/数量等展示字段
     */
    List<Map<String, Object>> geo(String type, Integer orgId, Integer areaId,
                                  String category, String startDate, String endDate);

    /**
     * 物种样本数排行榜（取前 N 名）。
     * @param category 物种大类过滤，null 表示不限
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param startDate 起始日期，null 表示不限
     * @param endDate 结束日期，null 表示不限
     * @param limit 返回条数上限
     * @return 每项含物种名称与样本数，按样本数倒序
     */
    List<Map<String, Object>> sampleBySpecies(String category, Integer orgId, Integer areaId,
                                              String startDate, String endDate, int limit);

    /**
     * 按采集方式（mediaType：照片/音频/视频等）统计样本数量，用于媒体构成图。
     * @param category 物种大类过滤，null 表示不限
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param startDate 起始日期，null 表示不限
     * @param endDate 结束日期，null 表示不限
     * @return 每项含采集方式与数量
     */
    List<Map<String, Object>> sampleByMedia(String category, Integer orgId, Integer areaId,
                                            String startDate, String endDate);

    /**
     * 物种 × 采集方式 的交叉统计（某物种下各媒体类型各有多少样本）。
     * @param category 物种大类过滤，null 表示不限
     * @param orgId 单位过滤，null 表示全平台
     * @param areaId 作业区过滤，null 表示不限
     * @param startDate 起始日期，null 表示不限
     * @param endDate 结束日期，null 表示不限
     * @return 每项含物种、采集方式与数量
     */
    List<Map<String, Object>> speciesMedia(String category, Integer orgId, Integer areaId,
                                           String startDate, String endDate);
}
