<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>专家工作台</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .sidebar { width:220px; min-height:calc(100vh - 54px); background:#1e3a5f; color:#fff; padding:16px 0; }
        .sidebar .item { padding:10px 20px; cursor:pointer; font-size:14px; border-left:3px solid transparent; }
        .sidebar .item:hover { background:rgba(255,255,255,.1); }
        .sidebar .item.active { background:rgba(255,255,255,.15); border-left-color:#2e7d32; }
        .sidebar .count { float:right; background:#dc3545; color:#fff; border-radius:10px; font-size:11px; padding:1px 7px; }
        .main { flex:1; padding:24px; }
        .card { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); }
        .table thead th { background:#f0f4f8; color:#1e3a5f; font-size:13px; }
        .table tbody td { font-size:13px; vertical-align:middle; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>

<div style="display:flex">
    <div class="sidebar">
        <div class="item active" data-tab="questions">❓ 专家问题 <span class="count" id="qCount">0</span></div>
        <div class="item" data-tab="verification">🔎 待复核 <span class="count" id="vCount">0</span></div>
        <div class="item" data-tab="history">📜 我的答复历史</div>
        <div class="item" data-tab="profile">👤 专家资料</div>
    </div>

    <div class="main" id="main">
        <!-- 专家问题 -->
        <div id="tab-questions" class="card">
            <h5 style="color:#1e3a5f;margin-bottom:16px;">专家问题</h5>
            <ul class="nav nav-tabs mb-3">
                <li class="nav-item"><a class="nav-link active" data-bs-toggle="tab" href="#q-pending">待处理</a></li>
                <li class="nav-item"><a class="nav-link" data-bs-toggle="tab" href="#q-processing">进行中</a></li>
                <li class="nav-item"><a class="nav-link" data-bs-toggle="tab" href="#q-answered">已答复</a></li>
            </ul>
            <table class="table table-hover align-middle">
                <thead><tr><th>编号</th><th>标题</th><th>提问人</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>
                <tbody id="qTable"><tr><td colspan="6" class="text-center text-muted py-3">加载中...</td></tr></tbody>
            </table>
        </div>
    </div>
</div>

<!-- 答复弹窗 -->
<div class="modal fade" id="replyModal" tabindex="-1">
    <div class="modal-dialog modal-lg"><div class="modal-content">
        <div class="modal-header">
            <h5 class="modal-title">答复问题</h5>
            <button class="btn-close" data-bs-dismiss="modal"></button>
        </div>
        <div class="modal-body">
            <div class="mb-3"><strong>问题：</strong><span id="replyTitle"></span></div>
            <div class="mb-3 bg-light p-3 rounded"><strong>背景：</strong><div id="replyBg"></div></div>
            <div class="mb-3"><label class="form-label">我的答复</label>
                <textarea id="replyContent" class="form-control" rows="6" placeholder="请认真回答，引用相关知识条目..."></textarea>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-secondary btn-sm" data-bs-dismiss="modal">取消</button>
            <button class="btn btn-outline-warning btn-sm" onclick="needSupply()">要求补充材料</button>
            <button class="btn btn-primary btn-sm" onclick="submitReply()">提交答复</button>
        </div>
    </div></div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var curQid = null;

function loadQuestions(status) {
    fetch(ctx + '/api/expert/questions?status=' + (status||''))
    .then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg); return; }
        var list = (d.data && d.data.list) || [];
        if (!list.length) { document.getElementById('qTable').innerHTML = '<tr><td colspan="6" class="text-center text-muted py-3">暂无</td></tr>'; return; }
        document.getElementById('qTable').innerHTML = list.map(function(q){
            var statusMap = {TO_ACCEPT:'#ffc107',PROCESSING:'#0d6efd',NEED_SUPPLY:'#6610f2',ANSWERED:'#198754',CLOSED:'#6c757d'};
            return '<tr><td>'+q.questionNo+'</td>'
                + '<td>'+q.title+'</td>'
                + '<td>'+(q.askerName||'—')+'</td>'
                + '<td><span style="color:'+statusMap[q.status]+'">'+q.status+'</span></td>'
                + '<td>'+(q.createdAt||'—')+'</td>'
                + '<td>'
                    + '<button class="btn btn-sm btn-outline-primary" onclick="openReply('+q.qId+')">答复</button> '
                    + (q.status==='TO_ACCEPT'?'<button class="btn btn-sm btn-outline-success" onclick="acceptQ('+q.qId+')">接收</button>':'')
                + '</td></tr>';
        }).join('');
    });
}

function openReply(qid) {
    curQid = qid;
    var tabs = document.querySelectorAll('.nav-tabs .nav-link.active');
    fetch(ctx + '/api/expert/question/' + qid).then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg); return; }
        var q = d.data;
        document.getElementById('replyTitle').textContent = q.title;
        document.getElementById('replyBg').textContent = q.background || '（无）';
        document.getElementById('replyContent').value = '';
        new bootstrap.Modal(document.getElementById('replyModal')).show();
    });
}

function submitReply() {
    var content = document.getElementById('replyContent').value.trim();
    if (!content) { alert('请填写答复'); return; }
    fetch(ctx + '/api/expert/question/' + curQid + '/reply', {
        method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body: 'content=' + encodeURIComponent(content)
    }).then(r=>r.json()).then(d=>{
        alert(d.msg);
        bootstrap.Modal.getInstance(document.getElementById('replyModal')).hide();
        loadQuestions(null);
    });
}

function needSupply() {
    var reason = prompt('请说明需要补充的材料：');
    if (!reason) return;
    fetch(ctx + '/api/expert/question/' + curQid + '/need-supply', {
        method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body: 'content=' + encodeURIComponent(reason)
    }).then(r=>r.json()).then(d=>{ alert(d.msg); bootstrap.Modal.getInstance(document.getElementById('replyModal')).hide(); });
}

function acceptQ(qid) {
    fetch(ctx + '/api/expert/question/' + qid + '/accept', {method:'POST'})
    .then(r=>r.json()).then(d=>{ alert(d.msg); loadQuestions(null); });
}

loadQuestions(null);
</script>
</body>
</html>
