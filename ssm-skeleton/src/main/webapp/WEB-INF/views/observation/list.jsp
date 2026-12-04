<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="canAudit" value="false"/>
<c:forEach var="r" items="${sessionScope.LOGIN_USER.roles}">
    <c:if test="${r.roleCode == 'EXPERT' || r.roleCode == 'ADMIN' || r.roleCode == 'SUPER_ADMIN'}">
        <c:set var="canAudit" value="true"/>
    </c:if>
</c:forEach>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>我的观察 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .panel { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .toolbar { display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px; }
        .badge-wait { background:#fff8e1; color:#ef6c00; }
        .badge-ok { background:#e8f5e9; color:#2e7d32; }
        .badge-no { background:#ffebee; color:#c62828; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid #ddd; background:#fff; border-radius:4px; }
        .pager button:disabled { color:#bbb; }
        #detailMask { display:none; position:fixed; inset:0; background:rgba(0,0,0,.45); z-index:200; }
        #detailBox { background:#fff; width:560px; margin:80px auto; border-radius:10px; padding:22px; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="container" style="max-width:1200px;padding:16px;">
    <div class="d-flex justify-content-between align-items-center">
        <h4 style="color:#1e3a5f;margin:0;">🔎 我的观察</h4>
        <div>
            <span class="text-muted me-3">👤 ${sessionScope.LOGIN_USER.realName}</span>
            <a class="btn btn-sm btn-outline-secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <div class="panel">
        <div class="toolbar">
            <input id="keyword" class="form-control" style="width:220px;" placeholder="物种 / 暂定名 / 描述"/>
            <select id="auditStatus" class="form-select" style="width:150px;">
                <option value="">全部状态</option>
                <option value="0">待核实</option>
                <option value="1">已核实</option>
                <option value="2">已驳回</option>
            </select>
            <button class="btn btn-success btn-sm" onclick="PAGE=1;loadList()">查询</button>
            <a class="btn btn-outline-primary btn-sm ms-auto"
               href="${pageContext.request.contextPath}/page/task/list">去采集</a>
        </div>

        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:60px;">ID</th>
                <th>物种</th>
                <th>任务</th>
                <th style="width:110px;">观察日期</th>
                <th style="width:70px;">数量</th>
                <th style="width:160px;">地点</th>
                <th style="width:90px;">状态</th>
                <th style="width:150px;">操作</th>
            </tr>
            </thead>
            <tbody id="tbody"><tr><td colspan="8" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
        <div class="pager text-center" id="pager" style="font-size:13px;"></div>
    </div>
</div>

<div id="detailMask">
    <div id="detailBox">
        <h5 style="color:#1e3a5f;">观察详情</h5>
        <div id="detailBody" style="margin:14px 0;font-size:14px;line-height:1.9;"></div>
        <div class="text-end">
            <button class="btn btn-sm btn-outline-secondary" onclick="closeDetail()">关闭</button>
        </div>
    </div>
</div>

<script>
    var ctx = '${pageContext.request.contextPath}';
    var CAN_AUDIT = ${canAudit};
    var PAGE = 1, PAGESIZE = 10;

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }
    function api(url, opts) { return fetch(ctx + url, opts).then(r => r.json()); }

    function loadList() {
        var kw = document.getElementById('keyword').value.trim();
        var st = document.getElementById('auditStatus').value;
        var url = '/api/observation/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
                + '&keyword=' + encodeURIComponent(kw)
                + (st === '' ? '' : '&auditStatus=' + st);
        api(url).then(d => {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            render(d.data);
        });
    }

    function statusBadge(s) {
        if (s === 1) return '<span class="badge badge-ok">已核实</span>';
        if (s === 2) return '<span class="badge badge-no">已驳回</span>';
        return '<span class="badge badge-wait">待核实</span>';
    }

    function render(data) {
        var tb = document.getElementById('tbody');
        if (!data.list || !data.list.length) {
            tb.innerHTML = '<tr><td colspan="8" class="text-muted text-center py-4">暂无观察记录</td></tr>';
            document.getElementById('pager').innerHTML = '';
            return;
        }
        tb.innerHTML = data.list.map(function (o) {
            var name = o.speciesName || (o.tentativeName ? '待鉴定：' + o.tentativeName : '未鉴定');
            var loc = (o.lng != null && o.lat != null) ? (o.lng + ', ' + o.lat) : '-';
            var ops = '<button class="btn btn-sm btn-outline-primary" onclick="showDetail(' + o.obsId + ')">详情</button>';
            if (CAN_AUDIT && o.auditStatus !== 1) {
                ops += ' <button class="btn btn-sm btn-outline-success" onclick="audit(' + o.obsId + ',1)">核实</button>';
                ops += ' <button class="btn btn-sm btn-outline-danger" onclick="audit(' + o.obsId + ',2)">驳回</button>';
            }
            return '<tr>' +
                '<td>' + o.obsId + '</td>' +
                '<td>' + esc(name) + '</td>' +
                '<td>' + esc(o.taskName || '-') + '</td>' +
                '<td>' + esc(o.obsDateText || '-') + '</td>' +
                '<td>' + (o.quantity || '-') + '</td>' +
                '<td style="font-size:12px;">' + esc(loc) + '</td>' +
                '<td>' + statusBadge(o.auditStatus) + '</td>' +
                '<td>' + ops + '</td></tr>';
        }).join('');
        renderPager(data);
    }

    function renderPager(data) {
        var p = document.getElementById('pager');
        if (!data.pages || data.pages <= 1) { p.textContent = '共 ' + (data.total || 0) + ' 条'; return; }
        var h = '共 ' + data.total + ' 条  ';
        h += '<button ' + (data.pageNum <= 1 ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum - 1) + ';loadList()">上一页</button>';
        h += '<span> ' + data.pageNum + ' / ' + data.pages + ' </span>';
        h += '<button ' + (data.pageNum >= data.pages ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum + 1) + ';loadList()">下一页</button>';
        p.innerHTML = h;
    }

    function showDetail(id) {
        api('/api/observation/' + id).then(d => {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            var o = d.data;
            document.getElementById('detailBody').innerHTML =
                '<div>物种：' + esc(o.speciesName || o.tentativeName || '未鉴定') + '</div>' +
                '<div>任务：' + esc(o.taskName || '-') + '</div>' +
                '<div>日期：' + esc(o.obsDateText || '-') + '　数量：' + (o.quantity || '-') + '</div>' +
                '<div>生境：' + esc(o.habitat || '-') + '　行为：' + esc(o.behavior || '-') + '</div>' +
                '<div>坐标：' + esc((o.lng != null ? o.lng + ', ' + o.lat : '-')) + '</div>' +
                '<div>描述：' + esc(o.description || '-') + '</div>' +
                '<div>状态：' + statusBadge(o.auditStatus) + '</div>';
            document.getElementById('detailMask').style.display = 'block';
        });
    }
    function closeDetail() { document.getElementById('detailMask').style.display = 'none'; }

    function audit(id, status) {
        if (!confirm(status === 1 ? '确认核实该记录？' : '确认驳回该记录？')) return;
        api('/api/observation/' + id + '/audit', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-Requested-With': 'XMLHttpRequest' },
            body: 'status=' + status
        }).then(d => { alert(d.msg || '操作完成'); if (d.code === 0) loadList(); });
    }

    loadList();
</script>
</body>
</html>
