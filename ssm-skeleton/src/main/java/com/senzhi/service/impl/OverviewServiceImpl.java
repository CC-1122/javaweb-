package com.senzhi.service.impl;

import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.OverviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/** 概览统计 —— 用 JdbcTemplate 直接跑聚合 SQL 最快最稳 */
// 职责：OverviewService 的实现。管理员首页的卡片指标、地图点位、任务状态分布、物种 TopN 全部由这里直连数据库聚合。
// 调用方：OverviewController；依赖：JdbcTemplate（手写聚合 SQL，不经 Mapper）。
// 关键规则：所有统计都带 deleted_flag = 0 口径；getGeoPoints 观察点按作业区分组并 LIMIT 200，避免一次返回过多点位拖慢地图。
// 作者：森知团队
@Service
public class OverviewServiceImpl implements OverviewService {

    @Autowired private JdbcTemplate jdbc;

    @Override
    // 关键步骤：逐项执行 COUNT 聚合 SQL，把结果按前端约定的 key 塞进 Map（物种总数、动植物数、样本数、观察数、作业区数、任务数、用户数、待审问题、待审帖子等）。
    public Map<String, Object> getSummary() {
        Map<String, Object> m = new HashMap<>();
        m.put("speciesTotal",     queryInt("SELECT COUNT(*) FROM biz_species WHERE deleted_flag = 0"));
        m.put("animalCount",      queryInt("SELECT COUNT(*) FROM biz_species WHERE category='ANIMAL' AND deleted_flag = 0"));
        m.put("plantCount",       queryInt("SELECT COUNT(*) FROM biz_species WHERE category='PLANT'  AND deleted_flag = 0"));
        m.put("sampleTotal",      queryInt("SELECT COUNT(*) FROM biz_sample WHERE deleted_flag = 0"));
        m.put("observationTotal",queryInt("SELECT COUNT(*) FROM biz_observation WHERE deleted_flag = 0"));
        m.put("areaCount",        queryInt("SELECT COUNT(*) FROM field_work_area WHERE deleted_flag = 0"));
        m.put("projectCount",     queryInt("SELECT COUNT(*) FROM field_project"));
        m.put("taskTotal",        queryInt("SELECT COUNT(*) FROM field_task WHERE deleted_flag = 0"));
        m.put("userCount",        queryInt("SELECT COUNT(*) FROM sys_user WHERE status = 1"));
        m.put("expertQuestionPending", queryInt("SELECT COUNT(*) FROM expert_question WHERE status='PENDING_ASSIGN'"));
        m.put("communityPending", queryInt("SELECT COUNT(*) FROM community_post WHERE status='PENDING'"));
        m.put("statsTime", new Date().toString());
        return m;
    }

    @Override
    // 关键步骤：1. 按 type 分支拼 SQL：area=作业区中心点，其它=按作业区聚合观察点并取经纬度均值（LIMIT 200）；
    // 2. orgId/areaId 非空时追加 where 条件与占位参数；3. 用 JdbcTemplate 执行并返回 Map 列表。
    public List<Map<String, Object>> getGeoPoints(String type, Integer orgId, Integer areaId) {
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder();
        if ("area".equals(type)) {
            sql.append("SELECT area_id AS id, name, center_lng AS lng, center_lat AS lat, ")
               .append("'作业区' AS label FROM field_work_area WHERE deleted_flag = 0 ")
               .append("AND center_lng IS NOT NULL AND center_lat IS NOT NULL ");
            if (orgId != null)  { sql.append(" AND org_id = ? ");  args.add(orgId); }
            if (areaId != null) { sql.append(" AND area_id = ? "); args.add(areaId); }
        } else {
            sql.append("SELECT area_id AS id, COUNT(*) AS count, AVG(lng) AS lng, AVG(lat) AS lat ")
               .append("FROM biz_observation WHERE deleted_flag = 0 ")
               .append("AND lng IS NOT NULL AND lat IS NOT NULL ");
            if (orgId != null)  { sql.append(" AND org_id = ? ");  args.add(orgId); }
            if (areaId != null) { sql.append(" AND area_id = ? "); args.add(areaId); }
            sql.append(" GROUP BY area_id LIMIT 200 ");
        }
        return jdbc.queryForList(sql.toString(), args.toArray());
    }

    @Override
    // 关键步骤：遍历任务状态机里的 8 个状态，各跑一次 COUNT，拼成"状态 -> 数量"的 Map（无数据的状态返回 0）。
    public Map<String, Integer> getTaskStatusCounts() {
        Map<String, Integer> m = new HashMap<>();
        String[] statuses = {"DRAFT","TO_ACCEPT","TO_START","IN_PROGRESS","TO_ACCEPTANCE","NEED_FIX","COMPLETED","CANCELLED"};
        for (String s : statuses) {
            m.put(s, queryInt("SELECT COUNT(*) FROM field_task WHERE status = '" + s + "' AND deleted_flag = 0"));
        }
        return m;
    }

    @Override
    // 关键步骤：物种表 LEFT JOIN 样本表（样本侧带删除标记），按物种分组统计样本数，倒序取前 limit 名。
    public List<Map<String, Object>> getSampleBySpecies(int limit) {
        String sql = "SELECT sp.species_id AS id, sp.cn_name AS name, " +
                     "COUNT(sa.sample_id) AS sampleCount " +
                     "FROM biz_species sp LEFT JOIN biz_sample sa ON sp.species_id = sa.species_id AND sa.deleted_flag = 0 " +
                     "WHERE sp.deleted_flag = 0 GROUP BY sp.species_id, sp.cn_name " +
                     "ORDER BY sampleCount DESC LIMIT " + limit;
        return jdbc.queryForList(sql);
    }

    // 执行返回单值的 COUNT SQL，结果为空时统一返回 0，避免拆箱空指针。
    private int queryInt(String sql) {
        Integer v = jdbc.queryForObject(sql, Integer.class);
        return v == null ? 0 : v;
    }
}
