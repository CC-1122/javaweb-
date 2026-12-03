<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ page import="com.senzhi.entity.SysUser, com.senzhi.entity.SysRole" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <title>森知平台</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:"PingFang SC","Microsoft YaHei",Arial,sans-serif; background:#fff; color:#171a20; }
        a { color:inherit; text-decoration:none; }
        header {
            position:fixed; inset:0 0 auto 0; z-index:20; height:56px;
            display:flex; align-items:center; justify-content:space-between; padding:0 28px;
            background:rgba(255,255,255,.86); backdrop-filter:blur(10px);
        }
        .logo { font-weight:600; letter-spacing:2px; font-size:18px; }
        .menu, .user { display:flex; gap:18px; align-items:center; font-size:14px; font-weight:500; }
        .account { display:flex; color:#171a20; }
        .account-name { color:#171a20; font-size:14px; font-weight:500; }
        .hero, .module { position:relative; overflow:hidden; }
        .hero { height:72vh; min-height:460px; background:#222; color:#fff; }
        .module { height:460px; width:min(1040px, calc(100% - 160px)); margin:16px auto 0; background:#f4f4f4; }
        .track { display:flex; height:100%; transition:transform .45s ease; }
        .slide { min-width:100%; height:100%; position:relative; display:flex; flex-direction:column; align-items:center; justify-content:center; text-align:center; }
        .hero .slide {
            background:linear-gradient(180deg, rgba(0,0,0,.28), rgba(0,0,0,.08) 42%, rgba(0,0,0,.38)),
                       repeating-linear-gradient(135deg, #2a2a2a 0 12px, #1c1c1c 12px 24px);
        }
        .module .slide { background:repeating-linear-gradient(135deg, #f7f7f7 0 12px, #ececec 12px 24px); }
        .ph {
            position:absolute; top:72px; left:18px; z-index:1; padding:4px 10px;
            letter-spacing:2px; font-size:13px; color:#fff; background:rgba(0,0,0,.35); pointer-events:none;
        }
        .module .ph { top:18px; }
        .module .ph { color:#171a20; background:rgba(255,255,255,.72); }
        .copy { position:relative; z-index:1; }
        .hero h1 { font-size:56px; font-weight:500; letter-spacing:6px; }
        .hero p { margin-top:10px; font-size:16px; }
        .module h2 { font-size:34px; font-weight:500; }
        .module .icon { font-size:28px; margin-bottom:8px; }
        .module p { margin-top:8px; color:#393c41; }
        .go {
            position:relative; z-index:1; margin-top:22px; min-width:180px; height:40px; padding:0 18px;
            display:inline-flex; align-items:center; justify-content:center; background:#171a20; color:#fff; border-radius:4px; font-size:14px;
        }
        .arrow {
            position:absolute; top:50%; transform:translateY(-50%); z-index:2; width:40px; height:40px;
            border:none; border-radius:50%; background:rgba(255,255,255,.85); cursor:pointer; font-size:20px;
        }
        .prev { left:16px; } .next { right:16px; }
        .dots { position:absolute; bottom:16px; left:0; right:0; display:flex; justify-content:center; gap:8px; z-index:2; }
        .dots button { width:8px; height:8px; border-radius:50%; border:none; background:rgba(255,255,255,.55); cursor:pointer; }
        .module .dots button { background:rgba(23,26,32,.25); }
        .dots button.on { background:#fff; }
        .module .dots button.on { background:#171a20; }
        .band { padding:64px 8vw; }
        .band h2 { font-size:28px; font-weight:500; margin-bottom:6px; }
        .lead { color:#5c5e62; margin-bottom:18px; }
        .banner { height:140px; margin-bottom:18px; display:flex; align-items:center; justify-content:center; background:#e8e8e8; letter-spacing:3px; font-size:20px; }
        .feed-list { display:grid; grid-template-columns:repeat(3,1fr); gap:14px; }
        .feed-item { display:block; background:#f4f4f4; padding:18px; min-height:110px; }
        .feed-item strong { display:block; font-weight:500; margin-bottom:8px; }
        .feed-item span { color:#5c5e62; font-size:14px; }
        footer { padding:28px; text-align:center; color:#5c5e62; font-size:12px; }
        footer a { margin:0 10px; }
        @media (max-width:900px) {
            .menu { display:none; }
            .hero { height:62vh; } .hero h1 { font-size:40px; }
            .module { width:calc(100% - 32px); height:460px; }
            .feed-list { grid-template-columns:1fr; }
        }
    </style>
</head>
<body>
<%
    SysUser _loginUser = (SysUser) session.getAttribute("LOGIN_USER");
    boolean _isLogin = _loginUser != null;
    boolean _isAdmin = false;
    if (_isLogin && _loginUser.getRoles() != null) {
        for (SysRole r : _loginUser.getRoles()) {
            String code = r.getRoleCode();
            if ("ADMIN".equals(code) || "SUPER_ADMIN".equals(code)) { _isAdmin = true; }
        }
    }
    pageContext.setAttribute("_isLogin", _isLogin);
    pageContext.setAttribute("_isAdmin", _isAdmin);
%>
<header>
    <a class="logo" href="${pageContext.request.contextPath}/index.jsp">森知</a>
    <nav class="menu">
        <a href="${pageContext.request.contextPath}/page/identify/upload">识图</a>
        <a href="${pageContext.request.contextPath}/page/identify/upload?type=voice">知音</a>
        <a href="${pageContext.request.contextPath}/page/species/list">知识</a>
        <a href="${pageContext.request.contextPath}/page/expert/question">知道</a>
        <a href="${pageContext.request.contextPath}/page/community/list">社区</a>
        <a href="${pageContext.request.contextPath}/page/expert/workbench">专家</a>
        <a href="${pageContext.request.contextPath}/page/task/list">野外</a>
        <c:if test="${_isAdmin}"><a href="${pageContext.request.contextPath}/page/overview">概览</a></c:if>
    </nav>
    <div class="user">
        <c:if test="${_isLogin}"><a class="account-name" href="${pageContext.request.contextPath}/page/user/profile">${sessionScope.LOGIN_USER.realName}</a></c:if>
        <a class="account" href="${pageContext.request.contextPath}${_isLogin ? '/page/user/profile' : '/page/login'}" aria-label="个人中心">
            <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true"><path fill="currentColor" d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9m0-7.5c1.654 0 3 1.346 3 3s-1.346 3-3 3-3-1.346-3-3 1.346-3 3-3m7.97 14.617C19.315 15.81 16.037 13.5 12 13.5s-7.313 2.31-7.97 5.617c-.09.45.029.915.325 1.277a1.66 1.66 0 0 0 1.29.606h12.71c.503 0 .973-.22 1.29-.606.296-.362.416-.827.326-1.277Zm-1.615.383H5.645q-.09 0-.145-.09C5.922 17.286 8.137 15 12 15s6.078 2.286 6.485 4.441a.17.17 0 0 1-.13.059"/></svg>
        </a>
    </div>
</header>

<section class="hero" id="nameShow">
    <div class="track" id="nameTrack">
        <div class="slide"><div class="ph">图片1</div><div class="copy"><h1>森知</h1><p>野生动植物识别与知识服务平台</p></div></div>
        <div class="slide"><div class="ph">图片2</div><div class="copy"><h1>森知</h1><p>探索自然，记录生命</p></div></div>
        <div class="slide"><div class="ph">图片3</div><div class="copy"><h1>森知</h1><p>让每一次观察都被珍藏</p></div></div>
    </div>
    <button class="arrow prev" onclick="move('name',-1)">‹</button>
    <button class="arrow next" onclick="move('name',1)">›</button>
    <div class="dots" id="nameDots"></div>
</section>

<section class="module" id="modShow">
    <div class="track" id="modTrack"></div>
    <button class="arrow prev" onclick="move('mod',-1)">‹</button>
    <button class="arrow next" onclick="move('mod',1)">›</button>
    <div class="dots" id="modDots"></div>
</section>

<section class="band">
    <h2>推荐物种</h2>
    <p class="lead">来自物种库</p>
    <div class="banner">图片11</div>
    <div class="feed-list" id="speciesBox"><div class="feed-item">加载中...</div></div>
</section>
<section class="band">
    <h2>已发布科普</h2>
    <p class="lead">审核通过后对游客可见</p>
    <div class="banner">图片12</div>
    <div class="feed-list" id="scienceBox"><div class="feed-item">加载中...</div></div>
</section>
<section class="band">
    <h2>社区动态</h2>
    <p class="lead">公开帖子</p>
    <div class="banner">图片13</div>
    <div class="feed-list" id="communityBox"><div class="feed-item">加载中...</div></div>
</section>
<footer>森知 · 野生动植物识别与知识服务</footer>
<script src="${pageContext.request.contextPath}/js/senzhi-escape.js"></script>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var mods = [
        {icon:'📷', title:'识图', desc:'上传图片智能识别动植物物种', href:'/page/identify/upload', ph:'图片4'},
        {icon:'🎵', title:'知音', desc:'鸟类叫声智能辨识与声纹分析', href:'/page/identify/upload?type=voice', ph:'图片5'},
        {icon:'📚', title:'知识', desc:'完整物种图鉴与生物分类树', href:'/page/species/list', ph:'图片6'},
        {icon:'💡', title:'知道', desc:'自然知识智能问答与专家答疑', href:'/page/expert/question', ph:'图片7'},
        {icon:'🌐', title:'社区', desc:'观鸟爱好者交流与观察记录分享', href:'/page/community/list', ph:'图片8'},
        {icon:'🧠', title:'专家', desc:'专家工作台与在线鉴定服务', href:'/page/expert/workbench', ph:'图片9'},
        {icon:'🏕️', title:'野外', desc:'野外调查任务与样点管理', href:'/page/task/list', ph:'图片10'}
    ];
    document.getElementById('modTrack').innerHTML = mods.map(function(m){
        return '<div class="slide"><div class="ph">' + m.ph + '</div><div class="copy"><div class="icon">' + m.icon + '</div><h2>'
            + m.title + '</h2><p>' + m.desc + '</p></div><a class="go" href="' + ctx + m.href + '">进入</a></div>';
    }).join('');
    var state = { name:0, mod:0 };
    var count = { name:3, mod:mods.length };
    function dots(id, n, key) {
        var box = document.getElementById(id);
        var html = '';
        for (var i=0;i<n;i++) html += '<button class="'+(i===state[key]?'on':'')+'" onclick="go(\''+key+'\','+i+')"></button>';
        box.innerHTML = html;
    }
    function paint(key) {
        document.getElementById(key+'Track').style.transform = 'translateX(' + (-state[key]*100) + '%)';
        dots(key+'Dots', count[key], key);
    }
    function go(key, i) { state[key] = (i + count[key]) % count[key]; paint(key); }
    function move(key, step) { go(key, state[key] + step); }
    paint('name'); paint('mod');
    setInterval(function(){ move('name', 1); }, 5000);

    function fill(id, html) { document.getElementById(id).innerHTML = html; }
    function speciesCard(s) {
        return '<a class="feed-item" href="'+ctx+'/page/species/detail?speciesId='+s.speciesId+'"><strong>'+esc(s.cnName)+'</strong><span>'+esc(s.latinName||s.description||'')+'</span></a>';
    }
    function postCard(p) {
        return '<a class="feed-item" href="'+ctx+'/page/community/detail?postId='+p.postId+'"><strong>'+esc(p.title)+'</strong><span>'+esc((p.content||'').slice(0,80))+'</span></a>';
    }
    fetch(ctx+'/api/home/feed').then(function(r){return r.json();}).then(function(d){
        if (d.code!==0) { fill('speciesBox','<div class="feed-item">暂时无法读取首页数据</div>'); return; }
        var species=(d.data&&d.data.species)||[], science=(d.data&&d.data.science)||[], community=(d.data&&d.data.community)||[];
        fill('speciesBox', species.length?species.map(speciesCard).join(''):'<div class="feed-item">暂无推荐物种</div>');
        fill('scienceBox', science.length?science.map(postCard).join(''):'<div class="feed-item">暂无已发布科普</div>');
        fill('communityBox', community.length?community.map(postCard).join(''):'<div class="feed-item">暂无社区动态</div>');
    }).catch(function(){ fill('speciesBox','<div class="feed-item">暂时无法读取首页数据</div>'); });
</script>
</body>
</html>
