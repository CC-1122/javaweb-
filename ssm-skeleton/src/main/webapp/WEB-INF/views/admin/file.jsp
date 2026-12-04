<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>文件管理 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .panel { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .toolbar { display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px; }
        .tag-img { background:#e3f2fd; color:#1565c0; }
        .tag-aud { background:#f3e5f5; color:#6a1b9a; }
        .tag-doc { background:#eceff1; color:#455a64; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid #ddd; background:#fff; border-radius:4px; }
        .pager button:disabled { color:#bbb; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="container" style="max-width:1200px;padding:16px;">
    <div class="d-flex justify-content-between align-items-center">
        <h4 style="color:#1e3a5f;margin:0;">📁 文件管理</h4>
        <div>
            <span class="text-muted me-3">👤 ${sessionScope.LOGIN_USER.realName}</span>
            <a class="btn btn-sm btn-outline-secondary ms-2"
               href="${pageContext.request.contextPath}/page/admin/user">账号管理</a>
            <a class="btn btn-sm btn-outline-secondary ms-2"
               href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <div class="panel">
        <div class="toolbar">
            <input id="keyword" class="form-control" style="width:240px;" placeholder="文件名关键字"/>
            <select id="fileType" class="form-select" style="width:140px;">
                <option value="">全部类型</option>
                <option value="IMAGE">图片</option>
                <option value="AUDIO">音频</option>
                <option value="DOC">文档</option>
            </select>
            <button class="btn btn-success btn-sm" onclick="PAGE=1;loadList()">查询</button>
            <button class="btn btn-outline-secondary btn-sm" onclick="resetFilter()">重置</button>
        </div>

        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:70px;">ID</th>
                <th>原文件名</th>
                <th style="width:90px;">类型</th>
                <th style="width:90px;">大小</th>
                <th style="width:160px;">上传时间</th>
                <th style="width:90px;">引用</th>
                <th style="width:180px;">操作</th>
            </tr>
            </thead>
            <tbody id="tbody"><tr><td colspan="7" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
        <div class="pager text-center" id="pager" style="font-size:13px;"></div>
    </div>
</div>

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
            tb.innerHTML = '<tr><td colspan="7" class="text-muted text-center py-4">暂无文件</td></tr>';
            document.getElementById('pager').innerHTML = '';
            return;
        }
        tb.innerHTML = data.list.map(function (f) {
            return '<tr>' +
                '<td>' + f.fileId + '</td>' +
                '<td style="word-break:break-all;">' + esc(f.originalName) + '</td>' +
                '<td>' + typeTag(f.fileType) + '</td>' +
                '<td>' + sizeText(f.fileSize) + '</td>' +
                '<td style="font-size:12px;">' + esc(f.createdAt || '-') + '</td>' +
                '<td id="ref_' + f.fileId + '" class="text-muted">—</td>' +
                '<td>' +
                    '<button class="btn btn-sm btn-outline-primary" onclick="checkRef(' + f.fileId + ')">引用检查</button> ' +
                    '<button class="btn btn-sm btn-outline-danger" onclick="del(' + f.fileId + ')">删除</button>' +
                '</td></tr>';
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

    loadList();
</script>
</body>
</html>
