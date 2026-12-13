<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：登录页
    路由：GET /page/login（PageController.login，兼容 /page/login.jsp）
    数据：无服务端数据；只读 URL 参数 returnUrl 用于登录后回跳
    交互：提交 #loginForm → POST /api/auth/login → 管理员跳 /page/overview/report，其余跳 returnUrl 或 /index.jsp
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>登录 - 森知平台</title>
    <%-- 内联样式：密码明文切换按钮 --%>
    <style>
        .pw-field { position: relative; display: block; }
        .pw-field input { padding-right: 44px; }
        .pw-toggle { position: absolute; top: 50%; right: 6px; display: inline-flex; align-items: center; justify-content: center; width: 32px; height: 32px; padding: 0; border: 0; border-radius: 6px; background: transparent; color: var(--muted); cursor: pointer; transform: translateY(-50%); }
        .pw-toggle:hover { background: var(--forest-50); color: var(--forest-700); }
        .pw-toggle svg { width: 18px; height: 18px; }
        .pw-toggle .pw-icon-hide { display: none; }
        .pw-toggle.is-visible .pw-icon-show { display: none; }
        .pw-toggle.is-visible .pw-icon-hide { display: block; }
    </style>
</head>
<body>
<%-- 登录页主体：左侧品牌介绍 + 右侧表单 --%>
<main class="auth-page" id="mainContent">
    <section class="auth-visual" aria-label="平台介绍">
        <a class="auth-brand" href="${pageContext.request.contextPath}/index.jsp"><span class="brand-mark"><i data-lucide="sprout"></i></span>森知平台</a>
        <div class="auth-message"><h1>走近自然，<br/>留下可靠的观察。</h1><p>从影像和声音开始，连接物种档案、专家复核与野外调查协作。</p></div>
        <div class="auth-points">
            <div class="auth-point"><i data-lucide="scan-search"></i><strong>多模态识别</strong><small>图像与声音记录</small></div>
            <div class="auth-point"><i data-lucide="badge-check"></i><strong>专家复核</strong><small>结论独立留痕</small></div>
            <div class="auth-point"><i data-lucide="map-pinned"></i><strong>规范采集</strong><small>任务与位置关联</small></div>
        </div>
    </section>
    <section class="auth-form-side">
        <%-- 登录表单：账号、密码（可切换明文）、错误提示、演示账号 --%>
        <form class="auth-form" id="loginForm">
            <a class="auth-back" href="${pageContext.request.contextPath}/index.jsp"><i data-lucide="arrow-left"></i>返回首页</a>
            <h2>登录森知</h2><p class="auth-intro">使用你的平台账号继续</p>
            <div class="field"><label for="username">账号</label><input id="username" name="username" type="text" maxlength="32" autocomplete="username" required autofocus placeholder="请输入账号"/></div>
            <div class="field"><label for="password">密码</label><span class="pw-field"><input id="password" name="password" type="password" maxlength="128" autocomplete="current-password" required placeholder="请输入密码"/><button class="pw-toggle" type="button" aria-label="显示密码" aria-pressed="false" aria-controls="password" title="显示密码"><i data-lucide="eye" class="pw-icon-show"></i><i data-lucide="eye-off" class="pw-icon-hide"></i></button></span></div>
            <div class="field-error" id="error" role="alert"></div>
            <button class="btn-app" id="loginButton" type="submit"><i data-lucide="log-in"></i><span>登录</span></button>
            <div class="auth-links"><a href="${pageContext.request.contextPath}/page/register">注册新账号</a><a href="${pageContext.request.contextPath}/page/forgot">忘记密码</a></div>
            <details class="demo-accounts"><summary>课程演示账号</summary><p>超级管理员：superadmin / 123456<br/>系统管理员：admin / 123456<br/>专家：expert1 / 123456<br/>注册用户：user1 / 123456</p></details>
        </form>
    </section>
</main>
<div id="appToast" class="app-toast" role="status" aria-live="polite"></div>
<%-- 内联脚本：密码显示切换 + 调用 /api/auth/login 完成登录 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var toggles = document.querySelectorAll('.pw-toggle');
    for (var i = 0; i < toggles.length; i++) {
        (function (toggle) {
            toggle.addEventListener('click', function () {
                var input = toggle.parentNode.querySelector('input');
                if (!input) { return; }
                var show = input.type === 'password';
                input.type = show ? 'text' : 'password';
                toggle.className = show ? 'pw-toggle is-visible' : 'pw-toggle';
                toggle.setAttribute('aria-label', show ? '隐藏密码' : '显示密码');
                toggle.setAttribute('aria-pressed', show ? 'true' : 'false');
                toggle.setAttribute('title', show ? '隐藏密码' : '显示密码');
            });
        })(toggles[i]);
    }
    var form = document.getElementById('loginForm');
    form.addEventListener('submit', function (event) {
        event.preventDefault();
        var button = document.getElementById('loginButton'), error = document.getElementById('error');
        error.textContent = '';
        var username = document.getElementById('username').value.trim();
        var password = document.getElementById('password').value;
        if (!username || !password) { error.textContent = '请输入账号和密码'; return; }
        button.disabled = true; button.querySelector('span').textContent = '正在登录...';
        Senzhi.api('/api/auth/login', { method: 'POST', data: { username: username, password: password } })
            .then(function (user) {
                var returnUrl = new URLSearchParams(location.search).get('returnUrl');
                var isAdmin = (user.roles || []).some(function (r) { return r === 'ADMIN' || r === 'SUPER_ADMIN'; });
                var target = returnUrl && returnUrl.charAt(0) === '/' && returnUrl.charAt(1) !== '/' ? returnUrl : '/index.jsp';
                if (isAdmin && !returnUrl) target = '/page/overview/report';
                location.replace((window.APP_CONTEXT || '') + target);
            })
            .catch(function (e) { error.textContent = e.message; button.disabled = false; button.querySelector('span').textContent = '登录'; });
    });
});
</script>
</body>
</html>
