<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <title>森知野生动植物识别与知识服务平台 - 登录</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body {
            min-height:100vh;
            display:flex; justify-content:center; align-items:center;
            background:linear-gradient(135deg,#1e3a5f 0%,#2e7d32 100%);
            font-family:'Microsoft YaHei',sans-serif;
        }
        .login-box {
            background:#fff; padding:40px 50px; border-radius:12px;
            box-shadow:0 20px 60px rgba(0,0,0,.3); width:400px;
        }
        h1 { text-align:center; color:#1e3a5f; font-size:22px; margin-bottom:8px; }
        .sub { text-align:center; color:#666; font-size:13px; margin-bottom:30px; }
        .field { margin-bottom:18px; }
        .field label { display:block; color:#333; font-size:14px; margin-bottom:6px; }
        .field input {
            width:100%; padding:10px 12px; border:1px solid #ddd; border-radius:6px;
            font-size:14px; outline:none; transition:border .2s;
        }
        .field input:focus { border-color:#2e7d32; }
        .btn {
            width:100%; padding:12px; border:none; border-radius:6px;
            background:#2e7d32; color:#fff; font-size:15px; font-weight:600;
            cursor:pointer; transition:background .2s;
        }
        .btn:hover { background:#1b5e20; }
        .err { color:#d32f2f; font-size:13px; margin-bottom:14px; min-height:20px; text-align:center; }
        .demo {
            margin-top:22px; padding:12px; background:#f5f5f5; border-radius:6px;
            font-size:12px; color:#666; line-height:1.8;
        }
        .demo b { color:#1e3a5f; }
    </style>
</head>
<body>
    <div class="login-box">
        <h1>🌿 森知平台</h1>
        <p class="sub">野生动植物识别与知识服务</p>

        <div class="field">
            <label>账号</label>
            <input id="username" type="text" placeholder="请输入账号" autocomplete="off"/>
        </div>
        <div class="field">
            <label>密码</label>
            <input id="password" type="password" placeholder="请输入密码"/>
        </div>
        <div class="err" id="err"></div>
        <button class="btn" onclick="doLogin()">登 录</button>

        <div class="demo">
            <b>演示账号</b><br/>
            superadmin / 123456 — 超级管理员<br/>
            admin / 123456 — 系统管理员<br/>
            expert1 / 123456 — 专家<br/>
            user1 / 123456 — 注册用户
        </div>
    </div>

    <script>
        // Session 里已有用户说明已登录，跳首页
        var loginUser = '${sessionScope.LOGIN_USER}';
        if (loginUser && loginUser !== '') { window.location.href = '${pageContext.request.contextPath}/index.jsp'; }

        document.getElementById('password').addEventListener('keydown', function(e){
            if (e.key === 'Enter') doLogin();
        });

        function doLogin() {
            var u = document.getElementById('username').value.trim();
            var p = document.getElementById('password').value;
            var err = document.getElementById('err');
            err.textContent = '';
            if (!u || !p) { err.textContent = '请输入账号和密码'; return; }

            fetch('${pageContext.request.contextPath}/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: 'username=' + encodeURIComponent(u) + '&password=' + encodeURIComponent(p)
            })
            .then(r => r.json())
            .then(d => {
                if (d.code === 0) {
                    var roles = (d.data && d.data.roles) || [];
                    var next = '${pageContext.request.contextPath}/index.jsp';
                    for (var i = 0; i < roles.length; i++) {
                        if (roles[i] === 'SUPER_ADMIN') {
                            next = '${pageContext.request.contextPath}/page/overview';
                        }
                    }
                    window.location.href = next;
                } else {
                    err.textContent = d.msg;
                }
            })
            .catch(e => err.textContent = '网络错误: ' + e.message);
        }
    </script>
</body>
</html>
