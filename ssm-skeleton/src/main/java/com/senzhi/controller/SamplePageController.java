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
 * 样本与概览页面路由控制器（JSP 服务端渲染）—— 打开样本列表/编辑页，以及超级管理员概览报表页。
 * <p>调用链：浏览器访问页面地址 → 本类 → SampleService（样本列表/详情）→ SampleMapper → biz_sample 相关表；
 * 查询结果放进 request 的 Model，交给 JSP 渲染；同时在 application 作用域写入平台公共配置。</p>
 * <p>权限：/page/overview/report 与 /page/overview/samples 在方法内校验必须是 ADMIN 或 SUPER_ADMIN，否则返回 error/403；
 * 样本列表与样本编辑页不做服务端校验，数据范围由接口层把关。游客访问概览页会被挡掉。</p>
 * <p>作者：森知团队</p>
 */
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

    /**
     * GET /page/sample/list 渲染样本列表页（服务端分页，并把筛选条件回填到页面以便保留查询状态）。
     * @param req 当前请求，用于初始化 application 公共配置并生成保留筛选条件的查询串
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param speciesId 物种 ID，可选
     * @param unidentified 是否只看待鉴定样本，可选
     * @param mediaType 媒体类型，可选（IMAGE/AUDIO）
     * @param keyword 关键字，可选，模糊搜索物种名或文件名
     * @param model 视图模型，方法会把 page、speciesId、unidentified、mediaType、keyword、queryString 放进去给 JSP 用
     * @return 视图名 sample/list
     */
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

    /**
     * GET /page/sample/edit 打开发布/编辑样本页；带 sampleId 时先查详情回填表单。
     * @param sampleId 样本 ID，可选；不传表示新增
     * @param req 当前请求，用于初始化 application 公共配置
     * @param model 视图模型，编辑时放入 sample（SampleView）
     * @return 视图名 sample/edit
     */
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

    /**
     * GET /page/overview/report 渲染超级管理员概览报表页（图表数据由页面再异步调 /api/overview/stats）。
     * @param req 当前请求，用于判断角色、初始化 application 公共配置、生成筛选查询串
     * @param model 视图模型，放入 queryString（保留筛选条件用）
     * @return 视图名：管理员返回 overview/report，否则 error/403
     */
    /** 超级管理员概览报表（新地址，避免与既有 /page/overview 冲突） */
    @GetMapping("/overview/report")
    public String overviewReport(HttpServletRequest req, Model model) {
        if (!isAdmin(req)) return "error/403";
        initApplicationScope(req);
        model.addAttribute("queryString", buildQueryString(req));
        return "overview/report";
    }

    /**
     * GET /page/overview/samples 渲染概览页下钻的样本明细表（筛选条件与概览图表保持一致）。
     * @param req 当前请求，用于判断角色、初始化 application 公共配置、生成筛选查询串
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 20
     * @param speciesId 物种 ID，可选
     * @param unidentified 是否只看待鉴定样本，可选
     * @param mediaType 媒体类型，可选
     * @param startDate 采集开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 采集结束日期，可选
     * @param model 视图模型，放入 page 及各筛选条件供 JSP 回显
     * @return 视图名：管理员返回 overview/samples，否则 error/403
     */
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
    /** 私有辅助：首次访问时把平台名称、默认分页大小、上传上限写入 application 作用域，全站共用一份。 */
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

    /** 私有辅助：拼接 key=value 形式的查询串片段，跳过空值并对值做 URL 编码。 */
    private void append(StringBuilder sb, String key, String value) {
        if (value == null || value.isEmpty()) return;
        sb.append('&').append(key).append('=').append(urlEncode(value));
    }

    /** 私有辅助：UTF-8 URL 编码，编码不支持时原样返回。 */
    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }
}
