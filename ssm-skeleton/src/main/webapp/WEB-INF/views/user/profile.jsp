<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>个人中心</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container { padding:24px 30px; }
        .page-title { font-size:20px; color:#1e3a5f; margin-bottom:18px; font-weight:600; }

        /* 顶部信息卡 */
        .profile-header {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
            padding:26px 30px; margin-bottom:20px;
            display:flex; gap:26px; align-items:center;
        }
        .avatar {
            width:90px; height:90px; border-radius:50%;
            background:linear-gradient(135deg,#1e3a5f,#2e7d32);
            color:#fff; font-size:36px; font-weight:700;
            display:flex; align-items:center; justify-content:center;
            flex-shrink:0;
        }
        .profile-info { flex:1; }
        .profile-info .name-row {
            display:flex; align-items:center; gap:12px; margin-bottom:8px;
        }
        .profile-info .display-name { font-size:22px; font-weight:600; color:#1e3a5f; }
        .profile-info .username { font-size:13px; color:#999; }
        .profile-info .role-tag {
            background:#e8f5e9; color:#2e7d32; padding:2px 10px;
            border-radius:12px; font-size:12px;
        }
        .profile-info .meta-row {
            display:flex; flex-wrap:wrap; gap:20px; margin-top:8px;
            font-size:13px; color:#666;
        }
        .profile-info .meta-row span b { color:#333; margin-right:4px; font-weight:normal; }

        /* Tab */
        .tab-panel {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
        }
        .tabs {
            display:flex; border-bottom:1px solid #eee;
        }
        .tabs button {
            padding:14px 28px; border:none; background:none; cursor:pointer;
            font-size:14px; color:#666; border-bottom:2px solid transparent;
            transition:color .2s, border-color .2s;
        }
        .tabs button:hover { color:#2e7d32; }
        .tabs button.active { color:#2e7d32; border-bottom-color:#2e7d32; font-weight:600; }

        .tab-content { padding:26px 30px; }
        .tab-pane { display:none; }
        .tab-pane.active { display:block; }

        /* 表单 */
        .form-group { margin-bottom:18px; max-width:480px; }
        .form-group label {
            display:block; color:#333; font-size:14px; margin-bottom:6px; font-weight:500;
        }
        .form-group label .required { color:#d32f2f; margin-left:2px; }
        .form-group input, .form-group textarea {
            width:100%; padding:10px 12px; border:1px solid #ddd; border-radius:6px;
            font-size:14px; outline:none; transition:border .2s; font-family:inherit;
        }
        .form-group textarea { resize:vertical; min-height:80px; }
        .form-group input:focus, .form-group textarea:focus { border-color:#2e7d32; }
        .form-group input[readonly] { background:#f5f5f5; color:#888; }

        .btn-group { display:flex; gap:12px; margin-top:10px; }
        .btn {
            padding:10px 24px; border:none; border-radius:6px; cursor:pointer;
            font-size:14px; font-weight:500; transition:background .2s;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#1b5e20; }
        .btn-primary:disabled { background:#a5d6a7; cursor:not-allowed; }
        .btn-default { background:#f5f5f5; color:#666; }
        .btn-default:hover { background:#e8e8e8; }

        .tips { font-size:12px; color:#999; margin-top:4px; }

        .toast {
            position:fixed; top:60px; left:50%; transform:translateX(-50%);
            background:#323232; color:#fff; padding:10px 24px; border-radius:6px;
            font-size:14px; z-index:9999; opacity:0; transition:opacity .3s;
        }
        .toast.show { opacity:1; }
        .toast.error { background:#d32f2f; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">👤 个人中心</a>
        </div>
        <div>
            <% Object u = session.getAttribute("LOGIN_USER"); %>
            <% if (u != null) { %>
                👤 ${sessionScope.LOGIN_USER.realName}
                <a href="${pageContext.request.contextPath}/api/auth/logout" style="margin-left:12px">退出</a>
            <% } else { %>
                <a href="${pageContext.request.contextPath}/page/login">登录</a>
            <% } %>
        </div>
    </header>

    <div class="container">
        <div class="page-title">👤 个人中心</div>

        <!-- 顶部信息卡 -->
        <div class="profile-header" id="profileHeader">
            <div class="avatar" id="avatar">U</div>
            <div class="profile-info">
                <div class="name-row">
                    <span class="display-name" id="displayName">加载中...</span>
                    <span class="username" id="username">-</span>
                    <span class="role-tag" id="roleTag">-</span>
                </div>
                <div class="meta-row">
                    <span>📧 <b>邮箱：</b><span id="email">-</span></span>
                    <span>📱 <b>手机：</b><span id="phone">-</span></span>
                    <span>📅 <b>注册：</b><span id="createTime">-</span></span>
                </div>
            </div>
        </div>

        <!-- Tab -->
        <div class="tab-panel">
            <div class="tabs">
                <button class="active" onclick="switchTab('profile')">📋 基本资料</button>
                <button onclick="switchTab('password')">🔒 修改密码</button>
            </div>

            <div class="tab-content">
                <!-- 基本资料 -->
                <div class="tab-pane active" id="pane-profile">
                    <div class="form-group">
                        <label>用户名</label>
                        <input id="f-username" readonly/>
                        <div class="tips">用户名不可修改</div>
                    </div>
                    <div class="form-group">
                        <label>昵称 / 真实姓名<span class="required">*</span></label>
                        <input id="f-realName" placeholder="请输入昵称或真实姓名"/>
                    </div>
                    <div class="form-group">
                        <label>邮箱</label>
                        <input id="f-email" type="email" placeholder="请输入邮箱"/>
                    </div>
                    <div class="form-group">
                        <label>手机号</label>
                        <input id="f-phone" placeholder="请输入手机号"/>
                    </div>
                    <div class="form-group">
                        <label>个人简介</label>
                        <textarea id="f-bio" placeholder="介绍一下你自己吧..."></textarea>
                    </div>
                    <div class="btn-group">
                        <button class="btn btn-primary" onclick="saveProfile()">保存修改</button>
                        <button class="btn btn-default" onclick="loadMe()">重置</button>
                    </div>
                </div>

                <!-- 修改密码 -->
                <div class="tab-pane" id="pane-password">
                    <div class="form-group">
                        <label>旧密码<span class="required">*</span></label>
                        <input id="p-old" type="password" placeholder="请输入当前密码"/>
                    </div>
                    <div class="form-group">
                        <label>新密码<span class="required">*</span></label>
                    <input id="p-new" type="password" placeholder="至少 8 位，包含字母和数字"/>
                    </div>
                    <div class="form-group">
                        <label>确认新密码<span class="required">*</span></label>
                        <input id="p-confirm" type="password" placeholder="请再次输入新密码"/>
                    </div>
                    <div class="btn-group">
                        <button class="btn btn-primary" onclick="changePwd()">保存新密码</button>
                        <button class="btn btn-default" onclick="clearPwd()">清空</button>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <div class="toast" id="toast"></div>

<script>
var ctx = '${pageContext.request.contextPath}';

function showToast(msg, isError) {
    var t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    setTimeout(function(){ t.className = 'toast'; }, 2200);
}

function switchTab(name) {
    document.querySelectorAll('.tabs button').forEach(function(b){
        b.classList.toggle('active', (name === 'profile' && b.textContent.indexOf('基本资料') >= 0)
                                   || (name === 'password' && b.textContent.indexOf('修改密码') >= 0));
    });
    document.getElementById('pane-profile').classList.toggle('active', name === 'profile');
    document.getElementById('pane-password').classList.toggle('active', name === 'password');
}

function loadMe() {
    fetch(ctx + '/api/auth/me')
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0 && d.data) {
                var u = d.data;
                // 顶部头像 + 信息
                var dn = u.realName || u.nickname || u.username || '用户';
                document.getElementById('avatar').textContent = dn.charAt(0).toUpperCase();
                document.getElementById('displayName').textContent = dn;
                document.getElementById('username').textContent = '@' + (u.username || '');
                var roleNames = { SUPER_ADMIN:'超级管理员', ADMIN:'系统管理员', EXPERT:'专家', ORG_MGR:'单位管理者', WORKER:'作业人员', USER:'注册用户' };
                document.getElementById('roleTag').textContent = (u.roles || []).map(function(r){ return roleNames[r] || r; }).join(' / ') || '注册用户';
                document.getElementById('email').textContent = u.email || '未设置';
                document.getElementById('phone').textContent = u.phone || '未设置';
                document.getElementById('createTime').textContent = (u.createdAt || '-').toString().replace('T',' ').slice(0,16);

                // 表单
                document.getElementById('f-username').value = u.username || '';
                document.getElementById('f-realName').value = u.realName || u.nickname || '';
                document.getElementById('f-email').value = u.email || '';
                document.getElementById('f-phone').value = u.phone || '';
                document.getElementById('f-bio').value = u.bio || '';
            } else {
                showToast(d.msg || '加载用户信息失败', true);
            }
        })
        .catch(function(e){ showToast('网络错误：' + e.message, true); });
}

function saveProfile() {
    var realName = document.getElementById('f-realName').value.trim();
    var email = document.getElementById('f-email').value.trim();
    var phone = document.getElementById('f-phone').value.trim();
    var bio = document.getElementById('f-bio').value.trim();

    if (!realName) { showToast('请填写昵称/真实姓名', true); return; }

    var params = 'realName=' + encodeURIComponent(realName)
        + '&email=' + encodeURIComponent(email)
        + '&phone=' + encodeURIComponent(phone)
        + '&bio=' + encodeURIComponent(bio);

    fetch(ctx + '/api/auth/update-profile', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: params
    })
    .then(function(r){ return r.json(); })
    .then(function(d){
        if (d.code === 0) {
            showToast('✅ 资料保存成功');
            loadMe(); // 刷新顶部
        } else {
            showToast(d.msg || '保存失败', true);
        }
    })
    .catch(function(e){ showToast('网络错误', true); });
}

function changePwd() {
    var oldP = document.getElementById('p-old').value;
    var newP = document.getElementById('p-new').value;
    var confirmP = document.getElementById('p-confirm').value;

    if (!oldP) { showToast('请输入旧密码', true); return; }
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,128}$/.test(newP)) { showToast('新密码至少 8 位，且包含字母和数字', true); return; }
    if (newP !== confirmP) { showToast('两次输入的新密码不一致', true); return; }

    fetch(ctx + '/api/auth/change-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: 'oldPassword=' + encodeURIComponent(oldP) + '&newPassword=' + encodeURIComponent(newP)
    })
    .then(function(r){ return r.json(); })
    .then(function(d){
        if (d.code === 0) {
            showToast('✅ 密码修改成功，请重新登录');
            setTimeout(function(){
                if (window.Senzhi) Senzhi.logout(); else window.location.href = ctx + '/page/login';
            }, 1500);
        } else {
            showToast(d.msg || '修改失败', true);
        }
    })
    .catch(function(e){ showToast('网络错误', true); });
}

function clearPwd() {
    document.getElementById('p-old').value = '';
    document.getElementById('p-new').value = '';
    document.getElementById('p-confirm').value = '';
}

loadMe();
</script>
</body>
</html>
