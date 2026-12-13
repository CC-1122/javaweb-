<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：找回 / 重置密码页
    路由：GET /page/forgot（PageController.forgot）
    数据：无服务端数据
    交互：提交 #forgotForm → POST /api/auth/forgot-password（账号 + 注册邮箱核验）
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>找回密码 - 森知平台</title>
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
<%-- 重置密码页主体：左侧说明 + 右侧表单 --%>
<main class="auth-page" id="mainContent">
    <section class="auth-visual" aria-label="平台介绍">
        <a class="auth-brand" href="${pageContext.request.contextPath}/index.jsp"><span class="brand-mark"><i data-lucide="sprout"></i></span>森知平台</a>
        <div class="auth-message"><h1>验证身份，<br/>恢复你的观察档案。</h1><p>输入账号及注册邮箱。连续失败会受到频率限制，新密码仍以不可逆摘要保存。</p></div>
    </section>
    <section class="auth-form-side">
        <%-- 重置表单：账号、邮箱、新密码、确认新密码 --%>
        <form class="auth-form" id="forgotForm">
            <a class="auth-back" href="${pageContext.request.contextPath}/page/login"><i data-lucide="arrow-left"></i>返回登录</a>
            <h2>重置密码</h2><p class="auth-intro">通过账号和注册邮箱核验身份</p>
            <div class="field"><label for="username">账号</label><input id="username" required autocomplete="username" placeholder="请输入账号"/></div>
            <div class="field"><label for="email">注册邮箱</label><input id="email" required type="email" autocomplete="email" placeholder="请输入注册时填写的邮箱"/></div>
            <div class="field"><label for="password">新密码</label><span class="pw-field"><input id="password" required minlength="8" type="password" autocomplete="new-password" placeholder="至少 8 位，包含字母和数字"/><button class="pw-toggle" type="button" aria-label="显示密码" aria-pressed="false" aria-controls="password" title="显示密码"><i data-lucide="eye" class="pw-icon-show"></i><i data-lucide="eye-off" class="pw-icon-hide"></i></button></span></div>
            <div class="field"><label for="password2">确认新密码</label><span class="pw-field"><input id="password2" required type="password" autocomplete="new-password"/><button class="pw-toggle" type="button" aria-label="显示密码" aria-pressed="false" aria-controls="password2" title="显示密码"><i data-lucide="eye" class="pw-icon-show"></i><i data-lucide="eye-off" class="pw-icon-hide"></i></button></span></div>
            <div class="field-error" id="error" role="alert"></div>
            <button class="btn-app" id="resetButton" type="submit"><i data-lucide="key-round"></i><span>重置密码</span></button>
            <div class="auth-links"><span>无法通过邮箱验证？</span><span>请联系系统管理员</span></div>
        </form>
    </section>
</main>
<div id="appToast" class="app-toast" role="status" aria-live="polite"></div>
<%-- 内联脚本：前端校验 + 调用 /api/auth/forgot-password --%>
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
    document.getElementById('forgotForm').addEventListener('submit', function (event) {
        event.preventDefault();
        var error = document.getElementById('error'), button = document.getElementById('resetButton');
        error.textContent = '';
        if (!/^(?=.*[A-Za-z])(?=.*\d).{8,128}$/.test(password.value)) { error.textContent = '密码至少 8 位，且包含字母和数字'; return; }
        if (password.value !== password2.value) { error.textContent = '两次输入的密码不一致'; return; }
        button.disabled = true;
        Senzhi.api('/api/auth/forgot-password', { method: 'POST', data: { username: username.value.trim(), email: email.value.trim(), newPassword: password.value } })
            .then(function () { Senzhi.toast('密码已重置，请使用新密码登录'); setTimeout(function(){ location.replace((window.APP_CONTEXT || '') + '/page/login'); }, 700); })
            .catch(function (e) { error.textContent = e.message; button.disabled = false; });
    });
});
</script>
</body>
</html>
