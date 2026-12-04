package com.senzhi.controller;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * PageController —— 专门处理 JSP 视图跳转，与 /api/** 的 REST 接口分离。
 * 所有 JSP 页面请求都走这里，返回 InternalResourceViewResolver 拼接后的 JSP 路径。
 */
@Controller
@RequestMapping("/page")
public class PageController {

    // ============ 登录 & 首页 ============

    @GetMapping(value = {"/login", "/login.jsp"})
    public String login() {
        return "login";
    }

    @GetMapping(value = {"/", "/index", "/home"})
    public String index() {
        return "forward:/index.jsp";
    }

    // ============ 概览 / 管理后台 ============

    @GetMapping("/overview")
    public String overview() {
        return "overview/summary";
    }

    // ============ 物种图鉴 ============

    @GetMapping("/species/list")
    public String speciesList() {
        return "species/list";
    }

    @GetMapping("/species/detail")
    public String speciesDetail() {
        return "species/detail";
    }

    // ============ 识图 ============

    @GetMapping("/identify/upload")
    public String identifyUpload() {
        return "identify/upload";
    }

    @GetMapping("/identify/list")
    public String identifyList() {
        return "identify/list";
    }

    // ============ 社区 ============

    @GetMapping("/community/list")
    public String communityList() {
        return "community/list";
    }

    @GetMapping("/community/post")
    public String communityPost() {
        return "community/post";
    }

    @GetMapping("/community/detail")
    public String communityDetail() {
        return "community/detail";
    }

    @GetMapping("/community/edit")
    public String communityEdit() {
        return "community/edit";
    }

    @GetMapping("/community/mine")
    public String communityMine() {
        return "community/mine";
    }

    // ============ 专家问答 ============

    @GetMapping("/expert/workbench")
    public String expertWorkbench() {
        return "expert/workbench";
    }

    @GetMapping("/expert/question")
    public String expertQuestionList() {
        return "expert/question/list";
    }

    @GetMapping("/expert/question/detail")
    public String expertQuestionDetail() {
        return "expert/question/detail";
    }

    // ============ 野外任务 ============

    @GetMapping("/task/list")
    public String taskList() {
        return "task/list";
    }

    @GetMapping("/task/detail")
    public String taskDetail() {
        return "task/detail";
    }

    // ============ 作业区 / 样点 ============

    @GetMapping("/area/list")
    public String areaList() {
        return "area/list";
    }

    // ============ 组织管理 ============

    @GetMapping("/org/list")
    public String orgList() {
        return "org/list";
    }

    // ============ 通知中心 ============

    @GetMapping("/notification/list")
    public String notificationList() {
        return "notification/list";
    }

    // ============ 我的收藏 ============

    @GetMapping("/favorite/list")
    public String favoriteList() {
        return "favorite/list";
    }

    // ============ 个人中心 ============

    @GetMapping("/user/profile")
    public String userProfile() {
        return "user/profile";
    }

    // ============ 错误页 ============

    @GetMapping("/error/403")
    public String error403() { return "error/403"; }

    @GetMapping("/error/404")
    public String error404() { return "error/404"; }

    @GetMapping("/error/500")
    public String error500() { return "error/500"; }

    // ============ 公共：注入登录用户信息到 Model ============
    // 供 JSP 使用，这样 JSP 里可以简化 EL 表达式
    private ModelAndView mav(String viewName, HttpServletRequest req) {
        ModelAndView mav = new ModelAndView(viewName);
        SysUser user = SessionUtil.getUser(req);
        if (user != null) {
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("userId", user.getUserId());
            userMap.put("username", user.getUsername());
            userMap.put("realName", user.getRealName());
            userMap.put("email", user.getEmail());
            userMap.put("avatarUrl", user.getAvatarUrl());
            mav.addObject("currentUser", userMap);
        }
        return mav;
    }
}
