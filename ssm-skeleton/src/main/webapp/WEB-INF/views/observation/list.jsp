<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：我的观察
    路由：GET /page/observation/list（PageController.observationList）
    数据：JSTL 依据 sessionScope.LOGIN_USER.roles 计算 canAudit（专家/管理员可核实）
    交互：/api/observation/list 加载并分页；详情、核实/驳回、删除、批量删除、手工补位审批提示
--%>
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
        .badge-wait { background:var(--gold-soft); color:#866016; }
        .badge-ok { background:var(--forest-100); color:var(--forest-800); }
        .badge-no { background:var(--danger-soft); color:var(--danger); }
        .pager { padding:14px; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid var(--line); background:#fff; border-radius:4px; }
        .pager button:disabled { color:#bbb; }
        #detailMask { display:none; position:fixed; inset:0; background:rgba(0,0,0,.45); z-index:2000; }
        #detailBox { background:#fff; width:560px; margin:80px auto; border-radius:10px; padding:22px; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 筛选栏 + 观察表格 + 分页 --%>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">OBSERVATION LOG</span>
            <h1>我的观察</h1>
            <p>按关键词和核实状态检索观察记录，专家与管理员可直接核实或驳回。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 顶部筛选栏：关键词、核实状态、批量删除、去采集 --%>
    <div class="filter-bar">
        <input id="keyword" class="form-control" style="width:220px;" placeholder="物种 / 暂定名 / 描述"/>
        <select id="auditStatus" class="form-select" style="width:150px;">
            <option value="">全部状态</option>
            <option value="0">待核实</option>
            <option value="1">已核实</option>
            <option value="2">已驳回</option>
        </select>
        <button class="btn-app" onclick="PAGE=1;loadList()">查询</button>
        <span class="text-muted" style="font-size:13px;margin-left:8px;">已选 <span id="selectedCount">0</span> 项</span>
        <button class="btn btn-outline-danger" id="btnBatchDel" type="button" disabled onclick="batchDelObs()">批量删除</button>
        <a class="btn-app secondary ms-auto"
           href="${pageContext.request.contextPath}/page/task/list">去采集</a>
    </div>

    <%-- 观察记录表格容器 --%>
    <div class="data-panel">
        <div class="table-responsive">
        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:40px;"><input type="checkbox" id="checkAll" title="全选本页"/></th>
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
            <tbody id="tbody"><tr><td colspan="9" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
        </div>
        <%-- 分页容器（脚本渲染） --%>
        <div class="pager text-center" id="pager" style="font-size:13px;"></div>
    </div>
</main>

<%-- 观察详情弹层（脚本填充内容） --%>
<div id="detailMask">
    <div id="detailBox">
        <h5 style="color:var(--forest-950);">观察详情</h5>
        <div id="detailBody" style="margin:14px 0;font-size:14px;line-height:1.9;"></div>
        <div class="text-end">
            <button class="btn btn-sm btn-outline-secondary" onclick="closeDetail()">关闭</button>
        </div>
    </div>
</div>

<%-- 内联脚本：加载列表、勾选批量删除、详情、核实/驳回 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var CAN_AUDIT = ${canAudit};
    var CUR_UID = Number('${sessionScope.LOGIN_USER.userId}');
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

    function fixBadge(f) {
        if (f === 1) return ' <span class="badge badge-wait">补位待审批</span>';
        if (f === 2) return ' <span class="badge badge-ok">补位已通过</span>';
        if (f === 3) return ' <span class="badge badge-no">补位被驳回</span>';
        return '';
    }

    function statusBadge(s) {
        if (s === 1) return '<span class="badge badge-ok">已核实</span>';
        if (s === 2) return '<span class="badge badge-no">已驳回</span>';
        return '<span class="badge badge-wait">待核实</span>';
    }

    function render(data) {
        var tb = document.getElementById('tbody');
        if (!data.list || !data.list.length) {
            tb.innerHTML = '<tr><td colspan="9" class="text-muted text-center py-4">暂无观察记录</td></tr>';
            document.getElementById('pager').innerHTML = '';
            bindChecks();
            return;
        }
        tb.innerHTML = data.list.map(function (o) {
            var name = o.speciesName || (o.tentativeName ? '待鉴定：' + o.tentativeName : '未鉴定');
            var loc = (o.lng != null && o.lat != null) ? (o.lng + ', ' + o.lat) : '-';
            var src = o.locSource ? (' · ' + o.locSource) : '';
            var acc = o.locPrecision ? (' · ' + o.locPrecision + 'm') : '';
            var canDelete = (o.observerId != null && o.observerId === CUR_UID) && o.auditStatus !== 1;
            var ops = '<button class="btn btn-sm btn-outline-primary" onclick="showDetail(' + o.obsId + ')">详情</button>';
            if (CAN_AUDIT && o.auditStatus !== 1) {
                ops += ' <button class="btn btn-sm btn-outline-success" onclick="audit(' + o.obsId + ',1)">核实</button>';
                ops += ' <button class="btn btn-sm btn-outline-danger" onclick="audit(' + o.obsId + ',2)">驳回</button>';
            }
            if (canDelete) {
                ops += ' <button class="btn btn-sm btn-outline-danger" onclick="delObs(' + o.obsId + ')">删除</button>';
            }
            return '<tr>' +
                '<td><input type="checkbox" class="row-check" value="' + o.obsId + '" ' + (canDelete ? '' : 'disabled') + '/></td>' +
                '<td>' + o.obsId + '</td>' +
                '<td>' + esc(name) + '</td>' +
                '<td>' + esc(o.taskName || '-') + '</td>' +
                '<td>' + esc(o.obsDateText || '-') + '</td>' +
                '<td>' + (o.quantity || '-') + '</td>' +
                '<td style="font-size:12px;">' + esc(loc + src + acc) + '</td>' +
                '<td>' + statusBadge(o.auditStatus) + fixBadge(o.fixStatus) + '</td>' +
                '<td>' + ops + '</td></tr>';
        }).join('');
        renderPager(data);
        bindChecks();
    }

    function rowChecks() {
        return Array.prototype.slice.call(document.querySelectorAll('#tbody .row-check'));
    }
    function selectedIds() {
        return rowChecks().filter(function (c) { return c.checked; }).map(function (c) { return c.value; });
    }
    function updateSelected() {
        var ids = selectedIds(), n = ids.length;
        document.getElementById('selectedCount').textContent = n;
        document.getElementById('btnBatchDel').disabled = (n === 0);
        var all = rowChecks(), ca = document.getElementById('checkAll');
        if (ca) {
            ca.checked = all.length > 0 && all.every(function (c) { return c.checked; });
            ca.indeterminate = n > 0 && n < all.length;
        }
    }
    function bindChecks() {
        rowChecks().forEach(function (c) { c.onchange = updateSelected; });
        updateSelected();
    }
    function delObs(id) {
        if (!confirm('确认删除该观察记录？已核实的记录不可删除。')) return;
        fetch(ctx + '/api/observation/' + id, {
            method: 'DELETE',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(function (r) { return r.json(); }).then(function (d) {
            alert(d.msg || '操作完成');
            if (d.code === 0) loadList();
        }).catch(function () { alert('操作失败'); });
    }
    function batchDelObs() {
        var ids = selectedIds();
        if (!ids.length) return;
        if (!confirm('确认删除选中的 ' + ids.length + ' 条观察记录？')) return;
        Promise.all(ids.map(function (id) {
            return fetch(ctx + '/api/observation/' + id, {
                method: 'DELETE',
                headers: { 'X-Requested-With': 'XMLHttpRequest' }
            }).then(function (r) { return r.json(); }).then(function (d) { return d.code === 0; }).catch(function () { return false; });
        })).then(function (results) {
            var ok = 0, fail = 0;
            results.forEach(function (r) { if (r) ok++; else fail++; });
            alert('已删除 ' + ok + ' 项，失败 ' + fail + ' 项');
            loadList();
        });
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
                '<div>坐标：' + esc((o.lng != null ? o.lng + ', ' + o.lat : '-')) +
                    esc('（来源 ' + (o.locSource || 'MANUAL') + (o.locPrecision ? '，精度 ' + o.locPrecision + ' 米' : '') + '）') + '</div>' +
                (o.rawLng != null && o.rawLat != null
                    ? '<div>定位原始坐标：' + esc(o.rawLng + ', ' + o.rawLat) + '</div>' : '') +
                (o.manualReason ? '<div>补位原因：' + esc(o.manualReason) + '</div>' : '') +
                '<div>任务计划版本：v' + esc(o.taskVersion || 1) + '</div>' +
                '<div>描述：' + esc(o.description || '-') + '</div>' +
                '<div>状态：' + statusBadge(o.auditStatus) + fixBadge(o.fixStatus) + '</div>';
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

    var ca = document.getElementById('checkAll');
    if (ca) ca.addEventListener('change', function () {
        var on = this.checked;
        rowChecks().forEach(function (c) { if (!c.disabled) c.checked = on; });
        updateSelected();
    });

    loadList();
</script>
</body>
</html>
