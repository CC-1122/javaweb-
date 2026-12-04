package com.senzhi.service.impl;

import com.senzhi.service.OverviewStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 概览统计实现：参数化动态 SQL，统计与明细共用同一套筛选口径 */
@Service
public class OverviewStatsServiceImpl implements OverviewStatsService {

    @Autowired private JdbcTemplate jdbc;

    // ==================== 统计卡片 ====================

    @Override
    public Map<String, Object> summary(String startDate, String endDate,
                                       Integer orgId, Integer areaId, String category) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();

        // 物种（日期不影响物种档案）
        List<Object> spArgs = new ArrayList<Object>();
        String spWhere = " WHERE deleted_flag = 0 ";
        if (notEmpty(category)) {
            spWhere += " AND category = ? ";
            spArgs.add(category);
        }
        m.put("speciesTotal", one("SELECT COUNT(*) FROM biz_species" + spWhere, spArgs));
        m.put("animalCount", one("SELECT COUNT(*) FROM biz_species" + spWhere + " AND category='ANIMAL'", spArgs));
        m.put("plantCount", one("SELECT COUNT(*) FROM biz_species" + spWhere + " AND category='PLANT'", spArgs));

        // 样本
        List<Object> sa = new ArrayList<Object>();
        String sw = sampleWhere(sa, startDate, endDate, orgId, areaId, category);
        m.put("sampleTotal", one("SELECT COUNT(*) FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id=s.species_id" + sw, sa));

        List<Object> ua = new ArrayList<Object>();
        String uw = sampleWhere(ua, startDate, endDate, orgId, areaId, category) + " AND s.species_id IS NULL ";
        m.put("sampleUnidentified", one("SELECT COUNT(*) FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id=s.species_id" + uw, ua));

        List<Object> ia = new ArrayList<Object>();
        String iw = sampleWhere(ia, startDate, endDate, orgId, areaId, category) + " AND s.media_type='IMAGE' ";
        m.put("sampleImage", one("SELECT COUNT(*) FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id=s.species_id" + iw, ia));

        List<Object> aa = new ArrayList<Object>();
        String aw = sampleWhere(aa, startDate, endDate, orgId, areaId, category) + " AND s.media_type='AUDIO' ";
        m.put("sampleAudio", one("SELECT COUNT(*) FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id=s.species_id" + aw, aa));

        // 观察记录（按观察日期）
        List<Object> oa = new ArrayList<Object>();
        StringBuilder ow = new StringBuilder(" WHERE o.deleted_flag = 0 ");
        if (notEmpty(startDate)) { ow.append(" AND o.obs_date >= ? "); oa.add(startDate); }
        if (notEmpty(endDate))   { ow.append(" AND o.obs_date <= ? "); oa.add(endDate); }
        if (orgId != null)       { ow.append(" AND o.org_id = ? "); oa.add(orgId); }
        if (areaId != null)      { ow.append(" AND o.area_id = ? "); oa.add(areaId); }
        if (notEmpty(category))  { ow.append(" AND sp.category = ? "); oa.add(category); }
        m.put("observationTotal", one(
                "SELECT COUNT(*) FROM biz_observation o LEFT JOIN biz_species sp ON sp.species_id=o.species_id" + ow, oa));

        // 作业区 / 项目 / 任务
        List<Object> ar = new ArrayList<Object>();
        String aw2 = " WHERE deleted_flag = 0 ";
        if (orgId != null) { aw2 += " AND org_id = ? "; ar.add(orgId); }
        m.put("areaCount", one("SELECT COUNT(*) FROM field_work_area" + aw2, ar));

        List<Object> pr = new ArrayList<Object>();
        String pw = " WHERE 1=1 ";
        if (orgId != null) { pw += " AND org_id = ? "; pr.add(orgId); }
        m.put("projectCount", one("SELECT COUNT(*) FROM field_project" + pw, pr));

        List<Object> tr = new ArrayList<Object>();
        StringBuilder tw = new StringBuilder(" WHERE t.deleted_flag = 0 ");
        if (orgId != null)      { tw.append(" AND p.org_id = ? "); tr.add(orgId); }
        if (areaId != null)     { tw.append(" AND t.area_id = ? "); tr.add(areaId); }
        if (notEmpty(startDate)){ tw.append(" AND t.created_at >= ? "); tr.add(startDate + " 00:00:00"); }
        if (notEmpty(endDate))  { tw.append(" AND t.created_at <= ? "); tr.add(endDate + " 23:59:59"); }
        m.put("taskTotal", one(
                "SELECT COUNT(*) FROM field_task t LEFT JOIN field_project p ON p.project_id=t.project_id" + tw, tr));

        // 用户与待办（不随业务筛选变化）
        m.put("userCount", one("SELECT COUNT(*) FROM sys_user WHERE status = 1", new ArrayList<Object>()));
        m.put("expertQuestionPending", one(
                "SELECT COUNT(*) FROM expert_question WHERE status IN ('PENDING','PENDING_ASSIGN')", new ArrayList<Object>()));
        m.put("communityPending", one(
                "SELECT COUNT(*) FROM community_post WHERE status='PENDING'", new ArrayList<Object>()));
        m.put("statsTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        return m;
    }

    // ==================== 任务状态分布 ====================

    @Override
    public Map<String, Integer> taskStatus(Integer orgId, Integer areaId,
                                           String startDate, String endDate) {
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        String[] statuses = {"DRAFT", "TO_ACCEPT", "TO_START", "IN_PROGRESS",
                "TO_ACCEPTANCE", "NEED_FIX", "COMPLETED", "CANCELLED"};
        for (String s : statuses) {
            List<Object> args = new ArrayList<Object>();
            StringBuilder w = new StringBuilder(" WHERE t.deleted_flag = 0 AND t.status = ? ");
            args.add(s);
            if (orgId != null)       { w.append(" AND p.org_id = ? "); args.add(orgId); }
            if (areaId != null)      { w.append(" AND t.area_id = ? "); args.add(areaId); }
            if (notEmpty(startDate)) { w.append(" AND t.created_at >= ? "); args.add(startDate + " 00:00:00"); }
            if (notEmpty(endDate))   { w.append(" AND t.created_at <= ? "); args.add(endDate + " 23:59:59"); }
            m.put(s, one("SELECT COUNT(*) FROM field_task t LEFT JOIN field_project p ON p.project_id=t.project_id" + w, args));
        }
        return m;
    }

    // ==================== 地图 ====================

    @Override
    public List<Map<String, Object>> geo(String type, Integer orgId, Integer areaId,
                                         String category, String startDate, String endDate) {
        List<Object> args = new ArrayList<Object>();
        String sql;
        if ("area".equals(type)) {
            StringBuilder w = new StringBuilder(
                    "SELECT area_id AS id, name, center_lng AS lng, center_lat AS lat, '作业区' AS label "
                  + "FROM field_work_area WHERE deleted_flag = 0 AND center_lng IS NOT NULL ");
            if (orgId != null)  { w.append(" AND org_id = ? "); args.add(orgId); }
            if (areaId != null) { w.append(" AND area_id = ? "); args.add(areaId); }
            sql = w.toString();
        } else {
            StringBuilder w = new StringBuilder(
                    "SELECT o.area_id AS id, COUNT(*) AS count, AVG(o.lng) AS lng, AVG(o.lat) AS lat, "
                  + "       COALESCE(wa.name, '未分区') AS label "
                  + "FROM biz_observation o "
                  + "LEFT JOIN field_work_area wa ON wa.area_id = o.area_id "
                  + "LEFT JOIN biz_species sp ON sp.species_id = o.species_id "
                  + "WHERE o.deleted_flag = 0 AND o.lng IS NOT NULL AND o.lat IS NOT NULL ");
            if (orgId != null)       { w.append(" AND o.org_id = ? "); args.add(orgId); }
            if (areaId != null)      { w.append(" AND o.area_id = ? "); args.add(areaId); }
            if (notEmpty(category))  { w.append(" AND sp.category = ? "); args.add(category); }
            if (notEmpty(startDate)) { w.append(" AND o.obs_date >= ? "); args.add(startDate); }
            if (notEmpty(endDate))   { w.append(" AND o.obs_date <= ? "); args.add(endDate); }
            w.append(" GROUP BY o.area_id, wa.name LIMIT 500 ");
            sql = w.toString();
        }
        return jdbc.queryForList(sql, args.toArray());
    }

    // ==================== 图表 ====================

    @Override
    public List<Map<String, Object>> sampleBySpecies(String category, Integer orgId, Integer areaId,
                                                     String startDate, String endDate, int limit) {
        List<Object> args = new ArrayList<Object>();
        String where = sampleWhere(args, startDate, endDate, orgId, areaId, category);
        String sql = "SELECT COALESCE(sp.species_id, 0) AS speciesId, "
                + "       COALESCE(sp.cn_name, '待鉴定') AS name, "
                + "       SUM(CASE WHEN s.media_type='IMAGE' THEN 1 ELSE 0 END) AS imageCount, "
                + "       SUM(CASE WHEN s.media_type='AUDIO' THEN 1 ELSE 0 END) AS audioCount, "
                + "       COUNT(*) AS total "
                + "FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id = s.species_id "
                + where
                + " GROUP BY sp.species_id, sp.cn_name ORDER BY total DESC LIMIT ?";
        args.add(Integer.valueOf(limit <= 0 ? 10 : limit));
        return jdbc.queryForList(sql, args.toArray());
    }

    @Override
    public List<Map<String, Object>> sampleByMedia(String category, Integer orgId, Integer areaId,
                                                   String startDate, String endDate) {
        List<Object> args = new ArrayList<Object>();
        String where = sampleWhere(args, startDate, endDate, orgId, areaId, category);
        String sql = "SELECT s.media_type AS mediaType, COUNT(*) AS cnt "
                + "FROM biz_sample s LEFT JOIN biz_species sp ON sp.species_id = s.species_id "
                + where + " GROUP BY s.media_type";
        return jdbc.queryForList(sql, args.toArray());
    }

    @Override
    public List<Map<String, Object>> speciesMedia(String category, Integer orgId, Integer areaId,
                                                  String startDate, String endDate) {
        List<Object> args = new ArrayList<Object>();
        // 样本侧筛选写在 JOIN 的 ON 中，保证 LEFT JOIN 后仍能显示“0 样本”的物种
        StringBuilder join = new StringBuilder(
                " LEFT JOIN biz_sample s ON s.species_id = sp.species_id AND s.deleted_flag = 0 ");
        if (orgId != null)       { join.append(" AND s.org_id = ? "); args.add(orgId); }
        if (areaId != null)      { join.append(" AND s.work_area_id = ? "); args.add(areaId); }
        if (notEmpty(startDate)) { join.append(" AND s.collected_at >= ? "); args.add(startDate + " 00:00:00"); }
        if (notEmpty(endDate))   { join.append(" AND s.collected_at <= ? "); args.add(endDate + " 23:59:59"); }

        StringBuilder w = new StringBuilder(" WHERE sp.deleted_flag = 0 ");
        if (notEmpty(category)) { w.append(" AND sp.category = ? "); args.add(category); }

        String sql = "SELECT sp.species_id AS speciesId, sp.cn_name AS cnName, sp.category AS category, "
                + "       COUNT(s.sample_id) AS total, "
                + "       COALESCE(SUM(CASE WHEN s.media_type='IMAGE' THEN 1 ELSE 0 END), 0) AS imageCount, "
                + "       COALESCE(SUM(CASE WHEN s.media_type='AUDIO' THEN 1 ELSE 0 END), 0) AS audioCount "
                + "FROM biz_species sp "
                + join
                + w
                + " GROUP BY sp.species_id, sp.cn_name, sp.category ORDER BY imageCount DESC";
        return jdbc.queryForList(sql, args.toArray());
    }

    // ==================== 工具 ====================

    private String sampleWhere(List<Object> args, String startDate, String endDate,
                               Integer orgId, Integer areaId, String category) {
        StringBuilder w = new StringBuilder(" WHERE s.deleted_flag = 0 ");
        if (notEmpty(startDate)) { w.append(" AND s.collected_at >= ? "); args.add(startDate + " 00:00:00"); }
        if (notEmpty(endDate))   { w.append(" AND s.collected_at <= ? "); args.add(endDate + " 23:59:59"); }
        if (orgId != null)       { w.append(" AND s.org_id = ? "); args.add(orgId); }
        if (areaId != null)      { w.append(" AND s.work_area_id = ? "); args.add(areaId); }
        if (notEmpty(category))  { w.append(" AND sp.category = ? "); args.add(category); }
        return w.toString();
    }

    private int one(String sql, List<Object> args) {
        Integer v = jdbc.queryForObject(sql, Integer.class, args.toArray());
        return v == null ? 0 : v.intValue();
    }

    private boolean notEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
