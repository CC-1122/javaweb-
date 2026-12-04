<%@ page pageEncoding="UTF-8" %>
<header class="sz-nav">
    <a class="sz-logo" href="${pageContext.request.contextPath}/index.jsp">森知</a>
    <nav class="sz-links">
        <a href="${pageContext.request.contextPath}/index.jsp">首页</a>
        <a href="${pageContext.request.contextPath}/page/identify/upload">识图</a>
        <a href="${pageContext.request.contextPath}/page/identify/upload?type=voice">知音</a>
        <a href="${pageContext.request.contextPath}/page/species/list">知识</a>
        <a href="${pageContext.request.contextPath}/page/expert/question">知道</a>
        <a href="${pageContext.request.contextPath}/page/community/list">社区</a>
        <a href="${pageContext.request.contextPath}/page/expert/workbench">专家</a>
        <a href="${pageContext.request.contextPath}/page/task/list">野外</a>
    </nav>
    <div class="sz-account">
        <% com.senzhi.entity.SysUser navUser = (com.senzhi.entity.SysUser) session.getAttribute("LOGIN_USER"); %>
        <% if (navUser != null) { %>
            <a class="account-name" href="${pageContext.request.contextPath}/page/user/profile"><%= navUser.getRealName() == null ? navUser.getUsername() : navUser.getRealName() %></a>
        <% } %>
        <a class="account" href="${pageContext.request.contextPath}<%= navUser != null ? "/page/user/profile" : "/page/login" %>" aria-label="个人中心">
            <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true"><path fill="currentColor" d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9m0-7.5c1.654 0 3 1.346 3 3s-1.346 3-3 3-3-1.346-3-3 1.346-3 3-3m7.97 14.617C19.315 15.81 16.037 13.5 12 13.5s-7.313 2.31-7.97 5.617c-.09.45.029.915.325 1.277a1.66 1.66 0 0 0 1.29.606h12.71c.503 0 .973-.22 1.29-.606.296-.362.416-.827.326-1.277Zm-1.615.383H5.645q-.09 0-.145-.09C5.922 17.286 8.137 15 12 15s6.078 2.286 6.485 4.441a.17.17 0 0 1-.13.059"/></svg>
        </a>
    </div>
</header>
<style>
    .sz-nav {
        position:sticky; top:0; z-index:30; height:56px; display:flex; align-items:center;
        justify-content:space-between; padding:0 28px; background:#fff; color:#171a20;
        border-bottom:1px solid #e5e5e5; font-family:"PingFang SC","Microsoft YaHei",Arial,sans-serif;
    }
    .sz-logo { font-weight:600; letter-spacing:2px; font-size:18px; color:#171a20; text-decoration:none; }
    .sz-links { display:flex; gap:20px; }
    .sz-links a, .sz-account a { color:#171a20; text-decoration:none; font-size:14px; font-weight:500; }
    .sz-account { display:flex; align-items:center; gap:10px; }
    .account { display:flex; color:#171a20; }
    @media (max-width:900px) {
        .sz-links { display:none; }
    }
</style>
