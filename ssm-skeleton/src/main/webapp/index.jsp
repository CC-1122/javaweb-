<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.senzhi.entity.SysUser, com.senzhi.entity.SysRole" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <title>森知平台 - 首页</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body {
            font-family:'Microsoft YaHei','PingFang SC',sans-serif;
            background:#f5f7fa; color:#333; min-height:100vh;
            display:flex; flex-direction:column;
        }

        /* ============ 顶部导航 ============ */
        header {
            background:#1e3a5f; color:#fff; padding:0 36px; height:64px;
            display:flex; align-items:center; justify-content:space-between;
            box-shadow:0 2px 8px rgba(0,0,0,.15);
            position:sticky; top:0; z-index:100;
        }
        header .logo {
            font-size:20px; font-weight:700; letter-spacing:1px;
        }
        header .menu { display:flex; align-items:center; gap:4px; }
        header .menu a {
            color:#fff; text-decoration:none; font-size:14px;
            padding:8px 16px; border-radius:6px; transition:background .2s;
        }
        header .menu a:hover { background:rgba(255,255,255,.15); }
        header .menu a.active { background:rgba(255,255,255,.2); font-weight:600; }
        header .user { font-size:14px; display:flex; align-items:center; gap:14px; }
        header .user a { color:#ffcdd2; text-decoration:none; }
        header .user a:hover { color:#ff8a80; }
        header .user .user-info {
            display:flex; align-items:center; gap:8px;
        }

        /* ============ Hero ============ */
        .hero {
            background:linear-gradient(135deg,#1e3a5f 0%,#2e7d32 100%);
            color:#fff; padding:80px 30px 70px; text-align:center;
            position:relative; overflow:hidden;
        }
        .hero::before {
            content:''; position:absolute; inset:0;
            background:url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='60' height='60'><circle cx='30' cy='30' r='1' fill='white' opacity='0.15'/></svg>");
            pointer-events:none;
        }
        .hero h1 {
            font-size:44px; margin-bottom:16px; position:relative;
            text-shadow:0 2px 12px rgba(0,0,0,.15);
        }
        .hero p { font-size:17px; opacity:.9; position:relative; letter-spacing:1px; }
        .hero .tagline { margin-top:10px; font-size:13px; opacity:.7; }

        /* ============ 功能卡片 ============ */
        .entry-cards {
            display:grid; grid-template-columns:repeat(4,1fr);
            gap:22px; padding:50px 30px; max-width:1180px; margin:0 auto;
            flex:1;
        }
        .card {
            background:#fff; border-radius:12px; padding:30px 22px; text-align:center;
            box-shadow:0 2px 12px rgba(0,0,0,.06); cursor:pointer;
            transition:transform .2s ease, box-shadow .2s ease;
            border:1px solid transparent;
        }
        .card:hover {
            transform:translateY(-5px);
            box-shadow:0 10px 28px rgba(30,58,95,.15);
            border-color:#a5d6a7;
        }
        .card .icon {
            font-size:48px; margin-bottom:12px; line-height:1;
        }
        .card h3 { font-size:16px; color:#1e3a5f; margin-bottom:8px; font-weight:600; }
        .card p { font-size:13px; color:#777; line-height:1.6; }

        /* ============ 底部 ============ */
        footer {
            background:#1e3a5f; color:#cdd6e0; text-align:center;
            padding:24px 20px; font-size:13px;
        }
        footer .links a { color:#a5d6a7; text-decoration:none; margin:0 10px; }
        footer .links a:hover { text-decoration:underline; }

        @media (max-width:900px) {
            .entry-cards { grid-template-columns:repeat(2,1fr); }
            .hero h1 { font-size:30px; }
            header .menu { display:none; }
        }
    </style>
</head>
<body>
<%
    // 登录状态 & 管理员角色判断
    SysUser _loginUser = (SysUser) session.getAttribute("LOGIN_USER");
    boolean _isLogin = _loginUser != null;
    boolean _isAdmin = false;
    if (_isLogin && _loginUser.getRoles() != null) {
        for (SysRole r : _loginUser.getRoles()) {
            String code = r.getRoleCode();
            if ("ADMIN".equals(code) || "SUPER_ADMIN".equals(code)) {
                _isAdmin = true; break;
            }
        }
    }
    pageContext.setAttribute("_isLogin", _isLogin);
    pageContext.setAttribute("_isAdmin", _isAdmin);
%>

    <header>
        <div class="logo">🌿 森知平台</div>
        <nav class="menu">
            <a href="${pageContext.request.contextPath}/index.jsp" class="active">首页</a>
            <a href="${pageContext.request.contextPath}/page/species/list">图鉴</a>
            <a href="${pageContext.request.contextPath}/page/identify/upload">识图</a>
            <c:if test="${_isLogin}">
                <a href="${pageContext.request.contextPath}/page/community/list">社区</a>
                <a href="${pageContext.request.contextPath}/page/expert/workbench">专家问答</a>
                <a href="${pageContext.request.contextPath}/page/task/list">野外任务</a>
            </c:if>
            <c:if test="${_isAdmin}">
                <a href="${pageContext.request.contextPath}/page/overview">管理概览</a>
            </c:if>
        </nav>
        <div class="user">
            <c:if test="${_isLogin}">
                <span class="user-info">👤 ${sessionScope.LOGIN_USER.realName}</span>
                <a href="${pageContext.request.contextPath}/page/user/profile">个人中心</a>
                <a href="${pageContext.request.contextPath}/api/auth/logout">退出</a>
            </c:if>
            <c:if test="${!_isLogin}">
                <a href="${pageContext.request.contextPath}/page/login">登录 / 注册</a>
            </c:if>
        </div>
    </header>

    <section class="hero">
        <h1>探索自然，记录生命</h1>
        <p>野生动植物识图 · 知音辨识 · 知识图谱 · 野外调查协作</p>
        <div class="tagline">Senzhi Eco - 让每一次观察都被珍藏</div>
    </section>

    <main class="entry-cards">
        <a class="card" href="${pageContext.request.contextPath}/page/identify/upload">
            <div class="icon">📷</div>
            <h3>识图</h3>
            <p>上传图片智能识别动植物物种</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/identify/list">
            <div class="icon">🎵</div>
            <h3>知音</h3>
            <p>鸟类叫声智能辨识与声纹分析</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/species/list">
            <div class="icon">📚</div>
            <h3>知识</h3>
            <p>完整物种图鉴与生物分类树</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/expert/question">
            <div class="icon">💡</div>
            <h3>知道</h3>
            <p>自然知识智能问答与专家答疑</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/community/list">
            <div class="icon">🌐</div>
            <h3>社区</h3>
            <p>观鸟爱好者交流与观察记录分享</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/expert/workbench">
            <div class="icon">🧠</div>
            <h3>专家</h3>
            <p>专家工作台与在线鉴定服务</p>
        </a>
        <a class="card" href="${pageContext.request.contextPath}/page/task/list">
            <div class="icon">🏕️</div>
            <h3>野外</h3>
            <p>野外调查任务与样点管理</p>
        </a>
        <c:if test="${_isAdmin}">
            <a class="card" href="${pageContext.request.contextPath}/page/overview">
                <div class="icon">⚙️</div>
                <h3>管理</h3>
                <p>平台数据概览与运营管理</p>
            </a>
        </c:if>
    </main>

    <footer>
        <div class="links">
            <a href="${pageContext.request.contextPath}/page/species/list">物种图鉴</a>
            <a href="${pageContext.request.contextPath}/page/community/list">社区</a>
            <a href="${pageContext.request.contextPath}/page/login">登录</a>
        </div>
        <div style="margin-top:10px">
            © 2024 森知生态科技 · Senzhi Eco Platform · 野生动植物识别与知识服务
        </div>
    </footer>

    <script>
        var ctx = '${pageContext.request.contextPath}';
        // 预留后续扩展：与 /api/auth/me 联动更新用户态
    </script>
</body>
</html>
