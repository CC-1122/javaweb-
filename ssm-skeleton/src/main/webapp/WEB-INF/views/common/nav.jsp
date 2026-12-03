<%@ page pageEncoding="UTF-8" %>
<%-- 公共导航栏片段，被所有 JSP include 使用 --%>
<nav class="navbar navbar-expand-lg navbar-dark" style="background:#1e3a5f">
    <div class="container-fluid">
        <a class="navbar-brand" href="${pageContext.request.contextPath}/index.jsp">🌿 森知平台</a>
        <button class="navbar-toggler" data-bs-toggle="collapse" data-bs-target="#nav">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="nav">
            <ul class="navbar-nav me-auto">
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/index.jsp">首页</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/species/list">📚 图鉴</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/identify/upload">📷 识图</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/community/list">🌐 社区</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/expert/workbench">🧠 专家</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/area/list">🏢 作业区</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/task/list">📋 任务</a></li>
            </ul>
            <ul class="navbar-nav">
                <% Object _u = session.getAttribute("LOGIN_USER"); %>
                <% if (_u != null) { %>
                    <li class="nav-item"><span class="nav-link">👤 ${sessionScope.LOGIN_USER.realName}</span></li>
                    <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/api/auth/logout">退出</a></li>
                <% } else { %>
                    <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/page/login">登录</a></li>
                <% } %>
            </ul>
        </div>
    </div>
</nav>
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
