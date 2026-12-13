<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：文件管理（上传文件与引用关系）
    路由：GET /page/admin/file（AdminPageController.fileList，服务端校验 ADMIN/SUPER_ADMIN）
    数据：session 的 LOGIN_USER 用于右上角显示；文件由 /api/admin/file/list 异步加载
    交互：按文件名/类型筛选；引用检查（.../refs）、删除、批量删除（DELETE /api/admin/file/{id}）
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>文件管理 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        .tag-img { background:var(--info-soft); color:var(--info); }
        .tag-aud { background:#f3e5f5; color:#6a1b9a; }
        .tag-doc { background:#eceff1; color:#455a64; }
        .pager { margin-top:14px; font-size:13px; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid var(--line); background:var(--paper); border-radius:4px; }
        .pager button:disabled { color:#a6afa9; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 筛选栏 + 文件表格 + 分页 --%>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">FILE LIBRARY</span>
            <h1>文件管理</h1>
            <p>查看上传文件、引用情况并清理不再使用的资源。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/page/admin/user">账号管理</a>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 筛选栏：文件名关键字、类型、批量删除 --%>
    <div class="filter-bar">
        <input id="keyword" class="form-control" style="width:240px;" placeholder="文件名关键字"/>
        <select id="fileType" class="form-select" style="width:140px;">
            <option value="">全部类型</option>
            <option value="IMAGE">图片</option>
            <option value="AUDIO">音频</option>
            <option value="DOC">文档</option>
        </select>
        <button class="btn-app" onclick="PAGE=1;loadList()">查询</button>
        <button class="btn-app secondary" onclick="resetFilter()">重置</button>
        <span class="ms-auto text-muted" style="font-size:13px;">已选 <span id="selectedCount">0</span> 项</span>
        <button class="btn btn-outline-danger" id="btnBatchDel" type="button" disabled onclick="batchDel()">批量删除</button>
    </div>

    <%-- 文件表格容器 --%>
    <section class="data-panel">
        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:40px;"><input type="checkbox" id="checkAll" title="全选本页"/></th>
                <th style="width:70px;">ID</th>
                <th>原文件名</th>
                <th style="width:90px;">类型</th>
                <th style="width:90px;">大小</th>
                <th style="width:160px;">上传时间</th>
                <th style="width:90px;">引用</th>
                <th style="width:180px;">操作</th>
            </tr>
            </thead>
            <tbody id="tbody"><tr><td colspan="8" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
    </section>
    <div class="pager text-center" id="pager"></div>
</main>

<%-- 内联脚本：加载文件、格式化大小、引用检查、删除 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var PAGE = 1, PAGESIZE = 15;

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }
    function api(url) { return fetch(ctx + url).then(r => r.json()); }

    function typeTag(t) {
        if (t === 'IMAGE') return '<span class="badge tag-img">图片</span>';
        if (t === 'AUDIO') return '<span class="badge tag-aud">音频</span>';
        return '<span class="badge tag-doc">文档</span>';
    }
    function sizeText(n) {
        if (n == null) return '-';
        if (n < 1024) return n + ' B';
        if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
        return (n / 1024 / 1024).toFixed(1) + ' MB';
    }

    function loadList() {
        var kw = document.getElementById('keyword').value.trim();
        var tp = document.getElementById('fileType').value;
        var url = '/api/admin/file/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
                + '&keyword=' + encodeURIComponent(kw)
                + (tp ? '&fileType=' + tp : '');
        api(url).then(d => {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            render(d.data);
        });
    }

    function render(data) {
        var tb = document.getElementById('tbody');
        if (!data.list || !data.list.length) {
            tb.innerHTML = '<tr><td colspan="8" class="text-muted text-center py-4">暂无文件</td></tr>';
            document.getElementById('pager').innerHTML = '';
            bindChecks();
            return;
        }
        tb.innerHTML = data.list.map(function (f) {
            return '<tr>' +
                '<td><input type="checkbox" class="row-check" value="' + f.fileId + '"/></td>' +
                '<td>' + f.fileId + '</td>' +
                '<td style="word-break:break-all;">' + esc(f.originalName) + '</td>' +
                '<td>' + typeTag(f.fileType) + '</td>' +
                '<td>' + sizeText(f.fileSize) + '</td>' +
                '<td style="font-size:12px;">' + Senzhi.dateText(f.createdAt) + '</td>' +
                '<td id="ref_' + f.fileId + '" class="text-muted">—</td>' +
                '<td>' +
                    '<button class="btn btn-sm btn-outline-primary" onclick="checkRef(' + f.fileId + ')">引用检查</button> ' +
                    '<button class="btn btn-sm btn-outline-danger" onclick="del(' + f.fileId + ')">删除</button>' +
                '</td></tr>';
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
    function batchDel() {
        var ids = selectedIds();
        if (!ids.length) return;
        if (!confirm('确认删除选中的 ' + ids.length + ' 个文件？被业务引用时将拒绝删除。')) return;
        Promise.all(ids.map(function (id) {
            return fetch(ctx + '/api/admin/file/' + id, {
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

    function checkRef(id) {
        api('/api/admin/file/' + id + '/refs').then(d => {
            var el = document.getElementById('ref_' + id);
            if (d.code === 0) {
                el.textContent = d.data + ' 处';
                el.style.color = d.data > 0 ? '#c62828' : '#2e7d32';
            } else {
                alert(d.msg || '查询失败');
            }
        });
    }

    function del(id) {
        if (!confirm('确定删除该文件？被业务引用时将拒绝删除。')) return;
        fetch(ctx + '/api/admin/file/' + id, {
            method: 'DELETE',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(r => r.json()).then(d => {
            alert(d.msg || '操作完成');
            if (d.code === 0) loadList();
            else checkRef(id);
        });
    }

    function resetFilter() {
        document.getElementById('keyword').value = '';
        document.getElementById('fileType').value = '';
        PAGE = 1;
        loadList();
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
