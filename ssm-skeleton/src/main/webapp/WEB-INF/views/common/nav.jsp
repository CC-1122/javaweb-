<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%--
    片段：全站公共导航（common/nav.jsp）
    被哪些页面 include：几乎全部业务页面在 <body> 开头 include（login/register/forgot 与 error/* 除外）
    提供内容：顶部导航栏、移动端底部导航、全局 toast 容器，以及角色标志位
    变量：_szAdmin / _szExpert / _szManager / _szOrgManager / _szWorker / _szSuper / _szPath
          （根据 sessionScope.LOGIN_USER.roles 计算，页面用 ${_szXxx} 控制按钮显示）
--%>
<c:set var="_szAdmin" value="false"/>
<c:set var="_szExpert" value="false"/>
<c:set var="_szManager" value="false"/>
<c:set var="_szOrgManager" value="false"/>
<c:set var="_szWorker" value="false"/>
<c:set var="_szSuper" value="false"/>
<c:forEach var="_szRole" items="${sessionScope.LOGIN_USER.roles}">
    <c:if test="${_szRole.roleCode eq 'ADMIN' or _szRole.roleCode eq 'SUPER_ADMIN'}"><c:set var="_szAdmin" value="true"/></c:if>
    <c:if test="${_szRole.roleCode eq 'EXPERT'}"><c:set var="_szExpert" value="true"/></c:if>
    <c:if test="${_szRole.roleCode eq 'ORG_MGR' or _szRole.roleCode eq 'WORKER'}"><c:set var="_szManager" value="true"/></c:if>
    <c:if test="${_szRole.roleCode eq 'ORG_MGR'}"><c:set var="_szOrgManager" value="true"/></c:if>
    <c:if test="${_szRole.roleCode eq 'WORKER'}"><c:set var="_szWorker" value="true"/></c:if>
    <c:if test="${_szRole.roleCode eq 'SUPER_ADMIN'}"><c:set var="_szSuper" value="true"/></c:if>
</c:forEach>
<%-- 角色标志位：遍历 sessionScope.LOGIN_USER.roles 得出各角色布尔值 --%>
<c:set var="_szPath" value="${pageContext.request.requestURI}"/>
<%-- 顶部导航栏：品牌、主导航链接、工作区下拉、账号区 --%>
<a class="skip-link" href="#mainContent">跳到主要内容</a>
<div class="app-header" role="banner">
    <div class="app-nav-inner">
        <a class="app-brand" href="${pageContext.request.contextPath}/index.jsp" aria-label="森知平台首页">
            <span class="brand-mark"><i data-lucide="sprout"></i></span>
            <span><strong>森知</strong><small>SENZHI PLATFORM</small></span>
        </a>
        <button class="icon-btn mobile-menu-btn" type="button" data-menu-toggle
                aria-label="打开导航" aria-controls="appLinks" aria-expanded="false" title="导航">
            <i data-lucide="menu"></i>
        </button>
        <nav class="app-links" id="appLinks" aria-label="主导航">
            <button class="icon-btn mobile-nav-close" type="button" data-menu-toggle
                    aria-label="关闭导航" title="关闭导航">
                <i data-lucide="x"></i>
            </button>
            <a class="${fn:contains(_szPath, '/index.jsp') ? 'active' : ''}" href="${pageContext.request.contextPath}/index.jsp">首页</a>
            <a class="${fn:contains(_szPath, '/identify/') ? 'active' : ''}" href="${pageContext.request.contextPath}/page/identify/upload">识图知音</a>
            <a class="${fn:contains(_szPath, '/species/') ? 'active' : ''}" href="${pageContext.request.contextPath}/page/species/list">物种图鉴</a>
            <a class="${fn:contains(_szPath, '/chat/') ? 'active' : ''}" href="${pageContext.request.contextPath}/page/chat">知道问答</a>
            <a class="${fn:contains(_szPath, '/community/') ? 'active' : ''}" href="${pageContext.request.contextPath}/page/community/list">社区</a>
            <a class="${fn:contains(_szPath, '/expert/question') ? 'active' : ''}" href="${pageContext.request.contextPath}/page/expert/question">专家问答</a>
            <c:if test="${not empty sessionScope.LOGIN_USER}">
                <details class="nav-work">
                    <summary class="${fn:contains(_szPath, '/task/') or fn:contains(_szPath, '/area/') or fn:contains(_szPath, '/overview/') or fn:contains(_szPath, '/admin/') ? 'active' : ''}">工作区 <i data-lucide="chevron-down"></i></summary>
                    <div class="nav-popover">
                        <a href="${pageContext.request.contextPath}/page/task/list"><i data-lucide="clipboard-list"></i>野外任务</a>
                        <a href="${pageContext.request.contextPath}/page/area/list"><i data-lucide="map"></i>作业区</a>
                        <a href="${pageContext.request.contextPath}/page/observation/list"><i data-lucide="notebook-pen"></i>我的观察</a>
                        <a href="${pageContext.request.contextPath}/page/favorite/list"><i data-lucide="bookmark"></i>我的收藏</a>
                        <a href="${pageContext.request.contextPath}/page/community/my"><i data-lucide="notebook-tabs"></i>我的分享</a>
                        <a href="${pageContext.request.contextPath}/page/sample/list"><i data-lucide="images"></i>物种样本</a>
                        <a href="${pageContext.request.contextPath}/page/org/list"><i data-lucide="building-2"></i>单位协作</a>
                        <a href="${pageContext.request.contextPath}/page/expert/apply"><i data-lucide="badge-plus"></i>专家申请</a>
                        <c:if test="${_szExpert or _szSuper}"><a href="${pageContext.request.contextPath}/page/expert/workbench"><i data-lucide="badge-check"></i>专家工作台</a></c:if>
                        <c:if test="${_szAdmin}">
                            <a href="${pageContext.request.contextPath}/page/overview/report"><i data-lucide="chart-no-axes-combined"></i>系统概览</a>
                            <a href="${pageContext.request.contextPath}/page/admin/user"><i data-lucide="users"></i>账号权限</a>
                            <a href="${pageContext.request.contextPath}/page/admin/content"><i data-lucide="shield-check"></i>内容审核</a>
                            <a href="${pageContext.request.contextPath}/page/admin/expert"><i data-lucide="badge-check"></i>专家审核与分派</a>
                            <a href="${pageContext.request.contextPath}/page/admin/file"><i data-lucide="folder-cog"></i>文件管理</a>
                            <a href="${pageContext.request.contextPath}/page/admin/log"><i data-lucide="scroll-text"></i>操作日志</a>
                        </c:if>
                    </div>
                </details>
            </c:if>
        </nav>
        <div class="app-account">
            <c:choose>
                <c:when test="${not empty sessionScope.LOGIN_USER}">
                    <a class="icon-btn account-notice" href="${pageContext.request.contextPath}/page/notification/list" title="通知" aria-label="通知"><i data-lucide="bell"></i></a>
                    <a class="account-name" href="${pageContext.request.contextPath}/page/user/profile"><i data-lucide="circle-user-round"></i><span><c:out value="${sessionScope.LOGIN_USER.realName}"/></span></a>
                    <button class="icon-btn" type="button" data-logout title="退出系统" aria-label="退出系统"><i data-lucide="log-out"></i></button>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-sm btn-outline-light" href="${pageContext.request.contextPath}/page/login">登录</a>
                    <a class="btn btn-sm btn-light" href="${pageContext.request.contextPath}/page/register">注册</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
<div class="mobile-nav-backdrop" data-menu-toggle></div>
<%-- 移动端底部快捷导航 --%>
<nav class="mobile-bottom-nav" aria-label="移动端快捷导航">
    <a href="${pageContext.request.contextPath}/index.jsp"><i data-lucide="house"></i><span>首页</span></a>
    <a href="${pageContext.request.contextPath}/page/identify/upload"><i data-lucide="scan-search"></i><span>识别</span></a>
    <a href="${pageContext.request.contextPath}/page/species/list"><i data-lucide="book-open"></i><span>图鉴</span></a>
    <c:choose>
        <c:when test="${not empty sessionScope.LOGIN_USER}"><a href="${pageContext.request.contextPath}/page/user/profile"><i data-lucide="user-round"></i><span>我的</span></a></c:when>
        <c:otherwise><a href="${pageContext.request.contextPath}/page/login"><i data-lucide="log-in"></i><span>登录</span></a></c:otherwise>
    </c:choose>
</nav>
<%-- 全局 toast 容器 + Bootstrap JS --%>
<div id="appToast" class="app-toast" role="status" aria-live="polite"></div>
<script src="${pageContext.request.contextPath}/static/vendor/bootstrap/bootstrap.bundle.min.js"></script>
