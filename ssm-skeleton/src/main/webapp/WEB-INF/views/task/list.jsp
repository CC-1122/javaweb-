<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>野外任务</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container-main { background:#fff; border-radius:10px; padding:24px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }

        /* Tab 切换 */
        .tab-bar { display:flex; border-bottom:2px solid #eef2f6; margin-bottom:20px; }
        .tab-bar .tab {
            padding:10px 20px; cursor:pointer; font-size:14px; color:#666;
            border-bottom:2px solid transparent; margin-bottom:-2px; transition:all .15s;
        }
        .tab-bar .tab.active {
            color:#2e7d32; border-bottom-color:#2e7d32; font-weight:600;
        }
        .tab-bar .tab:hover { color:#1e3a5f; }

        /* 任务卡片网格 */
        .task-grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(320px,1fr)); gap:16px; }
        .t-card {
            background:#fff; border:1px solid #e4e4e4; border-radius:10px; padding:18px;
            cursor:pointer; transition:all .15s; display:flex; flex-direction:column;
        }
        .t-card:hover {
            border-color:#2e7d32; box-shadow:0 4px 14px rgba(46,125,50,.12);
            transform:translateY(-2px);
        }
        .t-card .t-head { display:flex; justify-content:space-between; align-items:flex-start; }
        .t-card .t-title { font-size:15px; font-weight:600; color:#1e3a5f; line-height:1.4; flex:1; margin-right:8px; }
        .t-card .t-status { font-size:11px; padding:3px 10px; border-radius:12px; white-space:nowrap; font-weight:500; }
        .status-TODO { background:#e2e3e5; color:#383d41; }
        .status-IN_PROGRESS { background:#cce5ff; color:#004085; }
        .status-DONE { background:#d4edda; color:#155724; }
        .status-CANCELLED { background:#f8d7da; color:#721c24; }

        .t-card .t-desc { font-size:12px; color:#888; margin-top:8px; line-height:1.5;
            display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
        .t-card .t-info {
            font-size:12px; color:#555; margin-top:12px; padding-top:12px;
            border-top:1px dashed #eef2f6; display:flex; flex-wrap:wrap; gap:6px 14px;
        }
        .t-card .t-info span { white-space:nowrap; }
        .t-card .t-footer {
            font-size:12px; color:#999; margin-top:10px; padding-top:10px;
            border-top:1px solid #f2f4f6; display:flex; justify-content:space-between;
        }
        .t-card .people { background:#f0f7ff; color:#1e3a5f; padding:2px 8px; border-radius:10px; font-size:11px; }

        .pager { margin-top:24px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .empty { text-align:center; color:#999; padding:60px 20px; }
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

<div class="container" style="max-width:1100px;margin:20px auto;padding:0 16px;">
    <div class="container-main">
        <div class="tab-bar">
            <div class="tab active" data-tab="all" onclick="switchTab('all')">🌍 全部任务</div>
            <div class="tab" data-tab="my" onclick="switchTab('my')">👤 我参与的</div>
        </div>

        <div id="gridBox"><div class="empty">加载中...</div></div>
        <div class="pager" id="pager"></div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 9;
var CURRENT_TAB = 'all';

function switchTab(tab) {
    CURRENT_TAB = tab;
    PAGE = 1;
    document.querySelectorAll('.tab-bar .tab').forEach(function(t){
        t.classList.toggle('active', t.getAttribute('data-tab') === tab);
    });
    loadList();
}

function loadList() {
    var api = CURRENT_TAB === 'my' ? '/api/task/my' : '/api/task/list';
    fetch(ctx + api + '?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { document.getElementById('gridBox').innerHTML = '<div class="empty">加载失败: '+(d.msg||'')+'</div>'; return; }
            renderList(d.data);
        });
}

function renderList(data) {
    var list = (data && data.list) || [];
    var box = document.getElementById('gridBox');
    if (!list.length) {
        box.innerHTML = '<div class="empty">💭 ' +
            (CURRENT_TAB==='my' ? '你还没有参与任何任务' : '暂无野外任务') +
        '</div>';
        document.getElementById('pager').textContent = '';
        return;
    }

    box.innerHTML = '<div class="task-grid">' + list.map(function(t){
        var statusLabel = { TODO:'待开始', IN_PROGRESS:'进行中', DONE:'已完成', CANCELLED:'已取消' }[t.status] || t.status || 'TODO';
        var statusClass = 'status-' + (t.status || 'TODO');
        return '<div class="t-card" onclick="goDetail('+(t.taskId||t.id)+')">' +
            '<div class="t-head">' +
                '<div class="t-title">' + (t.title || '（无标题）') + '</div>' +
                '<span class="t-status ' + statusClass + '">' + statusLabel + '</span>' +
            '</div>' +
            '<div class="t-desc">' + (t.description || '（无描述）') + '</div>' +
            '<div class="t-info">' +
                '<span>📍 ' + (t.areaName || t.area || '—') + '</span>' +
                '<span>👷 ' + (t.leaderName || t.leader || '—') + '</span>' +
            '</div>' +
            '<div class="t-footer">' +
                '<span>📅 ' + (t.startDate||t.startTime||'—') + ' ~ ' + (t.endDate||t.endTime||'—') + '</span>' +
                '<span class="people">👥 ' + (t.participantCount != null ? t.participantCount : (t.memberCount != null ? t.memberCount : 0)) + ' 人</span>' +
            '</div>' +
        '</div>';
    }).join('') + '</div>';
    renderPager(data);
}

function renderPager(data) {
    var p = document.getElementById('pager');
    var total = data.total || 0;
    var pages = data.pages || Math.ceil(total / PAGESIZE) || 1;
    if (pages <= 1) { p.textContent = '共 ' + total + ' 条'; return; }
    var h = '共 ' + total + ' 条  ';
    h += '<button '+(PAGE<=1?'disabled':'')+' onclick="PAGE='+(PAGE-1)+';loadList()">上一页</button>';
    for (var i=1;i<=pages;i++)
        h += '<button class="'+(i===PAGE?'active':'')+'" onclick="PAGE='+i+';loadList()">'+i+'</button>';
    h += '<button '+(PAGE>=pages?'disabled':'')+' onclick="PAGE='+(PAGE+1)+';loadList()">下一页</button>';
    p.innerHTML = h;
}

function goDetail(id) {
    location.href = ctx + '/page/task/detail?taskId=' + id;
}

loadList();
</script>
</body>
</html>
