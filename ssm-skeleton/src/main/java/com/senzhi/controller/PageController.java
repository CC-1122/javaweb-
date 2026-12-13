package com.senzhi.controller;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * 页面路由控制器 —— 把浏览器访问的 HTML 页面地址映射到对应 JSP 视图，与 /api/** 的 JSON 接口完全分开。
 * <p>调用链：浏览器地址栏/页面菜单 → 本类（直接返回视图名，不查业务数据）→ InternalResourceViewResolver 拼出 JSP 路径；
 * 唯一例外是 /page/expert/workbench，会查一次用户角色。</p>
 * <p>权限：绝大多数页面只返回视图名，真正的数据权限由页面里的 AJAX 接口把关；仅 /page/expert/workbench 在方法内校验
 * 必须已登录且角色含 EXPERT 或 SUPER_ADMIN，否则返回 error/403；/page/error/403、404、500 是给游客看的错误页。</p>
 * <p>作者：森知团队</p>
 */
/**
 * PageController —— 专门处理 JSP 视图跳转，与 /api/** 的 REST 接口分离。
 * 所有 JSP 页面请求都走这里，返回 InternalResourceViewResolver 拼接后的 JSP 路径。
 */
@Controller
@RequestMapping("/page")
public class PageController {

    @Autowired private SysUserRoleService userRoleService;

    // ============ 登录 & 首页 ============

    /**
     * GET /page/login（兼容 /page/login.jsp）打开登录页，游客可访问。
     * @return 视图名 login
     */
    @GetMapping(value = {"/login", "/login.jsp"})
    public String login() {
        return "login";
    }

    /**
     * GET /page/register 打开注册页，游客可访问。
     * @return 视图名 register
     */
    /** 注册页 */
    @GetMapping("/register")
    public String register() {
        return "register";
    }

    /**
     * GET /page/forgot 打开忘记密码页，游客可访问。
     * @return 视图名 forgot
     */
    /** 忘记密码页 */
    @GetMapping("/forgot")
    public String forgot() {
        return "forgot";
    }

    /**
     * GET /page/observation/list 打开“我的观察”列表页。
     * @return 视图名 observation/list
     */
    /** 我的观察 */
    @GetMapping("/observation/list")
    public String observationList() {
        return "observation/list";
    }

    /**
     * GET /page/knowledge/graph 打开知识图谱页面（可视化物种/分类关系）。
     * @return 视图名 knowledge/graph
     */
    /** 知识图谱 */
    @GetMapping("/knowledge/graph")
    public String knowledgeGraph() {
        return "knowledge/graph";
    }

    /**
     * GET /page/、/page/index、/page/home 首页入口，内部转发到根目录的 index.jsp。
     * @return 转发指令 forward:/index.jsp
     */
    @GetMapping(value = {"/", "/index", "/home"})
    public String index() {
        return "forward:/index.jsp";
    }

    // ============ 概览 / 管理后台 ============

    /**
     * GET /page/overview 概览入口，重定向到新的报表页（避免两个控制器映射同一路径）。
     * @return 重定向指令 redirect:/page/overview/report
     */
    @GetMapping("/overview")
    public String overview() {
        return "redirect:/page/overview/report";
    }

    // ============ 物种图鉴 ============

    /**
     * GET /page/species/list 打开物种图鉴列表页。
     * @return 视图名 species/list
     */
    @GetMapping("/species/list")
    public String speciesList() {
        return "species/list";
    }

    /**
     * GET /page/species/detail 打开物种详情页（物种 ID 由页面 JS 从查询参数取）。
     * @return 视图名 species/detail
     */
    @GetMapping("/species/detail")
    public String speciesDetail() {
        return "species/detail";
    }

    // ============ 识图 ============

    /**
     * GET /page/identify/upload 打开识图上传页。
     * @return 视图名 identify/upload
     */
    @GetMapping("/identify/upload")
    public String identifyUpload() {
        return "identify/upload";
    }

    /**
     * GET /page/identify/list 打开识图历史记录页。
     * @return 视图名 identify/list
     */
    @GetMapping("/identify/list")
    public String identifyList() {
        return "identify/list";
    }

    /**
     * GET /page/identify/voice 打开“知音”（听声识鸟/虫）页，复用识图上传视图。
     * @return 视图名 identify/upload
     */
    @GetMapping("/identify/voice")
    public String identifyVoice() {
        return "identify/upload";
    }

    /**
     * GET /page/chat 打开“知道”智能问答会话页。
     * @return 视图名 chat/index
     */
    /** 知道：可溯源的智能问答会话。 */
    @GetMapping("/chat")
    public String chat() {
        return "chat/index";
    }

    // ============ 社区 ============

    /**
     * GET /page/community/list 打开社区帖子列表页。
     * @return 视图名 community/list
     */
    @GetMapping("/community/list")
    public String communityList() {
        return "community/list";
    }

    /**
     * GET /page/community/post 打开发布帖子页。
     * @return 视图名 community/post
     */
    @GetMapping("/community/post")
    public String communityPost() {
        return "community/post";
    }

    /**
     * GET /page/community/my 打开“我发布的帖子”页。
     * @return 视图名 community/my
     */
    @GetMapping("/community/my")
    public String myCommunityPosts() {
        return "community/my";
    }

    /**
     * GET /page/community/detail 打开社区帖子详情页（帖子 ID 由页面 JS 从查询参数取）。
     * @return 视图名 community/detail
     */
    @GetMapping("/community/detail")
    public String communityDetail() {
        return "community/detail";
    }

    // ============ 专家问答 ============

    /**
     * GET /page/expert/workbench 打开专家工作台页面，是本类唯一在服务端做角色校验的页面。
     * @param request 当前请求，用于从 Session 取登录用户并查其角色码
     * @return 视图名：角色含 EXPERT 或 SUPER_ADMIN 时返回 expert/workbench，否则返回 error/403
     * @throws com.senzhi.common.result.BusinessException 未登录时由 SessionUtil.requireUser 抛出
     */
    @GetMapping("/expert/workbench")
    public String expertWorkbench(HttpServletRequest request) {
        SysUser user = SessionUtil.requireUser(request);
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null || (!roles.contains("EXPERT") && !roles.contains("SUPER_ADMIN"))) {
            return "error/403";
        }
        return "expert/workbench";
    }

    /**
     * GET /page/expert/question 打开“我的提问”列表页。
     * @return 视图名 expert/question/list
     */
    @GetMapping("/expert/question")
    public String expertQuestionList() {
        return "expert/question/list";
    }

    /**
     * GET /page/expert/question/detail 打开专家问答详情页。
     * @return 视图名 expert/question/detail
     */
    @GetMapping("/expert/question/detail")
    public String expertQuestionDetail() {
        return "expert/question/detail";
    }

    /**
     * GET /page/expert/apply 打开“申请成为专家”页。
     * @return 视图名 expert/apply
     */
    @GetMapping("/expert/apply")
    public String expertApply() {
        return "expert/apply";
    }

    // ============ 野外任务 ============

    /**
     * GET /page/task/list 打开野外任务列表页。
     * @return 视图名 task/list
     */
    @GetMapping("/task/list")
    public String taskList() {
        return "task/list";
    }

    /**
     * GET /page/task/detail 打开野外任务详情页（任务 ID 由页面 JS 从查询参数取）。
     * @return 视图名 task/detail
     */
    @GetMapping("/task/detail")
    public String taskDetail() {
        return "task/detail";
    }

    // ============ 作业区 / 样点 ============

    /**
     * GET /page/area/list 打开作业区管理页。
     * @return 视图名 area/list
     */
    @GetMapping("/area/list")
    public String areaList() {
        return "area/list";
    }

    // ============ 组织管理 ============

    /**
     * GET /page/org/list 打开单位管理页。
     * @return 视图名 org/list
     */
    @GetMapping("/org/list")
    public String orgList() {
        return "org/list";
    }

    // ============ 通知中心 ============

    /**
     * GET /page/notification/list 打开通知中心页。
     * @return 视图名 notification/list
     */
    @GetMapping("/notification/list")
    public String notificationList() {
        return "notification/list";
    }

    // ============ 我的收藏 ============

    /**
     * GET /page/favorite/list 打开“我的收藏”页。
     * @return 视图名 favorite/list
     */
    @GetMapping("/favorite/list")
    public String favoriteList() {
        return "favorite/list";
    }

    // ============ 个人中心 ============

    /**
     * GET /page/user/profile 打开个人中心页（资料修改、改密码等）。
     * @return 视图名 user/profile
     */
    @GetMapping("/user/profile")
    public String userProfile() {
        return "user/profile";
    }

    // ============ 错误页 ============

    /**
     * GET /page/error/403 打开 403 无权限页。
     * @return 视图名 error/403
     */
    @GetMapping("/error/403")
    public String error403() { return "error/403"; }

    /**
     * GET /page/error/404 打开 404 找不到页面页。
     * @return 视图名 error/404
     */
    @GetMapping("/error/404")
    public String error404() { return "error/404"; }

    /**
     * GET /page/error/500 打开 500 服务器错误页。
     * @return 视图名 error/500
     */
    @GetMapping("/error/500")
    public String error500() { return "error/500"; }
}
