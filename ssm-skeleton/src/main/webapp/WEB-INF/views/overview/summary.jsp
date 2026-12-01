<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>管理概览 - 森知平台</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .navbar { background:#1e3a5f; }
        .stat-card { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); text-align:center; }
        .stat-card .num { font-size:32px; font-weight:700; color:#1e3a5f; }
        .stat-card .label { font-size:13px; color:#888; margin-top:6px; }
        .chart-box { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .section-title { font-size:16px; font-weight:600; color:#1e3a5f; margin-bottom:16px; padding-bottom:10px; border-bottom:1px solid #eee; }
        .bar-row { display:flex; align-items:center; margin-bottom:10px; font-size:13px; }
        .bar-row .name { width:120px; color:#555; }
        .bar-row .bar { flex:1; height:20px; background:#eef2f7; border-radius:3px; overflow:hidden; margin:0 10px; }
        .bar-row .fill { height:100%; background:linear-gradient(90deg,#2e7d32,#66bb6a); border-radius:3px; transition:width .6s; }
        .bar-row .count { width:40px; text-align:right; color:#333; font-weight:600; }
    </style>
</head>
<body>
    <nav class="navbar navbar-dark">
        <div class="container-fluid">
            <a class="navbar-brand" href="${pageContext.request.contextPath}/index.jsp">🌿 森知平台 - 管理概览</a>
            <div>
                👤 ${sessionScope.LOGIN_USER.realName} (超级管理员)
                <a href="${pageContext.request.contextPath}/api/auth/logout" class="text-white-50 ms-3">退出</a>
            </div>
        </div>
    </nav>

    <div class="container mt-4">
        <!-- 统计卡片 -->
        <div class="row g-3">
            <div class="col-md-2"><div class="stat-card"><div class="num" id="speciesTotal">--</div><div class="label">物种总数</div></div></div>
            <div class="col-md-2"><div class="stat-card"><div class="num" id="animalCount">--</div><div class="label">动物</div></div></div>
            <div class="col-md-2"><div class="stat-card"><div class="num" id="plantCount">--</div><div class="label">植物</div></div></div>
            <div class="col-md-2"><div class="stat-card"><div class="num" id="sampleTotal">--</div><div class="label">样本数</div></div></div>
            <div class="col-md-2"><div class="stat-card"><div class="num" id="observationTotal">--</div><div class="label">观察记录</div></div></div>
            <div class="col-md-2"><div class="stat-card"><div class="num" id="userCount">--</div><div class="label">活跃用户</div></div></div>
        </div>

        <div class="row g-3">
            <div class="col-md-3"><div class="stat-card"><div class="num" id="areaCount">--</div><div class="label">作业区</div></div></div>
            <div class="col-md-3"><div class="stat-card"><div class="num" id="projectCount">--</div><div class="label">调查项目</div></div></div>
            <div class="col-md-3"><div class="stat-card"><div class="num" id="taskTotal">--</div><div class="label">任务总数</div></div></div>
            <div class="col-md-3"><div class="stat-card"><div class="num" id="expertQuestionPending">--</div><div class="label">待分派专家问题</div></div></div>
        </div>

        <!-- 任务状态 -->
        <div class="chart-box">
            <div class="section-title">任务状态分布</div>
            <div id="taskStatus"></div>
        </div>

        <!-- 物种样本 TOP -->
        <div class="chart-box">
            <div class="section-title">物种样本数 TOP 10</div>
            <div id="sampleTop"></div>
        </div>

        <!-- 管理菜单链接 -->
        <div class="chart-box">
            <div class="section-title">快速入口</div>
            <div class="row g-2">
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">👥 用户管理</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">🏢 单位管理</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">📚 物种图鉴</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">📝 社区审核</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">🌿 作业区</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">📋 任务管理</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">🧠 专家工作台</a></div>
                <div class="col-md-3"><a href="#" class="btn btn-outline-primary w-100">🔔 通知中心</a></div>
            </div>
        </div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
// 加载概览
fetch(ctx + '/api/overview/summary').then(r=>r.json()).then(d=>{
    if (d.code !== 0) { alert('需要超级管理员权限'); return; }
    var m = d.data;
    document.getElementById('speciesTotal').textContent = m.speciesTotal || 0;
    document.getElementById('animalCount').textContent   = m.animalCount || 0;
    document.getElementById('plantCount').textContent    = m.plantCount || 0;
    document.getElementById('sampleTotal').textContent  = m.sampleTotal || 0;
    document.getElementById('observationTotal').textContent = m.observationTotal || 0;
    document.getElementById('userCount').textContent    = m.userCount || 0;
    document.getElementById('areaCount').textContent     = m.areaCount || 0;
    document.getElementById('projectCount').textContent = m.projectCount || 0;
    document.getElementById('taskTotal').textContent    = m.taskTotal || 0;
    document.getElementById('expertQuestionPending').textContent = m.expertQuestionPending || 0;
}).catch(e=> document.getElementById('speciesTotal').textContent = '加载失败');

// 任务状态
var statusMap = {DRAFT:'草稿', TO_ACCEPT:'待接收', TO_START:'待开始', IN_PROGRESS:'进行中', TO_ACCEPTANCE:'待验收', NEED_FIX:'待补正', COMPLETED:'已完成', CANCELLED:'已取消'};
fetch(ctx + '/api/overview/task-status').then(r=>r.json()).then(d=>{
    if (d.code !== 0) return;
    var max = Math.max.apply(null, Object.values(d.data));
    var html = '';
    for (var k in d.data) {
        var v = d.data[k];
        var pct = max > 0 ? (v/max*100) : 0;
        html += '<div class="bar-row"><span class="name">' + (statusMap[k]||k) + '</span>'
              + '<div class="bar"><div class="fill" style="width:'+pct+'%"></div></div>'
              + '<span class="count">'+v+'</span></div>';
    }
    document.getElementById('taskStatus').innerHTML = html;
});

// 样本 TOP
fetch(ctx + '/api/overview/sample-top?limit=10').then(r=>r.json()).then(d=>{
    if (d.code !== 0 || !d.data.length) { document.getElementById('sampleTop').innerHTML='<div class="text-muted text-center py-4">暂无数据</div>'; return; }
    var max = d.data[0].sampleCount || 1;
    var html = '';
    d.data.forEach(function(row){
        var pct = max > 0 ? ((row.sampleCount||0)/max*100) : 0;
        html += '<div class="bar-row"><span class="name">'+row.name+'</span>'
              + '<div class="bar"><div class="fill" style="width:'+pct+'%"></div></div>'
              + '<span class="count">'+row.sampleCount+'</span></div>';
    });
    document.getElementById('sampleTop').innerHTML = html;
});
</script>
</body>
</html>
