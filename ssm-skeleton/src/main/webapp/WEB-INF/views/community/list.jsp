<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ page import="com.senzhi.entity.SysUser, com.senzhi.entity.SysRole" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>生态社区</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:1000px; margin:24px auto; padding:0 20px; }

        .top-bar { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
        .top-bar h2 { color:#1e3a5f; font-size:20px; }
        .btn {
            padding:8px 18px; border:none; border-radius:5px; cursor:pointer;
            font-size:14px; text-decoration:none; display:inline-block; text-align:center;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#256228; }

        .search-bar { display:flex; gap:10px; margin-bottom:16px; }
        .search-bar input { flex:1; padding:9px 12px; border:1px solid #ddd; border-radius:5px; font-size:13px; }
        .search-bar button { padding:9px 20px; background:#1976d2; color:#fff; border:none; border-radius:5px; cursor:pointer; font-size:13px; }

        .cat-tabs { display:flex; gap:6px; margin-bottom:16px; flex-wrap:wrap; }
        .cat-tabs button {
            padding:7px 16px; border:1px solid #ddd; background:#fff; border-radius:20px;
            cursor:pointer; font-size:13px; color:#555; transition:all .15s;
        }
        .cat-tabs button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }

        .empty-cat { color:#2196f3; }
        .botany-cat { color:#2e7d32; }
        .zoology-cat { color:#ff9800; }
        .ecology-cat { color:#1565c0; }
        .question-cat { color:#9c27b0; }
        .discussion-cat { color:#607d8b; }

        .post-list { display:flex; flex-direction:column; gap:12px; }
        .post-card {
            background:#fff; border-radius:8px; padding:18px 22px; box-shadow:0 2px 8px rgba(0,0,0,.05);
            cursor:pointer; transition:transform .15s, box-shadow .15s;
        }
        .post-card:hover { transform:translateY(-2px); box-shadow:0 4px 16px rgba(0,0,0,.1); }
        .post-card .title-row { display:flex; align-items:center; gap:10px; margin-bottom:8px; }
        .post-card .title { font-size:16px; font-weight:600; color:#1e3a5f; flex:1; }
        .post-card .cat-tag {
            padding:2px 10px; border-radius:10px; font-size:12px; font-weight:600; background:#f0f0f0; color:#555;
        }
        .post-card .excerpt {
            color:#666; font-size:13px; line-height:1.6;
            overflow:hidden; text-overflow:ellipsis; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical;
            margin-bottom:10px;
        }
        .post-card .meta {
            display:flex; gap:18px; font-size:12px; color:#999;
        }
        .post-card .meta .author { color:#555; }
        .post-card .meta span { display:flex; align-items:center; gap:3px; }

        .empty { text-align:center; color:#999; padding:60px 20px; font-size:14px; background:#fff; border-radius:8px; }
        .loading { text-align:center; color:#aaa; padding:40px; }

        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%
    SysUser loginUser = (SysUser) session.getAttribute("LOGIN_USER");
    boolean isAdmin = false;
    if (loginUser != null && loginUser.getRoles() != null) {
        for (SysRole role : loginUser.getRoles()) {
            String code = role.getRoleCode();
            if ("ADMIN".equals(code) || "SUPER_ADMIN".equals(code)) {
                isAdmin = true;
                break;
            }
        }
    }
%>

    <div class="wrap">
        <div class="top-bar">
            <h2>💬 生态社区</h2>
            <% if (loginUser != null) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/page/community/mine">我的帖子</a>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/page/community/post">✍️ 发帖</a>
            <% } else { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/page/login">登录后发帖</a>
            <% } %>
        </div>

        <div class="search-bar">
            <input type="text" id="keyword" placeholder="搜索帖子标题/内容..." onkeydown="if(event.key==='Enter') loadList()"/>
            <button onclick="loadList()">🔍 搜索</button>
        </div>

        <div class="cat-tabs" id="catTabs">
            <button data-cat="" class="active" onclick="switchCat(this,'')">全部</button>
            <button data-cat="SCIENCE" onclick="switchCat(this,'SCIENCE')">科普</button>
            <button data-cat="NOTE" onclick="switchCat(this,'NOTE')">动态</button>
            <button data-cat="IDENTIFY_REQUEST" onclick="switchCat(this,'IDENTIFY_REQUEST')">求证</button>
            <% if (isAdmin) { %>
            <button data-cat="REVIEW" onclick="switchAudit(this)">📝 待审核</button>
            <% } %>
        </div>

        <script src="${pageContext.request.contextPath}/js/senzhi-escape.js"></script>
        <div class="post-list" id="list"><div class="loading">🔄 加载中...</div></div>
        <div class="pager" id="pager"></div>
        <% if (isAdmin) { %>
        <div class="top-bar" style="margin-top:28px"><h2>待处理举报</h2></div>
        <div class="post-list" id="reportList"></div>
        <% } %>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var CATEGORY = '';
var STATUS = '';
var PAGE = 1, PAGESIZE = 10;
var IS_ADMIN = <%= isAdmin ? "true" : "false" %>;

function switchCat(btn, cat) {
    CATEGORY = cat; STATUS = ''; PAGE = 1;
    document.querySelectorAll('#catTabs button').forEach(function(b){ b.classList.remove('active'); });
    btn.classList.add('active');
    loadList();
}

function switchAudit(btn) {
    CATEGORY = ''; STATUS = 'REVIEW'; PAGE = 1;
    document.querySelectorAll('#catTabs button').forEach(function(b){ b.classList.remove('active'); });
    btn.classList.add('active');
    loadList();
}

function catLabel(cat) {
    var map = { SCIENCE:'科普', NOTE:'动态', IDENTIFY_REQUEST:'求证' };
    return map[cat] || cat || '全部';
}
function catClass(cat) {
    return (cat || '').toLowerCase() + '-cat';
}

function loadList() {
    var url = ctx + '/api/community/post/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
        + '&category=' + encodeURIComponent(CATEGORY || '')
        + '&status=' + encodeURIComponent(STATUS || '')
        + '&keyword=' + encodeURIComponent(document.getElementById('keyword').value);
    fetch(url).then(r=>r.json()).then(d=>{
        if (d.code === 0) renderList(d.data);
        else { document.getElementById('list').innerHTML = '<div class="empty">加载失败: ' + (d.msg||'') + '</div>'; document.getElementById('pager').innerHTML = ''; }
    }).catch(()=>{ alert('操作失败'); document.getElementById('list').innerHTML = '<div class="empty">网络错误</div>'; document.getElementById('pager').innerHTML = ''; });
}

function renderList(data) {
    var box = document.getElementById('list');
    if (!data.list || data.list.length === 0) {
        box.innerHTML = '<div class="empty">暂无帖子，<a href="${pageContext.request.contextPath}/page/community/post" style="color:#2e7d32">成为第一个发帖的人吧！</a></div>';
        document.getElementById('pager').innerHTML = '';
        return;
    }
    box.innerHTML = data.list.map(function(p) {
        var auditBtns = (IS_ADMIN && STATUS === 'REVIEW')
            ? '<div class="meta"><button class="btn btn-primary" onclick="auditPost(event,' + p.postId + ',1)">通过</button>'
              + '<button class="btn" style="background:#c62828;color:#fff" onclick="auditPost(event,' + p.postId + ',2)">驳回</button></div>'
            : '';
        return '<div class="post-card" onclick="location.href=\'' + ctx + '/page/community/detail?postId=' + p.postId + '\'">' +
            '<div class="title-row">' +
                '<div class="title">' + esc(p.title) + '</div>' +
                (p.category ? '<span class="cat-tag ' + catClass(p.category) + '">' + catLabel(p.category) + '</span>' : '') +
            '</div>' +
            '<div class="excerpt">' + esc((p.content || '').slice(0, 160)) + '</div>' +
            '<div class="meta">' +
                '<span class="author">👤 ' + (p.authorName || '匿名') + '</span>' +
                '<span>👁 ' + (p.viewCount||0) + '</span>' +
                '<span>💬 ' + (p.commentCount||0) + '</span>' +
                '<span>👍 ' + (p.likeCount||0) + '</span>' +
                '<span>🕐 ' + (p.createdAt || p.createTime || '-') + '</span>' +
            '</div>' + auditBtns +
        '</div>';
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

function auditPost(event, postId, pass) {
    event.stopPropagation();
    var comment = '';
    if (pass === 2) {
        comment = prompt('请填写退回原因');
        if (comment === null) return;
    }
    var body = new URLSearchParams();
    body.set('pass', String(pass));
    if (comment) body.set('comment', comment);
    fetch(ctx + '/api/community/post/' + postId + '/audit', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    }).then(function(r){ return r.json(); }).then(function(d){
        if (d.code !== 0) { alert(d.msg || '审核失败'); return; }
        loadList();
    }).catch(function(){ alert('操作失败'); });
}

function loadReports() {
    var box = document.getElementById('reportList');
    if (!box) return;
    fetch(ctx + '/api/community/post/report/list?status=0').then(function(r){ return r.json(); }).then(function(d){
        var list = d.data || [];
        if (!list.length) { box.innerHTML = '<div class="empty">没有待处理举报</div>'; return; }
        box.innerHTML = list.map(function(item){
            return '<div class="post-card"><div class="title">' + esc(item.reason) + '</div>'
                + '<div class="meta"><span>' + esc(item.targetType) + ' #' + item.targetId + '</span></div>'
                + '<div class="meta"><button class="btn btn-primary" onclick="handleReport(' + item.reportId + ',0)">记录处理</button>'
                + '<button class="btn" style="background:#c62828;color:#fff" onclick="handleReport(' + item.reportId + ',1)">下架帖子</button></div></div>';
        }).join('');
    });
}

function handleReport(reportId, offline) {
    var result = prompt(offline ? '下架原因' : '处理说明');
    if (!result) return;
    var body = new URLSearchParams();
    body.set('result', result);
    body.set('offline', String(offline));
    fetch(ctx + '/api/community/post/report/' + reportId + '/handle', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    }).then(function(r){ return r.json(); }).then(function(d){
        if (d.code !== 0) { alert(d.msg || '处理失败'); return; }
        loadReports();
        loadList();
    });
}

loadList();
if (IS_ADMIN) loadReports();
</script>
</body>
</html>
