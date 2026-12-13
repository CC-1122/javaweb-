package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.service.OverviewStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 筛选版概览统计控制器 —— 在原有 /api/overview 之外另开一套接口，支持按时间范围、单位、作业区、物种大类筛选统计。
 * <p>调用链：管理端统计看板（带筛选条件的图表）→ 本类 → OverviewStatsService → JdbcTemplate 聚合 SQL → biz_species、biz_sample、
 * biz_observation、field_task、field_work_area、field_project、sys_user 等表。</p>
 * <p>权限：整类标注 @RequireRole({"ADMIN", "SUPER_ADMIN"})，只有管理员和超级管理员可访问，游客与普通用户 403。</p>
 * <p>作者：森知团队</p>
 */
/**
 * 概览统计接口（带筛选）。
 * 独立于既有 /api/overview，避免改动原有模块；仅 ADMIN / SUPER_ADMIN 可访问。
 */
@RestController
@RequestMapping("/api/overview/stats")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OverviewStatsController {

    @Autowired private OverviewStatsService statsService;

    /**
     * GET /api/overview/stats/summary 带筛选条件的汇总卡片数据。
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd，按创建时间筛选
     * @param endDate 结束日期，可选，格式 yyyy-MM-dd
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param category 物种大类，可选（PLANT/ANIMAL），用于筛选物种与样本统计口径
     * @return Result.data 为 Map：speciesTotal、animalCount、plantCount、sampleTotal、sampleUnidentified（待鉴定样本数）、
     *         sampleImage（图片样本数）、sampleAudio（音频样本数）、observationTotal、areaCount、projectCount、taskTotal、
     *         userCount、expertQuestionPending、communityPending、statsTime（统计时间字符串）
     */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String category) {
        return Result.ok(statsService.summary(startDate, endDate, orgId, areaId, category));
    }

    /**
     * GET /api/overview/stats/task-status 带筛选条件的任务状态分布。
     * @param orgId 单位 ID，可选（通过项目所属单位过滤任务）
     * @param areaId 作业区 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @return Result.data 为 Map，key 是任务状态码（DRAFT/TO_ACCEPT/…/COMPLETED/CANCELLED），value 是对应任务数
     */
    @GetMapping("/task-status")
    public Result<Map<String, Integer>> taskStatus(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.taskStatus(orgId, areaId, startDate, endDate));
    }

    /**
     * GET /api/overview/stats/geo 带筛选条件的地图点位数据。
     * @param type 点位类型，默认 area（作业区）；传 observation 时按作业区聚合观测点并给出平均经纬度与数量
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param category 物种大类，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @return Result.data 为点位列表，每项含 id、name/label、lng、lat，观测点还会带 count（点位数）
     */
    @GetMapping("/geo")
    public Result<List<Map<String, Object>>> geo(
            @RequestParam(defaultValue = "area") String type,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.geo(type, orgId, areaId, category, startDate, endDate));
    }

    /**
     * GET /api/overview/stats/sample-by-species 按物种统计样本量（图片数/音频数/总数）。
     * @param category 物种大类，可选（PLANT/ANIMAL）
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @param limit 取前多少名，默认 10
     * @return Result.data 为列表，每项含 speciesId、name（物种名，未鉴定为“待鉴定”）、imageCount、audioCount、total
     */
    @GetMapping("/sample-by-species")
    public Result<List<Map<String, Object>>> sampleBySpecies(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(statsService.sampleBySpecies(category, orgId, areaId, startDate, endDate, limit));
    }

    /**
     * GET /api/overview/stats/sample-by-media 按媒体类型（图片/音频）统计样本数量，用于饼图。
     * @param category 物种大类，可选
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @return Result.data 为列表，每项含 mediaType（IMAGE/AUDIO）、cnt（该类型样本数）
     */
    @GetMapping("/sample-by-media")
    public Result<List<Map<String, Object>>> sampleByMedia(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.sampleByMedia(category, orgId, areaId, startDate, endDate));
    }

    /**
     * GET /api/overview/stats/species-media 按物种列出图片/音频样本明细统计（物种维度排行榜）。
     * @param category 物种大类，可选
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @return Result.data 为列表，每项含 speciesId、cnName（物种中文名）、category（大类）、total（样本总数）、imageCount、audioCount
     */
    @GetMapping("/species-media")
    public Result<List<Map<String, Object>>> speciesMedia(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.speciesMedia(category, orgId, areaId, startDate, endDate));
    }
}
