<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <title>登录 - 森知</title>
    <script>
        (function () {
            var ua = navigator.userAgent || '';
            if (/Android|iPhone|iPod|iPad|Mobile|\bwv\b/i.test(ua)) {
                document.documentElement.className += ' phone';
            }
        })();
    </script>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        html, body { height:100%; }
        body { min-height:100vh; display:flex; overflow:hidden; font-family:"PingFang SC","Microsoft YaHei",Arial,sans-serif; color:#171a20; background:#000; }
        .story {
            position:relative; flex:1 1 100%; background:#000; color:#fff; min-height:100vh;
            padding:48px 96px 64px; display:flex; flex-direction:column; align-items:center; justify-content:center; text-align:center;
            transition:flex-basis .6s ease, padding .6s ease;
        }
        body.open .story { flex-basis:50%; align-items:flex-start; justify-content:flex-start; text-align:left; padding:36px 56px 28px; }
        .back { color:#fff; text-decoration:none; font-size:22px; width:32px; align-self:flex-start; display:none; }
        body.open .back { display:block; }
        .brand { font-size:64px; font-weight:800; letter-spacing:-1px; margin:0 0 28px; }
        body.open .brand { margin:28px 0 36px; }
        .story h2 { font-size:22px; font-weight:700; margin-bottom:28px; }
        .grid { display:grid; grid-template-columns:1fr 1fr; gap:28px 48px; max-width:760px; }
        .item { display:flex; flex-direction:column; align-items:center; gap:10px; }
        body.open .item { flex-direction:row; align-items:flex-start; text-align:left; }
        body.open .item:nth-child(n+3) { margin-top:148px; }
        .item svg { flex:none; margin-top:2px; }
        .item strong { display:block; font-size:16px; margin-bottom:6px; }
        .item p { font-size:13px; line-height:1.55; color:#d0d0d0; }
        .copy {
            position:absolute; left:0; right:0; bottom:22px; margin:0;
            font-size:12px; color:#9a9a9a; text-align:center;
        }
        body.open .copy { left:56px; right:auto; bottom:22px; text-align:left; }
        .slide-hint {
            position:fixed; right:18px; top:50%; transform:translateY(-50%);
            width:56px; height:88px; border:none; background:transparent; color:#fff;
            font-size:48px; line-height:1; cursor:pointer; z-index:8;
        }
        body.open .slide-hint { display:none; }
        .up-hint { display:none; }
        .stage { flex:0 0 0; min-width:0; overflow:hidden; display:flex; align-items:center; justify-content:center; background:#f3f3f3; transition:flex-basis .6s ease; }
        body.open .stage { flex:1 1 50%; padding:32px 16px; }
        .card { width:380px; background:#fff; box-shadow:0 16px 50px rgba(0,0,0,.18); }
        .card-head { background:#000; color:#fff; text-align:center; padding:28px 16px 22px; font-size:42px; font-weight:800; letter-spacing:-1px; }
        .tabs { display:flex; border-bottom:1px solid #e6e6e6; }
        .tabs button { flex:1; height:48px; border:none; background:#fff; cursor:pointer; font-size:15px; color:#666; }
        .tabs button.on { color:#111; font-weight:700; box-shadow:inset 0 -2px 0 #111; }
        .card-body { padding:22px 28px 8px; }
        .guest, .googleish { width:100%; height:44px; border:1px solid #ddd; background:#fff; cursor:pointer; font-size:14px; display:flex; align-items:center; justify-content:center; gap:8px; }
        .or { text-align:center; color:#888; font-size:13px; margin:14px 0; }
        .field { display:flex; align-items:center; gap:8px; border-bottom:1px solid #e5e5e5; margin-bottom:8px; padding:8px 0; }
        .field input { flex:1; border:none; outline:none; font-size:14px; background:transparent; }
        .err { min-height:22px; color:#d32f2f; font-size:13px; margin:8px 0; }
        .ok { min-height:22px; color:#1b7f3a; font-size:13px; margin:8px 0; }
        .forget { display:block; text-align:center; color:#555; font-size:13px; margin:8px 0 16px; cursor:pointer; background:none; border:none; width:100%; }
        .go { width:100%; height:64px; border:none; background:#000; color:#fff; font-size:16px; cursor:pointer; }
        .go:hover { background:#222; }
        .demo { padding:0 28px 16px; color:#888; font-size:12px; line-height:1.7; }
        @media (max-width:900px) {
            .story, body.open .story { padding:28px 24px; }
            .brand, body.open .brand { font-size:42px; }
            .grid { grid-template-columns:1fr; }
            body.open { flex-direction:column; overflow:auto; }
            body.open .story, body.open .stage { flex:none; width:100%; min-height:auto; }
        }
        html.phone body,
        html.phone body.open {
            display:block; overflow:hidden; height:100%; min-height:100%;
        }
        html.phone .story,
        html.phone body.open .story {
            width:100%; height:100%; min-height:100%; flex:none;
            align-items:center; justify-content:center; text-align:center;
            padding:28px 24px 108px;
        }
        html.phone .brand,
        html.phone body.open .brand { font-size:48px; margin:0 0 16px; }
        html.phone .grid { grid-template-columns:1fr; gap:16px 0; max-width:420px; }
        html.phone .item,
        html.phone body.open .item {
            flex-direction:column; align-items:center; text-align:center; margin-top:0;
        }
        html.phone .back { display:none; }
        html.phone .slide-hint { display:none; }
        html.phone .copy,
        html.phone body.open .copy {
            left:0; right:0; bottom:78px; text-align:center;
        }
        html.phone .up-hint {
            display:flex; align-items:center; justify-content:center;
            position:fixed; left:50%; bottom:22px; transform:translateX(-50%);
            width:64px; height:44px; border:none; background:transparent; color:#fff;
            cursor:pointer; z-index:8;
            animation:nudge 1.4s ease-in-out infinite;
        }
        html.phone body.open .up-hint { display:none; }
        @keyframes nudge {
            0%, 100% { transform:translateX(-50%) translateY(0); }
            50% { transform:translateX(-50%) translateY(-8px); }
        }
        html.phone .stage,
        html.phone body.open .stage {
            position:fixed; left:0; right:0; top:0; width:100%; height:100%;
            flex:none; padding:0; background:#fff; overflow:auto; z-index:7;
            transform:translateY(100%); transition:transform .5s ease;
        }
        html.phone body.open .stage { transform:translateY(0); }
        html.phone .card { width:100%; max-width:480px; min-height:100%; box-shadow:none; }
    </style>
</head>
<body>
    <section class="story">
        <a class="back" href="${pageContext.request.contextPath}/index.jsp" aria-label="返回">‹</a>
        <div class="brand">森知</div>
        <h2>加入我们</h2>
        <div class="grid">
            <div class="item">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M8 13l2.5-2.5L14 14l2-2 3 3"/></svg>
                <div><strong>识图与知音</strong><p>上传图片识别动植物，或上传鸟鸣做声纹比对。</p></div>
            </div>
            <div class="item">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6"><path d="M8 20h8M12 4v4M7 8h10l-1 8H8L7 8z"/></svg>
                <div><strong>每日自然</strong><p>阅读已发布科普，浏览公开图鉴，保持观察的习惯。</p></div>
            </div>
            <div class="item">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6"><path d="M4 6h16v10H7l-3 3V6z"/></svg>
                <div><strong>让观察被听见</strong><p>不要只记录给自己。把发现发到社区，和同好讨论。</p></div>
            </div>
            <div class="item">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6"><circle cx="12" cy="8" r="3"/><path d="M5 19c1.2-3 3.6-4.5 7-4.5S17.8 16 19 19"/></svg>
                <div><strong>参与与连接</strong><p>向专家提问，查看已公开的鉴定与答复。</p></div>
            </div>
        </div>
        <div class="copy">森知 · 野生动植物识别与知识服务</div>
    </section>
    <button class="slide-hint" type="button" onclick="document.body.classList.add('open')" aria-label="打开登录">&lt;</button>
    <button class="up-hint" type="button" onclick="document.body.classList.add('open')" aria-label="向上打开登录">
        <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.8" aria-hidden="true"><path d="M6 14l6-6 6 6"/></svg>
    </button>
    <section class="stage">
        <div class="card">
            <div class="card-head">森知</div>
            <div class="tabs">
                <button id="tabLogin" class="on" type="button" onclick="showPane('login')">登录</button>
                <button id="tabReg" type="button" onclick="showPane('reg')">注册</button>
            </div>
            <div class="card-body" id="paneLogin">
                <button class="guest" type="button" onclick="location.href='${pageContext.request.contextPath}/index.jsp'">以游客身份访问</button>
                <div class="or">或</div>
                <div class="field"><span>账号</span><input id="username" placeholder="请输入账号" autocomplete="username"/></div>
                <div class="field"><span>密码</span><input id="password" type="password" placeholder="您的密码" autocomplete="current-password"/></div>
                <div class="err" id="loginErr"></div>
                <button class="forget" type="button" onclick="showPane('reset')">不记得密码了？</button>
            </div>
            <div class="card-body" id="paneReg" style="display:none">
                <div class="field"><span>用户名/账号</span><input id="regUser" placeholder="登录账号" autocomplete="username"/></div>
                <div class="field"><span>邮箱</span><input id="regEmail" placeholder="用于找回密码" autocomplete="email"/></div>
                <div class="field"><span>密码</span><input id="regPwd" type="password" placeholder="至少 6 位" autocomplete="new-password"/></div>
                <div class="field"><span>请再输入一次密码</span><input id="regPwd2" type="password" placeholder="再输入一次密码" autocomplete="new-password"/></div>
                <div class="err" id="regErr"></div>
                <div class="ok" id="regOk"></div>
            </div>
            <div class="card-body" id="paneReset" style="display:none">
                <p style="font-size:13px;color:#666;margin-bottom:10px">回答注册时留下的邮箱。核对通过后才能设置新密码，原密码不会被改动。</p>
                <div class="field"><span>账号</span><input id="resetUser" placeholder="登录账号"/></div>
                <div class="field"><span>邮箱</span><input id="resetEmail" placeholder="注册邮箱"/></div>
                <div class="field"><span>新密码</span><input id="resetPwd" type="password" placeholder="至少 6 位"/></div>
                <div class="err" id="resetErr"></div>
                <div class="ok" id="resetOk"></div>
                <button class="forget" type="button" onclick="showPane('login')">返回登录</button>
            </div>
            <button class="go" id="goBtn" type="button" onclick="submitPane()">登录 ›</button>
            <div class="demo">已有演示账号仍使用原来的密码：superadmin、admin、expert1、orgmgr_a、worker_a1、user1，密码都是 123456。</div>
        </div>
    </section>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var pane = 'login';
    var loginUser = '${sessionScope.LOGIN_USER}';
    if (loginUser && loginUser !== '') location.href = ctx + '/index.jsp';

    function showPane(name) {
        pane = name;
        document.getElementById('paneLogin').style.display = name === 'login' ? 'block' : 'none';
        document.getElementById('paneReg').style.display = name === 'reg' ? 'block' : 'none';
        document.getElementById('paneReset').style.display = name === 'reset' ? 'block' : 'none';
        document.getElementById('tabLogin').className = name === 'login' ? 'on' : '';
        document.getElementById('tabReg').className = name === 'reg' ? 'on' : '';
        document.getElementById('goBtn').textContent = name === 'reg' ? '注册 ›' : (name === 'reset' ? '重置密码 ›' : '登录 ›');
    }
    document.getElementById('password').addEventListener('keydown', function(e){ if (e.key === 'Enter') submitPane(); });

    if (document.documentElement.className.indexOf('phone') !== -1) {
        var startY = 0;
        var story = document.querySelector('.story');
        var stage = document.querySelector('.stage');
        story.addEventListener('touchstart', function(e){ startY = e.touches[0].clientY; }, {passive:true});
        story.addEventListener('touchend', function(e){
            if (startY - e.changedTouches[0].clientY > 48) document.body.classList.add('open');
        }, {passive:true});
        stage.addEventListener('touchstart', function(e){ startY = e.touches[0].clientY; }, {passive:true});
        stage.addEventListener('touchend', function(e){
            var tag = e.target && e.target.tagName;
            if (tag === 'INPUT' || tag === 'TEXTAREA') return;
            if (e.changedTouches[0].clientY - startY > 72 && stage.scrollTop <= 0) document.body.classList.remove('open');
        }, {passive:true});
    }

    function post(url, body) {
        return fetch(ctx + url, { method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded'}, body: body }).then(function(r){ return r.json(); });
    }
    function submitPane() {
        if (pane === 'reg') return doRegister();
        if (pane === 'reset') return doReset();
        doLogin();
    }
    function doLogin() {
        var err = document.getElementById('loginErr');
        var u = document.getElementById('username').value.trim();
        var p = document.getElementById('password').value;
        err.textContent = '';
        if (!u || !p) { err.textContent = '请输入账号和密码'; return; }
        post('/api/auth/login', 'username=' + encodeURIComponent(u) + '&password=' + encodeURIComponent(p)).then(function(d){
            if (d.code === 0) {
                var roles = (d.data && d.data.roles) || [];
                var next = ctx + '/index.jsp';
                for (var i = 0; i < roles.length; i++) {
                    if (roles[i] === 'SUPER_ADMIN') next = ctx + '/page/overview';
                }
                location.href = next;
            } else err.textContent = d.msg || '登录失败';
        }).catch(function(){ err.textContent = '网络错误'; });
    }
    function doRegister() {
        var err = document.getElementById('regErr');
        var ok = document.getElementById('regOk');
        err.textContent = ''; ok.textContent = '';
        var username = document.getElementById('regUser').value.trim();
        var email = document.getElementById('regEmail').value.trim();
        var pwd = document.getElementById('regPwd').value;
        var pwd2 = document.getElementById('regPwd2').value;
        if (!username || !email || !pwd || !pwd2) { err.textContent = '请填写用户名、邮箱和密码'; return; }
        if (pwd !== pwd2) { err.textContent = '密码输入不一致'; return; }
        var body = 'username=' + encodeURIComponent(username)
            + '&password=' + encodeURIComponent(pwd)
            + '&email=' + encodeURIComponent(email);
        post('/api/auth/register', body).then(function(d){
            if (d.code === 0) location.href = ctx + '/index.jsp';
            else err.textContent = d.msg || '注册失败';
        }).catch(function(){ err.textContent = '网络错误'; });
    }
    function doReset() {
        var err = document.getElementById('resetErr');
        var ok = document.getElementById('resetOk');
        err.textContent = ''; ok.textContent = '';
        var body = 'username=' + encodeURIComponent(document.getElementById('resetUser').value.trim())
            + '&email=' + encodeURIComponent(document.getElementById('resetEmail').value.trim())
            + '&newPassword=' + encodeURIComponent(document.getElementById('resetPwd').value);
        post('/api/auth/reset-password', body).then(function(d){
            if (d.code === 0) { ok.textContent = '密码已更新，请用新密码登录'; showPane('login'); }
            else err.textContent = d.msg || '重置失败';
        }).catch(function(){ err.textContent = '网络错误'; });
    }
</script>
</body>
</html>
