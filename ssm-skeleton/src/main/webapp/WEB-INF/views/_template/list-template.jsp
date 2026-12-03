<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>列表页模板</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .container-main { background:#fff; border-radius:10px; padding:24px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .table thead th { background:#f0f4f8; color:#1e3a5f; font-weight:600; font-size:13px; }
        .table tbody td { font-size:13px; vertical-align:middle; }
        .status-badge { font-size:11px; padding:3px 8px; border-radius:12px; }
        .toolbar { display:flex; gap:10px; margin-bottom:16px; align-items:center; flex-wrap:wrap; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>

<div class="container">
    <div class="container-main">
        <h4 style="color:#1e3a5f;margin-bottom:16px;">📋 [模块名] 列表</h4>

        <!-- 工具栏 -->
        <div class="toolbar">
            <input id="keyword" type="text" class="form-control form-control-sm" style="width:240px" placeholder="搜索关键字..."/>
            <select id="statusFilter" class="form-select form-select-sm" style="width:140px">
                <option value="">全部状态</option>
                <option value="DRAFT">草稿</option>
                <option value="PUBLISHED">已发布</option>
                <option value="DELETED">已删除</option>
            </select>
            <button class="btn btn-sm btn-primary" onclick="loadList()">🔍 查询</button>
            <button class="btn btn-sm btn-outline-primary" onclick="batchDelete()">🗑️ 批量删除</button>
            <button class="btn btn-sm btn-success ms-auto" onclick="openForm()">➕ 新建</button>
        </div>

        <!-- 表格 -->
        <table class="table table-hover align-middle">
            <thead>
                <tr>
                    <th width="40"><input type="checkbox" id="ckAll" onchange="toggleAll(this.checked)"/></th>
                    <th>ID</th>
                    <th>名称</th>
                    <th>描述</th>
                    <th>状态</th>
                    <th>创建时间</th>
                    <th width="160">操作</th>
                </tr>
            </thead>
            <tbody id="tbody">
                <tr><td colspan="7" class="text-center text-muted py-4">加载中...</td></tr>
            </tbody>
        </table>

        <!-- 分页 -->
        <nav>
            <ul class="pagination pagination-sm justify-content-center" id="pager"></ul>
        </nav>
    </div>
</div>

<!-- 表单弹窗 -->
<div class="modal fade" id="formModal" tabindex="-1">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title" id="formTitle">新建</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <form id="form">
                    <input type="hidden" id="f_id"/>
                    <div class="mb-3">
                        <label class="form-label">名称</label>
                        <input type="text" class="form-control" id="f_name" required/>
                    </div>
                    <div class="mb-3">
                        <label class="form-label">描述</label>
                        <textarea class="form-control" id="f_desc" rows="3"></textarea>
                    </div>
                </form>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary btn-sm" data-bs-dismiss="modal">取消</button>
                <button type="button" class="btn btn-primary btn-sm" onclick="save()">保存</button>
            </div>
        </div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10, TOTAL = 0;
var MODULE = 'XXX'; // 组员改这里

function loadList() {
    var kw = document.getElementById('keyword').value;
    var st = document.getElementById('statusFilter').value;
    fetch(ctx + '/api/' + MODULE + '/list?pageNum='+PAGE+'&pageSize='+PAGESIZE
        + '&keyword=' + encodeURIComponent(kw) + '&status=' + encodeURIComponent(st))
    .then(r=>r.json())
    .then(d=>{
        if (d.code !== 0) { alert(d.msg); return; }
        var list = (d.data && d.data.list) || [];
        TOTAL = d.data.total || 0;
        document.getElementById('tbody').innerHTML = list.length === 0
            ? '<tr><td colspan="7" class="text-center text-muted py-4">暂无数据</td></tr>'
            : list.map(renderRow).join('');
        renderPager();
    });
}

function renderRow(row) {
    var statusColor = row.status === 'PUBLISHED' ? '#198754' : (row.status === 'DRAFT' ? '#ffc107' : '#6c757d');
    return '<tr>'
        + '<td><input type="checkbox" class="ckRow" value="'+row.id+'"/></td>'
        + '<td>'+row.id+'</td>'
        + '<td>'+(row.name||'—')+'</td>'
        + '<td class="text-truncate" style="max-width:200px">'+(row.description||'—')+'</td>'
        + '<td><span class="status-badge" style="background:'+statusColor+'22;color:'+statusColor+'">'+(row.status||'—')+'</span></td>'
        + '<td>'+(row.createdAt||'—')+'</td>'
        + '<td>'
            + '<button class="btn btn-sm btn-outline-secondary" onclick="openDetail('+row.id+')">详情</button> '
            + '<button class="btn btn-sm btn-outline-primary" onclick="openForm('+row.id+')">编辑</button> '
            + '<button class="btn btn-sm btn-outline-danger" onclick="del('+row.id+')">删除</button>'
        + '</td></tr>';
}

function renderPager() {
    var pages = Math.ceil(TOTAL / PAGESIZE) || 1;
    var html = '';
    html += '<li class="page-item '+(PAGE<=1?'disabled':'')+'"><a class="page-link" onclick="PAGE='+Math.max(1,PAGE-1)+';loadList()">上</a></li>';
    for (var i=1;i<=pages;i++) {
        html += '<li class="page-item '+(i===PAGE?'active':'')+'"><a class="page-link" onclick="PAGE='+i+';loadList()">'+i+'</a></li>';
    }
    html += '<li class="page-item '+(PAGE>=pages?'disabled':'')+'"><a class="page-link" onclick="PAGE='+Math.min(pages,PAGE+1)+';loadList()">下</a></li>';
    document.getElementById('pager').innerHTML = html;
}

function toggleAll(checked) {
    document.querySelectorAll('.ckRow').forEach(function(c){ c.checked = checked; });
}
function getSelectedIds() {
    return Array.from(document.querySelectorAll('.ckRow:checked')).map(function(c){ return parseInt(c.value); });
}

function batchDelete() {
    var ids = getSelectedIds();
    if (!ids.length) { alert('请先选中'); return; }
    if (!confirm('确认删除选中的 '+ids.length+' 条？')) return;
    fetch(ctx + '/api/common/batch-delete', {
        method:'POST', headers:{'Content-Type':'application/json'},
        body: JSON.stringify({targetType: MODULE.toUpperCase(), ids: ids})
    }).then(r=>r.json()).then(d=>{ alert(d.msg); loadList(); });
}

function del(id) {
    if (!confirm('确认删除？')) return;
    fetch(ctx + '/api/' + MODULE + '/' + id, {method:'DELETE'}).then(r=>r.json()).then(d=>{ alert(d.msg); loadList(); });
}

function openForm(id) {
    document.getElementById('form').reset();
    if (id) {
        document.getElementById('formTitle').textContent = '编辑';
        fetch(ctx + '/api/' + MODULE + '/' + id).then(r=>r.json()).then(d=>{
            if (d.code !== 0) { alert(d.msg); return; }
            var r = d.data;
            document.getElementById('f_id').value = r.id;
            document.getElementById('f_name').value = r.name || '';
            document.getElementById('f_desc').value = r.description || '';
            new bootstrap.Modal(document.getElementById('formModal')).show();
        });
    } else {
        document.getElementById('formTitle').textContent = '新建';
        new bootstrap.Modal(document.getElementById('formModal')).show();
    }
}

function save() {
    var id = document.getElementById('f_id').value;
    var data = {
        name: document.getElementById('f_name').value,
        description: document.getElementById('f_desc').value
    };
    var url = id ? '/api/' + MODULE + '/' + id : '/api/' + MODULE;
    var method = id ? 'PUT' : 'POST';
    fetch(ctx + url, { method: method, headers:{'Content-Type':'application/json'},
        body: JSON.stringify(data) }).then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg); return; }
        bootstrap.Modal.getInstance(document.getElementById('formModal')).hide();
        loadList();
    });
}

function openDetail(id) {
    location.href = ctx + '/api/' + MODULE + '/' + id + '?_r=' + Math.random();
}

// 启动
loadList();
</script>
</body>
</html>
