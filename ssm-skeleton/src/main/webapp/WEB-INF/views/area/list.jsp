<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>作业区管理</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container-main { background:#fff; border-radius:10px; padding:24px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .table thead th { background:#f0f4f8; color:#1e3a5f; font-weight:600; font-size:13px; }
        .table tbody td { font-size:13px; vertical-align:middle; }
        .table tbody tr { cursor:pointer; transition:background .1s; }
        .table tbody tr:hover { background:#f6fbf6; }
        .table tbody tr.expanded { background:#e8f5e9; }

        /* 展开详情 */
        .detail-row td { padding:0 !important; border:none !important; background:transparent; }
        .detail-panel {
            background:#fafcfb; border:1px solid #d4e6d4; border-radius:0 0 8px 8px;
            border-top:none; padding:20px 24px; margin:-1px 0 10px;
        }
        .detail-grid {
            display:grid; grid-template-columns:repeat(auto-fit,minmax(180px,1fr));
            gap:10px 24px; margin-bottom:14px;
        }
        .detail-grid .field .label { color:#888; font-size:11px; margin-bottom:2px; }
        .detail-grid .field .value { color:#1e3a5f; font-weight:500; font-size:13px; }
        .section-sub {
            font-size:13px; font-weight:600; color:#2e7d32;
            padding-bottom:6px; border-bottom:1px dashed #d4e6d4; margin:14px 0 10px;
        }

        /* 样点小表 */
        .point-item {
            display:flex; justify-content:space-between; align-items:center;
            background:#fff; border:1px solid #eef2f6; border-radius:6px;
            padding:10px 14px; margin-bottom:8px; font-size:12px;
        }
        .point-item .p-name { font-weight:600; color:#1e3a5f; }
        .point-item .p-meta { color:#888; }
        .point-item .p-meta span { margin-left:12px; }

        .area-name-cell .area-name { font-weight:600; color:#1e3a5f; }
        .area-name-cell .area-code { font-size:11px; color:#999; margin-left:6px; }
        .coord-cell { font-size:11px; color:#555; font-family:Consolas,monospace; }
        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .empty { text-align:center; color:#999; padding:50px 20px; }
        .toggle-icon { transition:transform .2s; display:inline-block; font-size:10px; color:#2e7d32; }
        .toggle-icon.open { transform:rotate(90deg); }
    </style>
</head>
<body>
<header>
    <div>
        <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
        <a style="font-weight:700;color:#a5d6a7">🏢 作业区</a>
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
        <h4 style="color:#1e3a5f;margin-bottom:16px;">🏢 作业区管理</h4>

        <table class="table table-hover align-middle">
            <thead>
                <tr>
                    <th width="30"></th>
                    <th>作业区名称</th>
                    <th>所属组织</th>
                    <th>面积 (km²)</th>
                    <th>中心经度</th>
                    <th>中心纬度</th>
                    <th>负责人</th>
                    <th>样点数</th>
                </tr>
            </thead>
            <tbody id="tbody">
                <tr><td colspan="8" class="text-center text-muted py-4">加载中...</td></tr>
            </tbody>
        </table>

        <div class="pager" id="pager"></div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;
var EXPANDED_ID = null;
var EXPANDED_DETAIL = null;

function loadList() {
    fetch(ctx + '/api/area/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { document.getElementById('tbody').innerHTML = '<tr><td colspan="8" class="text-center text-muted py-4">加载失败: '+(d.msg||'')+'</td></tr>'; return; }
            renderList(d.data);
        });
}

function renderList(data) {
    var list = (data && data.list) || [];
    var tb = document.getElementById('tbody');
    if (!list.length) { tb.innerHTML = '<tr><td colspan="8" class="empty">暂无作业区数据</td></tr>'; document.getElementById('pager').textContent=''; return; }

    var rows = list.map(function(a){
        var isExpanded = EXPANDED_ID === (a.areaId || a.id);
        var row = '<tr class="'+(isExpanded?'expanded':'')+'" onclick="toggleRow('+(a.areaId||a.id)+', this)">' +
            '<td><span class="toggle-icon '+(isExpanded?'open':'')+'" id="ti_'+(a.areaId||a.id)+'">▶</span></td>' +
            '<td class="area-name-cell"><span class="area-name">' + (a.name || '—') + '</span>' +
                (a.areaCode ? '<span class="area-code">('+a.areaCode+')</span>' : '') + '</td>' +
            '<td>' + (a.orgName || a.organization || '—') + '</td>' +
            '<td>' + (a.areaKm != null ? a.areaKm : (a.area != null ? a.area : '—')) + '</td>' +
            '<td class="coord-cell">' + (a.centerLng != null ? Number(a.centerLng).toFixed(4) : '—') + '</td>' +
            '<td class="coord-cell">' + (a.centerLat != null ? Number(a.centerLat).toFixed(4) : '—') + '</td>' +
            '<td>' + (a.managerName || a.leader || '—') + '</td>' +
            '<td>' + (a.pointCount != null ? a.pointCount : 0) + '</td>' +
        '</tr>';

        if (isExpanded && EXPANDED_DETAIL) {
            row += '<tr class="detail-row" id="detail_'+EXPANDED_ID+'"><td colspan="8">' + renderDetailPanel(EXPANDED_DETAIL) + '</td></tr>';
        }
        return row;
    }).join('');

    tb.innerHTML = rows;
    renderPager(data);
}

function renderDetailPanel(a) {
    var points = a.points || a.samplePoints || a.pointList || [];
    var h = '<div class="detail-panel" onclick="event.stopPropagation()">' +
        '<div class="section-sub">📋 基本信息</div>' +
        '<div class="detail-grid">' +
            '<div class="field"><div class="label">作业区编号</div><div class="value">' + (a.areaCode || '—') + '</div></div>' +
            '<div class="field"><div class="label">建立时间</div><div class="value">' + (a.establishedAt || a.createTime || '—') + '</div></div>' +
            '<div class="field"><div class="label">保护级别</div><div class="value">' + (a.protectionLevel || a.level || '—') + '</div></div>' +
            '<div class="field"><div class="label">地形类型</div><div class="value">' + (a.terrain || '—') + '</div></div>' +
            (a.description ? '<div class="field" style="grid-column:1/-1"><div class="label">描述</div><div class="value" style="font-weight:400;color:#444;white-space:pre-wrap">'+a.description+'</div></div>' : '') +
        '</div>';

    h += '<div class="section-sub">📍 关联样点 ('+points.length+')</div>';
    if (!points.length) {
        h += '<div style="font-size:12px;color:#999;padding:10px 0">暂无样点数据</div>';
    } else {
        h += points.map(function(p){
            return '<div class="point-item">' +
                '<div><span class="p-name">📍 ' + (p.name || p.pointName || '样点') + '</span>' +
                    (p.code ? ' <span class="p-meta">('+p.code+')</span>' : '') + '</div>' +
                '<div class="p-meta">' +
                    (p.lng != null ? '<span>经度: '+Number(p.lng).toFixed(4)+'</span>' : '') +
                    (p.lat != null ? '<span>纬度: '+Number(p.lat).toFixed(4)+'</span>' : '') +
                '</div>' +
            '</div>';
        }).join('');
    }
    h += '</div>';
    return h;
}

function toggleRow(id, trEl) {
    var wasOpen = EXPANDED_ID === id;
    if (wasOpen) {
        // 关闭
        EXPANDED_ID = null;
        EXPANDED_DETAIL = null;
        loadList();
        return;
    }
    // 打开：先设为 loading，然后请求详情
    EXPANDED_ID = id;
    EXPANDED_DETAIL = null;
    loadList(); // 先渲染展开态的 loading 状态
    fetch(ctx + '/api/area/' + id)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { alert('加载失败: '+(d.msg||'')); EXPANDED_ID = null; loadList(); return; }
            EXPANDED_DETAIL = d.data || {};
            // 找到 tbody 里 id 匹配的行，重新渲染
            loadList();
        });
}

function renderPager(data) {
    var p = document.getElementById('pager');
    var total = data.total || 0;
    var pages = data.pages || Math.ceil(total / PAGESIZE) || 1;
    if (pages <= 1) { p.textContent = '共 ' + total + ' 条'; return; }
    var h = '共 ' + total + ' 条  ';
    h += '<button '+(PAGE<=1?'disabled':'')+' onclick="PAGE='+(PAGE-1)+';EXPANDED_ID=null;loadList()">上一页</button>';
    for (var i=1;i<=pages;i++)
        h += '<button class="'+(i===PAGE?'active':'')+'" onclick="PAGE='+i+';EXPANDED_ID=null;loadList()">'+i+'</button>';
    h += '<button '+(PAGE>=pages?'disabled':'')+' onclick="PAGE='+(PAGE+1)+';EXPANDED_ID=null;loadList()">下一页</button>';
    p.innerHTML = h;
}

loadList();
</script>
</body>
</html>
