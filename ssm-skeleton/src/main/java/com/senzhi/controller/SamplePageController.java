package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SampleView;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SampleService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.List;

/**
 * 样本与概览的页面路由。
 * 全部为新增路径，不覆盖 PageController 已有映射。
 * 样本列表使用服务端渲染：request 放 PageInfo、session 取登录用户、application 取平台配置。
 */
@Controller
@RequestMapping("/page")
public class SamplePageController {

    @Autowired private SampleService sampleService;
    @Autowired private SysUserRoleService userRoleService;

    /** 样本列表（服务端渲染 + 分页 + 筛选保留） */
    @GetMapping("/sample/list")
    public String sampleList(HttpServletRequest req,
                             @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "10") int pageSize,
                             @RequestParam(required = false) Integer speciesId,
                             @RequestParam(required = false) Boolean unidentified,
                             @RequestParam(required = false) String mediaType,
                             @RequestParam(required = false) String keyword,
                             Model model) {
        initApplicationScope(req);
        PageInfo<SampleView> page = sampleService.list(speciesId, unidentified, mediaType,
                keyword, null, null, null, null, pageNum, pageSize);
        model.addAttribute("page", page);
        model.addAttribute("speciesId", speciesId);
        model.addAttribute("unidentified", unidentified);
        model.addAttribute("mediaType", mediaType);
        model.addAttribute("keyword", keyword);
        model.addAttribute("queryString", buildQueryString(req));
        return "sample/list";
    }

    /** 样本编辑/新增 */
    @GetMapping("/sample/edit")
    public String sampleEdit(@RequestParam(required = false) Integer sampleId,
                             HttpServletRequest req, Model model) {
        initApplicationScope(req);
        if (sampleId != null) {
            model.addAttribute("sample", sampleService.detail(sampleId));
        }
        return "sample/edit";
    }

    /** 超级管理员概览报表（新地址，避免与既有 /page/overview 冲突） */
    @GetMapping("/overview/report")
    public String overviewReport(HttpServletRequest req, Model model) {
        if (!isAdmin(req)) return "error/403";
        initApplicationScope(req);
        model.addAttribute("queryString", buildQueryString(req));
        return "overview/report";
    }

    /** 概览样本明细（带与概览一致的筛选条件） */
    @GetMapping("/overview/samples")
    public String overviewSamples(HttpServletRequest req,
                                  @RequestParam(defaultValue = "1") int pageNum,
                                  @RequestParam(defaultValue = "20") int pageSize,
                                  @RequestParam(required = false) Integer speciesId,
                                  @RequestParam(required = false) Boolean unidentified,
                                  @RequestParam(required = false) String mediaType,
                                  @RequestParam(required = false) String startDate,
                                  @RequestParam(required = false) String endDate,
                                  Model model) {
        if (!isAdmin(req)) return "error/403";
        initApplicationScope(req);
        PageInfo<SampleView> page = sampleService.list(speciesId, unidentified, mediaType,
                null, null, null, startDate, endDate, pageNum, pageSize);
        model.addAttribute("page", page);
        model.addAttribute("speciesId", speciesId);
        model.addAttribute("unidentified", unidentified);
        model.addAttribute("mediaType", mediaType);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("queryString", buildQueryString(req));
        return "overview/samples";
    }

    /** 仅 ADMIN / SUPER_ADMIN 可看概览页 */
    private boolean isAdmin(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }

    /** application 作用域：全站公共配置（JSP+JavaBean 课程知识点） */
    private void initApplicationScope(HttpServletRequest req) {        ServletContext app = req.getServletContext();
        if (app.getAttribute("PLATFORM_NAME") == null) {
            app.setAttribute("PLATFORM_NAME", "森知平台");
            app.setAttribute("DEFAULT_PAGE_SIZE", Integer.valueOf(10));
            app.setAttribute("UPLOAD_MAX_MB", Integer.valueOf(50));
        }
    }

    /** 生成保留筛选条件的分页查询串（不含 pageNum，以 & 开头） */
    private String buildQueryString(HttpServletRequest req) {
        StringBuilder sb = new StringBuilder();
        append(sb, "pageSize", req.getParameter("pageSize"));
        append(sb, "speciesId", req.getParameter("speciesId"));
        append(sb, "unidentified", req.getParameter("unidentified"));
        append(sb, "mediaType", req.getParameter("mediaType"));
        append(sb, "keyword", req.getParameter("keyword"));
        append(sb, "orgId", req.getParameter("orgId"));
        append(sb, "areaId", req.getParameter("areaId"));
        append(sb, "category", req.getParameter("category"));
        append(sb, "startDate", req.getParameter("startDate"));
        append(sb, "endDate", req.getParameter("endDate"));
        return sb.toString();
    }

    private void append(StringBuilder sb, String key, String value) {
        if (value == null || value.isEmpty()) return;
        sb.append('&').append(key).append('=').append(urlEncode(value));
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }
}
