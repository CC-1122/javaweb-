<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：操作日志（管理后台审计）
    路由：GET /page/admin/log（AdminPageController.logList，服务端校验 ADMIN/SUPER_ADMIN）
    数据：session 的 LOGIN_USER 用于右上角显示；日志由 /api/admin/log/list 异步加载
    交互：按操作名与结果筛选、分页
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>操作日志 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        .ok { color:var(--forest-700); } .fail { color:var(--danger); }
        .pager { margin-top:14px; font-size:13px; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid var(--line); background:var(--paper); border-radius:4px; }
        .pager button:disabled { color:#a6afa9; }
        td.detail { max-width:420px; word-break:break-all; font-size:12px; color:var(--muted); }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 筛选栏 + 日志表格 + 分页 --%>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">AUDIT LOG</span>
            <h1>操作日志</h1>
            <p>追溯后台关键操作与失败原因，便于审计与问题定位。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/page/admin/user">账号管理</a>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 筛选栏：操作名、结果 --%>
    <div class="filter-bar">
        <input id="operation" class="form-control" style="width:240px;" placeholder="操作名（如 delete）"/>
        <select id="result" class="form-select" style="width:140px;">
            <option value="">全部结果</option>
            <option value="SUCCESS">成功</option>
            <option value="FAIL">失败</option>
        </select>
        <button class="btn-app" onclick="PAGE=1;loadList()">查询</button>
        <button class="btn-app secondary" onclick="resetFilter()">重置</button>
    </div>

    <%-- 日志表格容器 --%>
    <section class="data-panel">
        <table class="table table-sm table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:120px;">时间</th>
                <th style="width:80px;">操作人</th>
                <th>操作</th>
                <th style="width:130px;">目标</th>
                <th style="width:80px;">结果</th>
                <th>参数 / 失败原因</th>
            </tr>
            </thead>
            <tbody id="tbody"><tr><td colspan="6" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
    </section>
    <div class="pager text-center" id="pager"></div>
</main>

<%-- 内联脚本：加载日志列表、渲染行、分页 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var PAGE = 1, PAGESIZE = 20;

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }
    function api(url) { return fetch(ctx + url).then(r => r.json()); }

    function loadList() {
        var op = document.getElementById('operation').value.trim();
        var rs = document.getElementById('result').value;
        var url = '/api/admin/log/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
                + '&operation=' + encodeURIComponent(op)
                + (rs ? '&result=' + rs : '');
        api(url).then(d => {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            render(d.data);
        });
    }

    function render(data) {
        var tb = document.getElementById('tbody');
        if (!data.list || !data.list.length) {
            tb.innerHTML = '<tr><td colspan="6" class="text-muted text-center py-4">暂无日志</td></tr>';
            document.getElementById('pager').innerHTML = '';
            return;
        }
        tb.innerHTML = data.list.map(function (l) {
            var ok = l.result === 'SUCCESS';
            var extra = l.detail || '';
            if (l.failReason) extra += (extra ? ' | ' : '') + l.failReason;
            return '<tr>' +
                '<td style="font-size:12px;">' + Senzhi.dateText(l.createdAt) + '</td>' +
                '<td>' + (l.operatorId == null ? '匿名' : l.operatorId) + '</td>' +
                '<td style="font-size:12px;">' + esc(l.operation) + '</td>' +
                '<td style="font-size:12px;">' + esc(l.targetType || '-') + (l.targetId != null ? '#' + l.targetId : '') + '</td>' +
                '<td class="' + (ok ? 'ok' : 'fail') + '">' + (ok ? '成功' : '失败') + '</td>' +
                '<td class="detail">' + esc(extra || '-') + '</td>' +
                '</tr>';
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

    function resetFilter() {
        document.getElementById('operation').value = '';
        document.getElementById('result').value = '';
        PAGE = 1;
        loadList();
    }

    loadList();
</script>
</body>
</html>
