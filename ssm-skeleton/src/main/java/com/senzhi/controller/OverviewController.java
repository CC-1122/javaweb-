package com.senzhi.controller;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.service.OverviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 概览统计控制器 —— 给管理端首页提供统计卡片、任务状态柱状图、地图点位和物种样本排行数据。
 * <p>调用链：管理端首页（统计卡片/图表/ECharts 地图）→ 本类 → OverviewService → JdbcTemplate 直接聚合查询 → biz_species、biz_sample、biz_observation、field_task、field_work_area、sys_user 等表。</p>
 * <p>权限：整类标注 @RequireRole({"ADMIN", "SUPER_ADMIN"})，游客与普通用户（采集员、专家等）一律 403。</p>
 * <p>作者：森知团队</p>
 */
/** 超级管理员概览 —— 统计卡片 + 图表 + 地图点位 */
@RestController
@RequestMapping("/api/overview")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OverviewController extends BaseController {

    @Autowired private OverviewService overviewService;

    /**
     * GET /api/overview/summary 首页顶部汇总卡片。
     * @return Result.data 为 Map：speciesTotal（物种总数）、animalCount（动物数）、plantCount（植物数）、sampleTotal（样本数）、
     *         observationTotal（观测记录数）、areaCount（作业区数）、projectCount（项目数）、taskTotal（任务数）、
     *         userCount（有效用户数）、expertQuestionPending（待分配专家问题数）、communityPending（待审核社区帖数）、statsTime（统计时间）
     */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        return Result.ok(overviewService.getSummary());
    }

    /**
     * GET /api/overview/task-status 任务状态分布（画柱状图/饼图用）。
     * @return Result.data 为 Map，key 是任务状态码（DRAFT/TO_ACCEPT/TO_START/IN_PROGRESS/TO_ACCEPTANCE/NEED_FIX/COMPLETED/CANCELLED），value 是该状态的未删除任务数
     */
    @GetMapping("/task-status")
    public Result<Map<String, Integer>> taskStatus() {
        return Result.ok(overviewService.getTaskStatusCounts());
    }

    /**
     * GET /api/overview/geo 地图点位数据（作业区 / 观测记录 / 样本的位置）。
     * @param type 点位类型，默认 observation（观测记录），可选 area（作业区）、sample 等，具体取值由 OverviewService 分支决定
     * @param orgId 组织 ID，可选，用于只取某个组织的数据
     * @param areaId 作业区 ID，可选，用于只取某个作业区的数据
     * @return Result.data 为点位列表，每项含 id、name、lng（经度）、lat（纬度）、label（点位分类文案）等字段
     */
    @GetMapping("/geo")
    public Result<List<Map<String, Object>>> geo(
            @RequestParam(defaultValue = "observation") String type,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId) {
        return Result.ok(overviewService.getGeoPoints(type, orgId, areaId));
    }

    /**
     * GET /api/overview/sample-top 样本数量最多的物种 Top N。
     * @param limit 取前几名，默认 10；非法值（≤0 或 &gt;100）会被纠正为 10
     * @return Result.data 为列表，每项含 id（物种 ID）、name（物种中文名）、sampleCount（该物种的样本数），按样本数降序
     */
    @GetMapping("/sample-top")
    public Result<List<Map<String, Object>>> sampleTop(@RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 100) limit = 10;
        return Result.ok(overviewService.getSampleBySpecies(limit));
    }
}
