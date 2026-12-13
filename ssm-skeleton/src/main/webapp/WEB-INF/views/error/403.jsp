<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：403 无权限提示页
    路由：GET /page/error/403；AdminPageController / SamplePageController / PageController 角色校验失败时也返回本视图
    数据：无 request / session 数据，纯静态页面（仅用 pageContext.request.contextPath 拼链接）
    交互：无接口调用；「返回上一页」「回到首页」为纯前端跳转
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <title>403 - 无权限访问 · 森知</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/static/favicon.svg"/>
    <%-- 内联样式：错误页独立配色、入场动画与响应式（不依赖 app.css） --%>
    <style>
        :root { --forest-950:#102d24; --forest-800:#1d4d3c; --forest-700:#27624b; --forest-600:#34765b; --forest-100:#e5efe9; --ink:#1e2924; --muted:#68756e; --line:#dce3de; --gold:#c8932f; }
        * { margin:0; padding:0; box-sizing:border-box; }
        body { min-height:100vh; display:grid; place-items:center; padding:24px; background:radial-gradient(1200px 600px at 15% 10%, #1d4d3c 0%, #102d24 55%, #0b2018 100%); color:var(--ink); font-family:"Microsoft YaHei","PingFang SC","Noto Sans CJK SC",Arial,sans-serif; -webkit-font-smoothing:antialiased; }
        body::before, body::after { content:''; position:fixed; border-radius:50%; filter:blur(60px); pointer-events:none; }
        body::before { width:320px; height:320px; left:-80px; bottom:-60px; background:#34765b; opacity:.35; }
        body::after { width:240px; height:240px; right:-60px; top:-40px; background:#c8932f; opacity:.18; }
        .err-box { position:relative; width:min(520px,100%); padding:44px 40px 38px; background:#fff; border-radius:14px; box-shadow:0 24px 70px rgba(6,24,18,.38); text-align:center; animation:rise .45s cubic-bezier(.22,.61,.36,1) both; }
        @keyframes rise { from { opacity:0; transform:translateY(14px); } to { opacity:1; transform:none; } }
        @keyframes float { 0%,100%{transform:translateY(0)} 50%{transform:translateY(-6px)} }
        .err-mark { width:74px; height:74px; margin:0 auto 18px; display:grid; place-items:center; border-radius:50%; background:var(--gold-soft,#fbf3df); color:var(--gold); animation:float 3.6s ease-in-out infinite; }
        .err-mark svg { width:36px; height:36px; }
        .err-code { font-size:58px; font-weight:800; line-height:1; letter-spacing:2px; color:var(--forest-950); }
        .err-code span { color:var(--gold); }
        .err-title { margin:10px 0 8px; font-size:19px; font-weight:700; color:var(--forest-950); }
        .err-desc { max-width:370px; margin:0 auto 28px; color:var(--muted); font-size:14px; line-height:1.8; }
        .err-actions { display:flex; gap:10px; justify-content:center; flex-wrap:wrap; }
        .err-btn { display:inline-flex; align-items:center; justify-content:center; gap:7px; min-height:42px; padding:0 22px; border-radius:8px; border:1px solid var(--forest-700); background:var(--forest-700); color:#fff; font:inherit; font-size:14px; font-weight:600; text-decoration:none; cursor:pointer; transition:background .16s, border-color .16s, transform .12s; }
        .err-btn:hover { background:var(--forest-950); border-color:var(--forest-950); color:#fff; }
        .err-btn:active { transform:translateY(1px); }
        .err-btn.ghost { background:#fff; border-color:var(--line); color:var(--ink); }
        .err-btn.ghost:hover { background:#f4f6f3; border-color:#b9c9bf; color:var(--forest-950); }
        .err-brand { margin-top:26px; padding-top:18px; border-top:1px solid var(--line); color:var(--muted); font-size:12px; letter-spacing:.5px; }
        .err-brand strong { color:var(--forest-800); }
        @media (max-width:480px) { .err-box { padding:34px 22px 30px; } .err-code { font-size:48px; } .err-actions { flex-direction:column; } .err-btn { width:100%; } }
        @media (prefers-reduced-motion: reduce) { *, *::before, *::after { animation:none !important; transition:none !important; } }
    </style>
</head>
<body>
    <%-- 错误卡片：图标、状态码、说明文案、操作按钮 --%>
    <div class="err-box">
        <div class="err-mark">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/></svg>
        </div>
        <div class="err-code">4<span>0</span>3</div>
        <div class="err-title">无权限访问</div>
        <div class="err-desc">当前账号没有访问这个页面的权限。<br/>如果确实需要，请联系管理员开通相应角色。</div>
        <div class="err-actions">
            <button class="err-btn ghost" type="button" onclick="history.length>1?history.back():location.href='${pageContext.request.contextPath}/index.jsp'">返回上一页</button>
            <a class="err-btn" href="${pageContext.request.contextPath}/index.jsp">回到首页</a>
        </div>
        <div class="err-brand"><strong>森知</strong> · 野生动植物识别与知识服务平台</div>
    </div>
</body>
</html>
