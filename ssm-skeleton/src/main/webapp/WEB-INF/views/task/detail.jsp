<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>任务详情</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container-main { background:#fff; border-radius:10px; padding:28px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .back-btn { display:inline-flex; align-items:center; color:#1e3a5f; text-decoration:none; font-size:13px; margin-bottom:16px; }
        .back-btn:hover { color:#2e7d32; }

        .status-badge { font-size:12px; padding:4px 12px; border-radius:14px; font-weight:500; }
        .status-TODO { background:#e2e3e5; color:#383d41; }
        .status-IN_PROGRESS { background:#cce5ff; color:#004085; }
        .status-DONE { background:#d4edda; color:#155724; }
        .status-CANCELLED { background:#f8d7da; color:#721c24; }

        .detail-grid {
            display:grid; grid-template-columns:1fr 1fr; gap:14px 24px;
            background:#f8fafb; border-radius:8px; padding:18px 22px; margin-bottom:20px;
        }
        .detail-grid .field { font-size:13px; color:#555; }
        .detail-grid .field .label { color:#888; font-size:12px; margin-bottom:4px; display:block; }
        .detail-grid .field .value { font-weight:500; color:#1e3a5f; }
        .full-width { grid-column:1/-1; }

        .section-title {
            font-size:15px; font-weight:600; color:#1e3a5f; margin:24px 0 14px;
            padding-bottom:8px; border-bottom:1px solid #eef2f6;
        }
        .desc-block {
            background:#fff; border:1px solid #eef2f6; border-radius:8px;
            padding:16px 20px; line-height:1.8; color:#444; font-size:14px;
            white-space:pre-wrap; word-break:break-word;
        }

        /* 参与人员 */
        .member-list { display:flex; flex-wrap:wrap; gap:10px; }
        .member-chip {
            background:#f0f7ff; color:#1e3a5f; border:1px solid #cce0f5;
            padding:6px 14px; border-radius:16px; font-size:13px;
        }
        .member-chip.leader { background:#e8f5e9; border-color:#a5d6a7; color:#2e7d32; }

        /* 观察列表 */
        .observe-item {
            border:1px solid #e8ecf0; border-radius:8px; padding:16px 18px;
            margin-bottom:12px; background:#fff;
        }
        .observe-head {
            display:flex; align-items:center; gap:10px; margin-bottom:8px;
            font-size:12px; color:#666;
        }
        .observe-head .observer { font-weight:600; color:#1e3a5f; }
        .observe-head .coord { background:#f0f7ff; padding:2px 8px; border-radius:8px; color:#0d6efd; font-size:11px; }
        .observe-head .time { margin-left:auto; color:#999; }
        .observe-body { font-size:14px; color:#333; line-height:1.7; }
        .observe-body .species-tag {
            display:inline-block; background:#e8f5e9; color:#2e7d32;
            padding:2px 10px; border-radius:10px; font-size:12px; font-weight:500; margin-right:8px;
        }

        /* 提交观察表单 */
        .observe-form {
            background:#f6fbf6; border:1px solid #d4e6d4; border-radius:8px; padding:20px;
        }
        .empty { text-align:center; color:#999; padding:50px 20px; font-size:13px; }
        .section-meta { font-size:12px; color:#888; margin-left:8px; font-weight:400; }
    </style>
</head>
<body>
<header>
    <div>
        <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
        <a style="font-weight:700;color:#a5d6a7">📋 野外任务</a>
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

<div class="container" style="max-width:960px;margin:20px auto;padding:0 16px;">
    <a class="back-btn" onclick="history.back()" href="javascript:void(0)">← 返回任务列表</a>

    <div class="container-main">
        <div id="taskBox"><div class="empty">加载中...</div></div>

        <!-- 参与人员 -->
        <div id="memberArea"></div>

        <!-- 观察列表 -->
        <div id="observeArea"></div>

        <!-- 提交观察表单 -->
        <div id="submitArea"></div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var params = new URLSearchParams(location.search);
var taskId = params.get('taskId');
var isLoggedIn = <%= session.getAttribute("LOGIN_USER") != null %>;

if (!taskId) {
    document.getElementById('taskBox').innerHTML = '<div class="empty">缺少 taskId 参数</div>';
} else {
    loadTask();
}

function loadTask() {
    fetch(ctx + '/api/task/' + taskId)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { document.getElementById('taskBox').innerHTML = '<div class="empty">加载失败: '+(d.msg||'')+'</div>'; return; }
            var t = d.data || {};
            renderTask(t);
            renderMembers(t.members || t.participants || []);
            renderObservations(t.observations || t.observes || t.observeList || []);
            renderSubmitForm(t);
        });
}

function renderTask(t) {
    var statusLabel = { TODO:'待开始', IN_PROGRESS:'进行中', DONE:'已完成', CANCELLED:'已取消' }[t.status] || t.status || 'TODO';
    var statusClass = 'status-' + (t.status || 'TODO');
    document.getElementById('taskBox').innerHTML =
        '<h3 style="color:#1e3a5f;margin-bottom:16px;">' + (t.title || '（无标题）') +
            '<span class="status-badge ' + statusClass + '" style="margin-left:12px;">' + statusLabel + '</span>' +
        '</h3>' +
        '<div class="detail-grid">' +
            '<div class="field"><span class="label">📍 所属作业区</span><span class="value">' + (t.areaName || t.area || '—') + '</span></div>' +
            '<div class="field"><span class="label">👷 任务负责人</span><span class="value">' + (t.leaderName || t.leader || '—') + '</span></div>' +
            '<div class="field"><span class="label">📅 开始日期</span><span class="value">' + (t.startDate || t.startTime || '—') + '</span></div>' +
            '<div class="field"><span class="label">📅 结束日期</span><span class="value">' + (t.endDate || t.endTime || '—') + '</span></div>' +
            '<div class="field"><span class="label">🏢 组织</span><span class="value">' + (t.orgName || t.organization || '—') + '</span></div>' +
            '<div class="field"><span class="label">👥 参与人数</span><span class="value">' + (t.participantCount != null ? t.participantCount : '—') + ' 人</span></div>' +
        '</div>' +
        '<div class="section-title">📝 任务描述</div>' +
        '<div class="desc-block">' + (t.description || '（无描述）') + '</div>';
}

function renderMembers(members) {
    var area = document.getElementById('memberArea');
    if (!members || !members.length) return;

    var html = '<div class="section-title">👥 参与人员 <span class="section-meta">('+members.length+')</span></div>';
    html += '<div class="member-list">';
    members.forEach(function(m){
        var name = m.realName || m.name || m.userName || '—';
        var isLeader = m.isLeader === true || m.role === 'LEADER';
        html += '<span class="member-chip ' + (isLeader ? 'leader' : '') + '">' +
            (isLeader ? '👷 ' : '👤 ') + name + (m.role ? ' <small style="color:#999">('+m.role+')</small>' : '') +
        '</span>';
    });
    html += '</div>';
    area.innerHTML = html;
}

function renderObservations(list) {
    var area = document.getElementById('observeArea');
    var html = '<div class="section-title">🔍 已提交观察 <span class="section-meta">('+list.length+')</span></div>';
    if (!list.length) {
        html += '<div class="empty">暂无观察记录</div>';
        area.innerHTML = html; return;
    }
    html += list.map(function(o){
        return '<div class="observe-item">' +
            '<div class="observe-head">' +
                '<span class="observer">👤 ' + (o.observerName || o.userName || o.realName || '—') + '</span>' +
                (o.lng != null && o.lat != null ? '<span class="coord">📍 ' + Number(o.lng).toFixed(5) + ', ' + Number(o.lat).toFixed(5) + '</span>' : '') +
                '<span class="time">🕐 ' + (o.createdAt || o.createTime || '—') + '</span>' +
            '</div>' +
            '<div class="observe-body">' +
                (o.speciesName ? '<span class="species-tag">🌿 ' + o.speciesName + '</span>' : '') +
                (o.content || o.remark || o.description || '') +
            '</div>' +
        '</div>';
    }).join('');
    area.innerHTML = html;
}

function renderSubmitForm(t) {
    var area = document.getElementById('submitArea');
    if (!isLoggedIn) {
        area.innerHTML = '<div class="section-title">➕ 提交观察</div>' +
            '<div class="empty">🔒 登录后才能提交观察 <a href="'+ctx+'/page/login">去登录</a></div>';
        return;
    }
    if (t.status === 'DONE' || t.status === 'CANCELLED') {
        area.innerHTML = '<div class="section-title">➕ 提交观察</div>' +
            '<div class="empty">当前任务已结束，无法提交观察</div>';
        return;
    }
    area.innerHTML =
        '<div class="section-title">➕ 提交观察</div>' +
        '<div class="observe-form">' +
            '<div class="row g-3">' +
                '<div class="col-md-6">' +
                    '<label class="form-label">经度 (Lng)</label>' +
                    '<input type="number" step="0.000001" class="form-control" id="f_lng" placeholder="例: 116.397428"/>' +
                '</div>' +
                '<div class="col-md-6">' +
                    '<label class="form-label">纬度 (Lat)</label>' +
                    '<input type="number" step="0.000001" class="form-control" id="f_lat" placeholder="例: 39.90923"/>' +
                '</div>' +
                '<div class="col-md-12">' +
                    '<label class="form-label">观察物种</label>' +
                    '<input type="text" class="form-control" id="f_species" placeholder="物种中文名或学名"/>' +
                '</div>' +
                '<div class="col-12">' +
                    '<label class="form-label">备注内容</label>' +
                    '<textarea class="form-control" id="f_content" rows="3" placeholder="描述你的观察，例如数量、生境、行为..."></textarea>' +
                '</div>' +
                '<div class="col-12 text-end">' +
                    '<button class="btn btn-sm btn-outline-secondary" onclick="useGps()">📍 使用当前GPS（模拟）</button>' +
                    '<button class="btn btn-sm btn-success ms-2" onclick="submitObserve()">提交观察</button>' +
                '</div>' +
            '</div>' +
        '</div>';
}

function useGps() {
    // 课程设计简化版：模拟定位
    var lng = (110 + Math.random() * 20).toFixed(6);
    var lat = (25 + Math.random() * 15).toFixed(6);
    document.getElementById('f_lng').value = lng;
    document.getElementById('f_lat').value = lat;
}

function submitObserve() {
    var lng = document.getElementById('f_lng').value.trim();
    var lat = document.getElementById('f_lat').value.trim();
    var species = document.getElementById('f_species').value.trim();
    var content = document.getElementById('f_content').value.trim();

    if (!lng || !lat) { alert('请填写经纬度（或点击"使用当前GPS"）'); return; }
    if (!content) { alert('请填写备注内容'); return; }

    var body = new URLSearchParams();
    body.set('lng', lng);
    body.set('lat', lat);
    if (species) body.set('speciesName', species);
    body.set('content', content);

    fetch(ctx + '/api/task/' + taskId + '/observe', {
        method:'POST',
        headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body: body.toString()
    }).then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg || '提交失败'); return; }
        alert('观察提交成功！');
        loadTask();
    });
}
</script>
</body>
</html>
