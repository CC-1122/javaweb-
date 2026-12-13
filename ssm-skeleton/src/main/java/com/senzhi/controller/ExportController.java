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
 * 数据导出控制器 —— 提供 4 类 CSV 下载：计划点位、物种样本、观察定位、任务验收结果，文件用 UTF-8 BOM 保证 Excel 不乱码。
 * <p>调用链：报表/列表页的“导出”按钮 → 本类 → ExportService（按用户数据权限拼 SQL）→ JdbcTemplate → field_task、field_work_area、
 * biz_sample、biz_observation、field_acceptance 等表 → CsvExportUtil 写出 CSV 流。</p>
 * <p>权限：本类不使用 @RequireRole，登录即可导出，但数据范围由 ExportService 下推到 SQL 控制：
 * SUPER_ADMIN/ADMIN 全量、ORG_MGR 仅本单位、普通用户仅本人；未登录会被 SessionUtil.requireUser 拒绝。</p>
 * <p>作者：森知团队</p>
 */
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

    /**
     * GET /api/export/points 导出“计划/采集点位”CSV，列含任务名、作业区、点位序号、经纬度、坐标来源、采集状态、备注。
     * @param taskId 任务 ID，可选，只导出某个任务的点位
     * @param workAreaId 作业区 ID，可选，只导出某个作业区的点位
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流（attachment 下载）
     * @throws IOException 写响应流出错
     */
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

    /**
     * GET /api/export/samples 导出“物种样本”CSV，列含样本 ID、物种名（未鉴定会写成“未鉴定”）、媒体类型、文件名、大小、上传者、审核状态等。
     * @param workAreaId 作业区 ID，可选，只导出某个作业区的样本
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流
     * @throws IOException 写响应流出错
     */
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

    /**
     * GET /api/export/gps 导出“观察定位”CSV，列含观察 ID、物种名、观察人、经纬度、坐标来源、观察时间、任务、作业区。
     * @param taskId 任务 ID，可选
     * @param workAreaId 作业区 ID，可选
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流
     * @throws IOException 写响应流出错
     */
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

    /**
     * GET /api/export/acceptance 导出“任务验收结果”CSV，列含任务 ID、任务名、负责人、单位、状态、验收结论、验收人、验收时间、验收意见。
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流
     * @throws IOException 写响应流出错
     */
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

    /** 私有辅助：统一写出 CSV——生成“名称_日期.csv”的下载头，内容交给 CsvExportUtil。 */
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

    /** 私有辅助：把各种类型的值统一转成 CSV 单元格字符串（日期格式化、BigDecimal 不用科学计数法、null 转空串）。 */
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

    /** 私有辅助：采集状态码转中文（1 已采集 / 其他未采集）。 */
    private static String collectedText(Object o) {
        if (o == null) {
            return "未采集";
        }
        if (o instanceof Number) {
            return ((Number) o).intValue() == 1 ? "已采集" : "未采集";
        }
        return "1".equals(o.toString()) ? "已采集" : "未采集";
    }

    /** 私有辅助：媒体类型码转中文（IMAGE 图像 / AUDIO 音频）。 */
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

    /** 私有辅助：审核状态码转中文（1 已核实 / 2 已驳回 / 其他待核实）。 */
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

    /** 私有辅助：定位来源码转中文（GPS 定位/手工录入/地图选点/模拟数据）。 */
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

    /** 私有辅助：任务状态码转中文，未识别的码原样输出。 */
    private static String statusText(String status) {
        if (status == null || status.isEmpty()) {
            return "";
        }
        // 与 overview/report.jsp 的 STATUS_NAME 保持一致
        Map<String, String> map = statusMap();
        String name = map.get(status);
        return name != null ? name : status;
    }

    /** 私有辅助：任务状态码到中文名的字典。 */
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

    /** 私有辅助：从验收操作码判断验收结论（acceptResult 通过 / rejectResult 驳回）。 */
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

    /** 私有辅助：字节数转成 B / KB / MB 的可读文本。 */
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
