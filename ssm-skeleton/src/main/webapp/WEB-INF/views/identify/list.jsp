<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>我的识图记录</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:1000px; margin:24px auto; padding:0 20px; }

        .page-title {
            display:flex; justify-content:space-between; align-items:center; margin-bottom:16px;
        }
        .page-title h2 { color:#1e3a5f; font-size:20px; }
        .btn {
            padding:8px 18px; border:none; border-radius:5px; cursor:pointer;
            font-size:14px; text-decoration:none; display:inline-block; text-align:center;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#256228; }
        .btn-outline { background:#fff; color:#666; border:1px solid #ddd; }
        .btn-outline:hover { background:#f5f5f5; }
        .btn-sm { padding:5px 12px; font-size:12px; margin-left:6px; }

        .panel { background:#fff; border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.06); overflow:hidden; }
        .task-table { width:100%; border-collapse:collapse; }
        .task-table th {
            background:#fafafa; padding:12px 16px; text-align:left; font-size:13px;
            color:#555; border-bottom:1px solid #eee; font-weight:600;
        }
        .task-table td {
            padding:14px 16px; border-bottom:1px solid #f0f0f0; font-size:13px; color:#333; vertical-align:top;
        }
        .task-table tr:last-child td { border-bottom:none; }
        .task-table tr:hover td { background:#fafcff; }

        .type-badge {
            display:inline-block; padding:3px 10px; border-radius:12px; font-size:12px; font-weight:600;
        }
        .type-IMAGE { background:#e3f2fd; color:#1565c0; }
        .type-AUDIO { background:#f3e5f5; color:#7b1fa2; }
        .type-VIDEO { background:#fff3e0; color:#ef6c00; }
        .type-OTHER { background:#eeeeee; color:#555; }

        .status-badge { font-size:12px; }
        .status-PENDING { color:#ff9800; }
        .status-PROCESSING { color:#2196f3; }
        .status-DONE { color:#2e7d32; }
        .status-FAILED { color:#d32f2f; }

        .result-preview {
            max-width:280px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;
            color:#666; font-size:12px;
        }

        .empty { text-align:center; color:#999; padding:60px 20px; font-size:14px; }
        .loading { text-align:center; color:#aaa; padding:40px; }

        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }

        /* 详情弹窗 */
        .modal-mask {
            position:fixed; inset:0; background:rgba(0,0,0,.45); z-index:99;
            display:none; align-items:center; justify-content:center;
        }
        .modal-mask.show { display:flex; }
        .modal {
            background:#fff; border-radius:10px; width:640px; max-height:80vh; overflow:hidden;
            display:flex; flex-direction:column;
        }
        .modal-header {
            padding:16px 22px; border-bottom:1px solid #eee; display:flex; justify-content:space-between; align-items:center;
        }
        .modal-header h3 { color:#1e3a5f; font-size:16px; }
        .modal-close {
            cursor:pointer; font-size:20px; color:#999; background:none; border:none;
        }
        .modal-body { padding:20px 22px; overflow-y:auto; }
        .detail-row { display:flex; padding:8px 0; border-bottom:1px dashed #f0f0f0; font-size:13px; }
        .detail-row .label { width:100px; color:#888; }
        .detail-row .value { color:#333; flex:1; word-break:break-all; }
        .result-block {
            margin-top:14px; padding:14px; background:#f9fbe7; border-radius:6px;
        }
        .result-block h4 { color:#2e7d32; margin-bottom:10px; font-size:14px; }
        .result-item { padding:6px 0; font-size:13px; }
        .result-item b { color:#1e3a5f; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a href="${pageContext.request.contextPath}/page/identify/upload">📷 识图</a>
            <a style="font-weight:700;color:#a5d6a7">📋 识图记录</a>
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

    <div class="wrap">
        <% if (u == null) { %>
            <div class="panel" style="padding:40px;text-align:center;color:#d32f2f">请先 <a href="${pageContext.request.contextPath}/page/login">登录</a> 查看识图记录</div>
        <% } else { %>

        <div class="page-title">
            <h2>📋 我的识图历史</h2>
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/page/identify/upload">➕ 新上传</a>
        </div>

        <div class="panel">
            <table class="task-table">
                <thead>
                    <tr>
                        <th style="width:50px">ID</th>
                        <th style="width:100px">类型</th>
                        <th style="width:100px">状态</th>
                        <th>识别结果（原始）</th>
                        <th style="width:160px">上传时间</th>
                        <th style="width:170px">操作</th>
                    </tr>
                </thead>
                <tbody id="tbody"><tr><td colspan="6" class="loading">🔄 加载中...</td></tr></tbody>
            </table>
        </div>
        <div class="pager" id="pager"></div>

        <% } %>
    </div>

    <!-- 详情弹窗 -->
    <div class="modal-mask" id="modalMask" onclick="if(event.target===this) closeModal()">
        <div class="modal">
            <div class="modal-header">
                <h3 id="modalTitle">任务详情</h3>
                <button class="modal-close" onclick="closeModal()">✕</button>
            </div>
            <div class="modal-body" id="modalBody">加载中...</div>
        </div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;

function loadList() {
    fetch(ctx + '/api/identify/task/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) renderList(d.data);
            else { document.getElementById('tbody').innerHTML = '<tr><td colspan="6" class="empty">加载失败: ' + (d.msg||'') + '</td></tr>'; }
        })
        .catch(()=>{ alert('操作失败'); document.getElementById('tbody').innerHTML = '<tr><td colspan="6" class="empty">网络错误</td></tr>'; });
}

function renderList(data) {
    var tbody = document.getElementById('tbody');
    if (!data.list || data.list.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="empty">暂无识图记录，<a href="${pageContext.request.contextPath}/page/identify/upload" style="color:#2e7d32">去上传第一个</a></td></tr>';
        document.getElementById('pager').innerHTML = '';
        return;
    }
    tbody.innerHTML = data.list.map(function(t) {
        var mediaType = t.mediaType || (t.fileId ? 'IMAGE' : 'OTHER');
        var typeText = mediaType === 'IMAGE' ? '🖼️ 图片' : mediaType === 'AUDIO' ? '🎵 音频' : mediaType === 'VIDEO' ? '🎬 视频' : '📦 其他';
        var statusClass = 'status-' + (t.status || 'PENDING');
        var statusText = t.status === 'DONE' ? '✅ 完成' : t.status === 'FAILED' ? '❌ 失败' : t.status === 'PROCESSING' ? '⏳ 处理中' : '⏸ 等待中';
        var resultHtml = '';
        var results = t.results || [];
        if (results.length > 0) {
            resultHtml = '<div class="result-preview">#' + results[0].rankNum + ' 置信度 ' + ((results[0].score||0)*100).toFixed(1) + '%</div>';
        } else if (t.rawResult) {
            resultHtml = '<div class="result-preview">' + t.rawResult + '</div>';
        } else {
            resultHtml = '<span style="color:#bbb">-</span>';
        }
        return '<tr>' +
            '<td>' + t.taskId + '</td>' +
            '<td><span class="type-badge type-' + mediaType + '">' + typeText + '</span></td>' +
            '<td class="' + statusClass + '">' + statusText + '</td>' +
            '<td>' + resultHtml + '</td>' +
            '<td>' + (t.createTime || '-') + '</td>' +
            '<td>' +
                '<button class="btn btn-outline btn-sm" onclick="viewDetail(' + t.taskId + ')">查看</button>' +
                '<button class="btn btn-primary btn-sm" onclick="convertObs(' + t.taskId + ')">转观察</button>' +
            '</td>' +
        '</tr>';
    }).join('');
    renderPager(data);
}

function renderPager(data) {
    var p = document.getElementById('pager');
    if (!data.total || data.pages <= 1) { p.textContent = '共 ' + (data.total||0) + ' 条'; return; }
    var h = '共 ' + data.total + ' 条  ';
    h += '<button '+(data.pageNum<=1?'disabled':'')+' onclick="PAGE='+(data.pageNum-1)+';loadList()">上一页</button>';
    for (var i=1;i<=data.pages;i++)
        h += '<button class="'+(i===data.pageNum?'active':'')+'" onclick="PAGE='+i+';loadList()">'+i+'</button>';
    h += '<button '+(data.pageNum>=data.pages?'disabled':'')+' onclick="PAGE='+(data.pageNum+1)+';loadList()">下一页</button>';
    p.innerHTML = h;
}

function viewDetail(taskId) {
    document.getElementById('modalTitle').textContent = '任务详情 #' + taskId;
    document.getElementById('modalBody').innerHTML = '<div class="loading">加载中...</div>';
    document.getElementById('modalMask').classList.add('show');
    fetch(ctx + '/api/identify/task/' + taskId)
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) renderDetailModal(d.data);
            else document.getElementById('modalBody').innerHTML = '<div class="empty">加载失败</div>';
        })
        .catch(()=>{ alert('操作失败'); closeModal(); });
}

function renderDetailModal(task) {
    var body = document.getElementById('modalBody');
    if (!task) { body.innerHTML = '<div class="empty">无数据</div>'; return; }
    var typeText = (task.mediaType || 'OTHER') === 'IMAGE' ? '🖼️ 图片' : (task.mediaType==='AUDIO'?'🎵 音频':(task.mediaType==='VIDEO'?'🎬 视频':'📦 其他'));
    var results = task.results || [];
    var rHtml = '';
    if (results.length === 0) {
        rHtml = '<div style="color:#aaa">暂无识别结果</div>';
    } else {
        rHtml = results.map(function(r){
            return '<div class="result-item">#<b>' + r.rankNum + '</b>  物种ID: ' + (r.speciesId||'-') +
                '  | 置信度: <b>' + ((r.score||0)*100).toFixed(1) + '%</b>' +
                (r.source ? ' | ' + r.source : '') + '</div>';
        }).join('');
    }
    body.innerHTML =
        '<div class="detail-row"><div class="label">任务ID</div><div class="value">' + task.taskId + '</div></div>' +
        '<div class="detail-row"><div class="label">类型</div><div class="value">' + typeText + '</div></div>' +
        '<div class="detail-row"><div class="label">状态</div><div class="value">' + (task.status||'-') + '</div></div>' +
        '<div class="detail-row"><div class="label">提交时间</div><div class="value">' + (task.createTime||'-') + '</div></div>' +
        (task.rawResult ? '<div class="detail-row"><div class="label">原始结果</div><div class="value" style="word-break:break-all">' + task.rawResult + '</div></div>' : '') +
        '<div class="result-block"><h4>🎯 识别 Top ' + results.length + '</h4>' + rHtml + '</div>';
}

function closeModal() {
    document.getElementById('modalMask').classList.remove('show');
}

function convertObs(taskId) {
    var lng = prompt('经度 (如 116.3456)', '116.3456');
    if (!lng) return;
    var lat = prompt('纬度 (如 40.0123)', '40.0123');
    if (!lat) return;
    fetch(ctx + '/api/identify/convert-observation', {
        method:'POST',
        headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body:'taskId='+taskId+'&obsDate='+new Date().toISOString().slice(0,10)+'&lng='+lng+'&lat='+lat
    }).then(r=>r.json()).then(d=>{
        if (d.code===0) alert('✅ 观察记录已创建 (ID='+d.data+')');
        else alert('❌ ' + (d.msg || '操作失败'));
    }).catch(()=>alert('操作失败'));
}

loadList();
</script>
</body>
</html>
