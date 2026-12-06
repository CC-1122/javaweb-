package com.senzhi.controller;

import com.senzhi.common.util.CsvExportUtil;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import com.senzhi.service.ExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 数据导出 Controller —— 4 类 CSV 导出（UTF-8 BOM，按登录用户数据权限过滤）。
 * 不使用 @RequireRole：登录即可访问，数据范围由 ExportService 下推到 SQL 控制
 * （SUPER_ADMIN/ADMIN 全量；ORG_MGR 仅本单位；普通用户仅本人）。
 */
@RestController
@RequestMapping("/api/export")
public class ExportController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired private ExportService exportService;

    // ==================== 1. 计划/采集点位 ====================

    @GetMapping("/points")
    public void exportPoints(@RequestParam(required = false) Integer taskId,
                             @RequestParam(required = false) Integer workAreaId,
                             HttpServletRequest req,
                             HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        List<Map<String, Object>> data = exportService.listPointsForExport(taskId, workAreaId, user.getUserId());
        List<String> header = Arrays.asList(
                "任务名", "作业区", "点位序号", "经度", "纬度",
                "坐标系(WGS84)", "坐标来源", "采集状态", "备注");
        List<List<String>> rows = new ArrayList<List<String>>();
        for (Map<String, Object> m : data) {
            List<String> r = new ArrayList<String>();
            r.add(fmt(m.get("taskName")));
            r.add(fmt(m.get("workAreaName")));
            r.add(fmt(m.get("surveyOrder")));
            r.add(fmt(m.get("lng")));
            r.add(fmt(m.get("lat")));
            r.add("WGS84");
            r.add("计划点位");
            r.add(collectedText(m.get("collected")));
            r.add(fmt(m.get("note")));
            rows.add(r);
        }
        writeCsv(resp, "计划点位", header, rows);
    }

    // ==================== 2. 样本 ====================

    @GetMapping("/samples")
    public void exportSamples(@RequestParam(required = false) Integer workAreaId,
                              HttpServletRequest req,
                              HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        List<Map<String, Object>> data = exportService.listSamplesForExport(workAreaId, user.getUserId());
        List<String> header = Arrays.asList(
                "样本ID", "物种名", "样本类型(图像/音频)", "文件名", "大小",
                "上传者", "上传时间", "审核状态", "关联物种ID");
        List<List<String>> rows = new ArrayList<List<String>>();
        for (Map<String, Object> m : data) {
            List<String> r = new ArrayList<String>();
            r.add(fmt(m.get("sampleId")));
            String speciesName = fmt(m.get("speciesName"));
            r.add(speciesName.isEmpty() ? "未鉴定" : speciesName);
            r.add(mediaText(m.get("mediaType")));
            r.add(fmt(m.get("fileName")));
            r.add(fileSizeText(m.get("fileSize")));
            r.add(fmt(m.get("creatorName")));
            r.add(fmt(m.get("createdAt")));
            r.add(auditText(m.get("auditStatus")));
            r.add(fmt(m.get("speciesId")));
            rows.add(r);
        }
        writeCsv(resp, "物种样本", header, rows);
    }

    // ==================== 3. 观察定位 ====================

    @GetMapping("/gps")
    public void exportGps(@RequestParam(required = false) Integer taskId,
                          @RequestParam(required = false) Integer workAreaId,
                          HttpServletRequest req,
                          HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        List<Map<String, Object>> data = exportService.listObservationsForExport(taskId, workAreaId, user.getUserId());
        List<String> header = Arrays.asList(
                "观察ID", "物种名", "用户", "经度", "纬度",
                "坐标系(WGS84)", "坐标来源", "观察时间", "任务", "作业区");
        List<List<String>> rows = new ArrayList<List<String>>();
        for (Map<String, Object> m : data) {
            List<String> r = new ArrayList<String>();
            r.add(fmt(m.get("obsId")));
            r.add(fmt(m.get("speciesName")));
            r.add(fmt(m.get("observerName")));
            r.add(fmt(m.get("lng")));
            r.add(fmt(m.get("lat")));
            r.add("WGS84");
            r.add(locSourceText(m.get("locSource")));
            r.add(fmt(m.get("createdAt")));
            r.add(fmt(m.get("taskName")));
            r.add(fmt(m.get("workAreaName")));
            rows.add(r);
        }
        writeCsv(resp, "观察定位", header, rows);
    }

    // ==================== 4. 任务验收结果 ====================

    @GetMapping("/acceptance")
    public void exportAcceptance(HttpServletRequest req,
                                 HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        List<Map<String, Object>> data = exportService.listTasksForAcceptanceExport(user.getUserId());
        List<String> header = Arrays.asList(
                "任务ID", "任务名", "负责人", "单位", "状态",
                "验收结论", "验收人", "验收时间", "验收意见");
        List<List<String>> rows = new ArrayList<List<String>>();
        for (Map<String, Object> m : data) {
            List<String> r = new ArrayList<String>();
            r.add(fmt(m.get("taskId")));
            r.add(fmt(m.get("taskName")));
            String leader = fmt(m.get("leaderName"));
            r.add(leader.isEmpty() ? fmt(m.get("executorName")) : leader);
            r.add(fmt(m.get("orgName")));
            r.add(statusText(fmt(m.get("status"))));
            String op = fmt(m.get("accOperation"));
            r.add(accConclusion(op));
            r.add(fmt(m.get("accOperatorName")));
            r.add(fmt(m.get("accTime")));
            r.add(op.endsWith("rejectResult") ? fmt(m.get("cancelReason")) : "");
            rows.add(r);
        }
        writeCsv(resp, "任务验收结果", header, rows);
    }

    // ==================== 通用：写出 CSV ====================

    private void writeCsv(HttpServletResponse resp, String name,
                          List<String> header, List<List<String>> rows) throws IOException {
        String filename = URLEncoder.encode(name + "_" + LocalDate.now().format(DATE_FMT) + ".csv",
                StandardCharsets.UTF_8.name()).replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (OutputStream os = resp.getOutputStream()) {
            CsvExportUtil.write(os, header, rows);
        }
    }

    // ==================== 字段格式化 ====================

    private static String fmt(Object o) {
        if (o == null) {
            return "";
        }
        if (o instanceof LocalDateTime) {
            return ((LocalDateTime) o).format(DT_FMT);
        }
        if (o instanceof LocalDate) {
            return o.toString();
        }
        if (o instanceof BigDecimal) {
            return ((BigDecimal) o).toPlainString();
        }
        if (o instanceof java.util.Date) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) o);
        }
        return o.toString();
    }

    private static String collectedText(Object o) {
        if (o == null) {
            return "未采集";
        }
        if (o instanceof Number) {
            return ((Number) o).intValue() == 1 ? "已采集" : "未采集";
        }
        return "1".equals(o.toString()) ? "已采集" : "未采集";
    }

    private static String mediaText(Object o) {
        String s = fmt(o);
        if ("IMAGE".equalsIgnoreCase(s)) {
            return "图像";
        }
        if ("AUDIO".equalsIgnoreCase(s)) {
            return "音频";
        }
        return s;
    }

    private static String auditText(Object o) {
        if (o == null) {
            return "待核实";
        }
        int v;
        if (o instanceof Number) {
            v = ((Number) o).intValue();
        } else {
            try {
                v = Integer.parseInt(o.toString());
            } catch (NumberFormatException e) {
                return "待核实";
            }
        }
        if (v == 1) {
            return "已核实";
        }
        if (v == 2) {
            return "已驳回";
        }
        return "待核实";
    }

    private static String locSourceText(Object o) {
        String s = fmt(o);
        if (s.isEmpty()) {
            return "未知";
        }
        if ("GPS".equalsIgnoreCase(s)) {
            return "GPS定位";
        }
        if ("MANUAL".equalsIgnoreCase(s)) {
            return "手工录入";
        }
        if ("MAP".equalsIgnoreCase(s)) {
            return "地图选点";
        }
        if ("SIMULATED".equalsIgnoreCase(s) || "MOCK".equalsIgnoreCase(s)) {
            return "模拟数据";
        }
        return s;
    }

    private static String statusText(String status) {
        if (status == null || status.isEmpty()) {
            return "";
        }
        // 与 overview/report.jsp 的 STATUS_NAME 保持一致
        Map<String, String> map = statusMap();
        String name = map.get(status);
        return name != null ? name : status;
    }

    private static Map<String, String> statusMap() {
        Map<String, String> m = new java.util.HashMap<String, String>();
        m.put("DRAFT", "草稿");
        m.put("TO_ACCEPT", "待接收");
        m.put("TO_START", "待开始");
        m.put("IN_PROGRESS", "进行中");
        m.put("TO_ACCEPTANCE", "待验收");
        m.put("NEED_FIX", "待补正");
        m.put("COMPLETED", "已完成");
        m.put("CANCELLED", "已取消");
        return m;
    }

    private static String accConclusion(String op) {
        if (op == null || op.isEmpty()) {
            return "";
        }
        if (op.endsWith("acceptResult")) {
            return "通过";
        }
        if (op.endsWith("rejectResult")) {
            return "驳回";
        }
        return "";
    }

    private static String fileSizeText(Object o) {
        if (o == null) {
            return "";
        }
        long bytes;
        if (o instanceof Number) {
            bytes = ((Number) o).longValue();
        } else {
            try {
                bytes = Long.parseLong(o.toString());
            } catch (NumberFormatException e) {
                return o.toString();
            }
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }
}
