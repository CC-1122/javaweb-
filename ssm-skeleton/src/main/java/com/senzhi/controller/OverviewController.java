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

/** 超级管理员概览 —— 统计卡片 + 图表 + 地图点位 */
@RestController
@RequestMapping("/api/overview")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OverviewController extends BaseController {

    @Autowired private OverviewService overviewService;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        return Result.ok(overviewService.getSummary());
    }

    @GetMapping("/task-status")
    public Result<Map<String, Integer>> taskStatus() {
        return Result.ok(overviewService.getTaskStatusCounts());
    }

    @GetMapping("/geo")
    public Result<List<Map<String, Object>>> geo(
            @RequestParam(defaultValue = "observation") String type,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId) {
        return Result.ok(overviewService.getGeoPoints(type, orgId, areaId));
    }

    @GetMapping("/sample-top")
    public Result<List<Map<String, Object>>> sampleTop(@RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 100) limit = 10;
        return Result.ok(overviewService.getSampleBySpecies(limit));
    }
}
