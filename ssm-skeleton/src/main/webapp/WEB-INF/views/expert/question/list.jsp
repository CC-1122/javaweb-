<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>专家问答</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .container-main { background:#fff; border-radius:10px; padding:24px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .table thead th { background:#f0f4f8; color:#1e3a5f; font-weight:600; font-size:13px; }
        .table tbody td { font-size:13px; vertical-align:middle; }
        .status-badge { font-size:11px; padding:3px 10px; border-radius:12px; font-weight:500; }
        .status-PENDING { background:#fff3cd; color:#856404; }
        .status-ANSWERED { background:#d4edda; color:#155724; }
        .status-PROCESSING { background:#cce5ff; color:#004085; }
        .status-CLOSED { background:#e2e3e5; color:#383d41; }
        .toolbar { display:flex; gap:10px; margin-bottom:16px; align-items:center; flex-wrap:wrap; }
        .q-card {
            border:1px solid #e4e4e4; border-radius:8px; padding:14px 18px; margin-bottom:12px;
            cursor:pointer; transition:box-shadow .15s, transform .1s; background:#fff;
        }
        .q-card:hover { box-shadow:0 4px 14px rgba(30,58,95,.12); transform:translateY(-1px); }
        .q-card .q-title { font-size:15px; font-weight:600; color:#1e3a5f; }
        .q-card .q-meta { font-size:12px; color:#888; margin-top:6px; }
        .q-card .q-meta span { margin-right:14px; }
        .ask-form {
            border:1px solid #d4e6d4; background:#f6fbf6; border-radius:8px;
            padding:18px; margin-bottom:18px; display:none;
        }
        .ask-form.show { display:block; }
        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .empty { text-align:center; color:#999; padding:50px 20px; }
        .tag { font-size:11px; padding:2px 8px; border-radius:10px; margin-left:6px; }
        .tag-pending { background:#fff3cd; color:#856404; }
        .tag-answered { background:#d4edda; color:#155724; }
    </style>
</head>
<body>
<header>
    <div>
        <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
        <a style="font-weight:700;color:#a5d6a7">💡 专家问答</a>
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

<div class="container" style="max-width:960px;margin:20px auto;padding:0 16px;">
    <div class="container-main">
        <div class="toolbar">
            <h4 style="color:#1e3a5f;margin:0;">💡 专家问答</h4>
            <div style="flex:1"></div>
            <button id="toggleAskBtn" class="btn btn-sm btn-success" onclick="toggleAskForm()">➕ 提问</button>
        </div>

        <!-- 提问表单 -->
        <div id="askForm" class="ask-form">
            <h6 style="color:#2e7d32;margin-bottom:14px;">📝 新提问</h6>
            <div class="mb-3">
                <label class="form-label">问题标题 <span class="text-danger">*</span></label>
                <input type="text" class="form-control" id="f_title" maxlength="100" placeholder="简明扼要描述你的问题"/>
            </div>
            <div class="mb-3">
                <label class="form-label">详细描述 <span class="text-danger">*</span></label>
                <textarea class="form-control" id="f_content" rows="5" placeholder="详细说明背景、现象、你的疑问..."></textarea>
            </div>
            <div class="mb-3">
                <label class="form-label">期望专家（可选）</label>
                <select class="form-select" id="f_expert" style="max-width:280px;">
                    <option value="">— 不限 —</option>
                </select>
            </div>
            <div class="text-end">
                <button class="btn btn-sm btn-outline-secondary" onclick="toggleAskForm()">取消</button>
                <button class="btn btn-sm btn-success" onclick="submitQuestion()">发布问题</button>
            </div>
        </div>

        <!-- 问题列表 -->
        <div id="listBox"><div class="empty">加载中...</div></div>
        <div class="pager" id="pager"></div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;

function toggleAskForm() {
    var box = document.getElementById('askForm');
    box.classList.toggle('show');
}

function loadExperts() {
    fetch(ctx + '/api/expert/list?pageNum=1&pageSize=100').then(r=>r.json()).then(d=>{
        if (d.code !== 0) return;
        var sel = document.getElementById('f_expert');
        var list = (d.data && d.data.list) || d.data || [];
        list.forEach(function(e){
            var opt = document.createElement('option');
            opt.value = e.expertId || e.id;
            opt.textContent = e.realName || e.name;
            sel.appendChild(opt);
        });
    }).catch(function(){});
}

function loadList() {
    fetch(ctx + '/api/expert/question/list?pageNum='+PAGE+'&pageSize='+PAGESIZE)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { document.getElementById('listBox').innerHTML = '<div class="empty">加载失败: '+(d.msg||'')+'</div>'; return; }
            renderList(d.data);
        });
}

function renderList(data) {
    var list = (data && data.list) || [];
    var box = document.getElementById('listBox');
    if (!list.length) { box.innerHTML = '<div class="empty">还没有人提问，来做第一个吧 ✨</div>'; document.getElementById('pager').textContent = ''; return; }

    box.innerHTML = list.map(function(q){
        var statusLabel = { PENDING:'待答', PROCESSING:'解答中', ANSWERED:'已回答', CLOSED:'已关闭' }[q.status] || q.status;
        var statusClass = 'status-' + (q.status || 'PENDING');
        return '<div class="q-card" onclick="goDetail('+(q.questionId||q.id)+')">' +
            '<div class="q-title">' + (q.title||'（无标题）') +
                '<span class="tag '+(q.status==='ANSWERED'?'tag-answered':'tag-pending')+'">' + statusLabel + '</span>' +
            '</div>' +
            '<div class="q-meta">' +
                '<span>👤 ' + (q.askerName || '匿名') + '</span>' +
                '<span>🏅 ' + (q.expertName || '待分配') + '</span>' +
                '<span>🕐 ' + (q.createdAt || q.createTime || '—') + '</span>' +
            '</div>' +
        '</div>';
    }).join('');
    renderPager(data);
}

function renderPager(data) {
    var p = document.getElementById('pager');
    var total = data.total || 0;
    var pages = data.pages || Math.ceil(total / PAGESIZE) || 1;
    if (pages <= 1) { p.textContent = '共 '+total+' 条'; return; }
    var h = '共 '+total+' 条  ';
    h += '<button '+(PAGE<=1?'disabled':'')+' onclick="PAGE='+(PAGE-1)+';loadList()">上一页</button>';
    for (var i=1;i<=pages;i++)
        h += '<button class="'+(i===PAGE?'active':'')+'" onclick="PAGE='+i+';loadList()">'+i+'</button>';
    h += '<button '+(PAGE>=pages?'disabled':'')+' onclick="PAGE='+(PAGE+1)+';loadList()">下一页</button>';
    p.innerHTML = h;
}

function goDetail(id) {
    location.href = ctx + '/page/expert/question/detail?questionId=' + id;
}

function submitQuestion() {
    var title = document.getElementById('f_title').value.trim();
    var content = document.getElementById('f_content').value.trim();
    var expertId = document.getElementById('f_expert').value;
    if (!title) { alert('请填写标题'); return; }
    if (!content) { alert('请填写详细描述'); return; }

    var body = new URLSearchParams();
    body.set('title', title);
    body.set('content', content);
    if (expertId) body.set('expertId', expertId);

    fetch(ctx + '/api/expert/question', {
        method:'POST',
        headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body: body.toString()
    }).then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg || '提交失败'); return; }
        alert('提问成功！');
        document.getElementById('f_title').value = '';
        document.getElementById('f_content').value = '';
        document.getElementById('f_expert').value = '';
        toggleAskForm();
        PAGE = 1;
        loadList();
    });
}

loadExperts();
loadList();
</script>
</body>
</html>
