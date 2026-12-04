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
 * 概览统计接口（带筛选）。
 * 独立于既有 /api/overview，避免改动原有模块；仅 ADMIN / SUPER_ADMIN 可访问。
 */
@RestController
@RequestMapping("/api/overview/stats")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OverviewStatsController {

    @Autowired private OverviewStatsService statsService;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String category) {
        return Result.ok(statsService.summary(startDate, endDate, orgId, areaId, category));
    }

    @GetMapping("/task-status")
    public Result<Map<String, Integer>> taskStatus(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.taskStatus(orgId, areaId, startDate, endDate));
    }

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

    @GetMapping("/sample-by-media")
    public Result<List<Map<String, Object>>> sampleByMedia(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer areaId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(statsService.sampleByMedia(category, orgId, areaId, startDate, endDate));
    }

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
