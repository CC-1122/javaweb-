<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：注册页
    路由：GET /page/register（PageController.register）
    数据：无服务端数据，纯表单页
    交互：提交 #registerForm → POST /api/auth/register，成功后自动登录并跳首页
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>注册 - 森知平台</title>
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
<%-- 注册页主体：左侧品牌介绍 + 右侧注册表单 --%>
<main class="auth-page" id="mainContent">
    <section class="auth-visual" aria-label="平台介绍">
        <a class="auth-brand" href="${pageContext.request.contextPath}/index.jsp"><span class="brand-mark"><i data-lucide="sprout"></i></span>森知平台</a>
        <div class="auth-message"><h1>记录所见，<br/>让知识持续生长。</h1><p>注册账号后，可管理个人识别、收藏、观察、社区分享与专家提问。</p></div>
        <div class="auth-points"><div class="auth-point"><i data-lucide="notebook-pen"></i><strong>个人观察</strong><small>数据独立归属</small></div><div class="auth-point"><i data-lucide="bookmark"></i><strong>物种收藏</strong><small>随时继续查阅</small></div><div class="auth-point"><i data-lucide="users"></i><strong>交流求证</strong><small>社区与专家协作</small></div></div>
    </section>
    <section class="auth-form-side">
        <%-- 注册表单：账号、姓名、邮箱、密码、确认密码 --%>
        <form class="auth-form" id="registerForm">
            <a class="auth-back" href="${pageContext.request.contextPath}/page/login"><i data-lucide="arrow-left"></i>返回登录</a>
            <h2>创建账号</h2><p class="auth-intro">公开注册仅获得普通用户权限</p>
            <div class="field"><label for="username">账号</label><input id="username" required minlength="3" maxlength="32" pattern="[A-Za-z0-9_]+" autocomplete="username" placeholder="3-32 位字母、数字或下划线"/></div>
            <div class="field"><label for="realName">姓名</label><input id="realName" required maxlength="40" autocomplete="name" placeholder="用于页面显示"/></div>
            <div class="field"><label for="email">注册邮箱</label><input id="email" required type="email" maxlength="120" autocomplete="email" placeholder="用于找回密码"/></div>
            <div class="field"><label for="password">密码</label><span class="pw-field"><input id="password" required minlength="8" maxlength="128" type="password" autocomplete="new-password" placeholder="至少 8 位，包含字母和数字"/><button class="pw-toggle" type="button" aria-label="显示密码" aria-pressed="false" aria-controls="password" title="显示密码"><i data-lucide="eye" class="pw-icon-show"></i><i data-lucide="eye-off" class="pw-icon-hide"></i></button></span></div>
            <div class="field"><label for="password2">确认密码</label><span class="pw-field"><input id="password2" required type="password" maxlength="128" autocomplete="new-password" placeholder="再次输入密码"/><button class="pw-toggle" type="button" aria-label="显示密码" aria-pressed="false" aria-controls="password2" title="显示密码"><i data-lucide="eye" class="pw-icon-show"></i><i data-lucide="eye-off" class="pw-icon-hide"></i></button></span></div>
            <div class="field-error" id="error" role="alert"></div>
            <button class="btn-app" id="registerButton" type="submit"><i data-lucide="user-plus"></i><span>注册并登录</span></button>
            <div class="auth-links"><span>已有账号？</span><a href="${pageContext.request.contextPath}/page/login">直接登录</a></div>
        </form>
    </section>
</main>
<div id="appToast" class="app-toast" role="status" aria-live="polite"></div>
<%-- 内联脚本：前端校验 + 调用 /api/auth/register --%>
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
    document.getElementById('registerForm').addEventListener('submit', function (event) {
        event.preventDefault();
        var data = { username: username.value.trim(), realName: realName.value.trim(), email: email.value.trim(), password: password.value };
        var error = document.getElementById('error'), button = document.getElementById('registerButton');
        error.textContent = '';
        if (!/^[A-Za-z0-9_]{3,32}$/.test(data.username)) { error.textContent = '账号格式不正确'; return; }
        if (!/^(?=.*[A-Za-z])(?=.*\d).{8,128}$/.test(data.password)) { error.textContent = '密码至少 8 位，且包含字母和数字'; return; }
        if (data.password !== password2.value) { error.textContent = '两次输入的密码不一致'; return; }
        button.disabled = true;
        Senzhi.api('/api/auth/register', { method: 'POST', data: data }).then(function () {
            Senzhi.toast('注册成功，已自动登录'); location.replace((window.APP_CONTEXT || '') + '/index.jsp');
        }).catch(function (e) { error.textContent = e.message; button.disabled = false; });
    });
});
</script>
</body>
</html>
