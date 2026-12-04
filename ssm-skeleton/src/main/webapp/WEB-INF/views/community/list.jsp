<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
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
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">💬 生态社区</a>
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
        <div class="top-bar">
            <h2>💬 生态社区</h2>
            <% if (u != null) { %>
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
            <button data-cat="NOTE" onclick="switchCat(this,'NOTE')">观察笔记</button>
            <button data-cat="SCIENCE" onclick="switchCat(this,'SCIENCE')">科普分享</button>
            <button data-cat="IDENTIFY_REQUEST" onclick="switchCat(this,'IDENTIFY_REQUEST')">求鉴定</button>
        </div>

        <div class="post-list" id="list"><div class="loading">🔄 加载中...</div></div>
        <div class="pager" id="pager"></div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var CATEGORY = '';
var PAGE = 1, PAGESIZE = 10;

function switchCat(btn, cat) {
    CATEGORY = cat; PAGE = 1;
    document.querySelectorAll('#catTabs button').forEach(function(b){ b.classList.remove('active'); });
    btn.classList.add('active');
    loadList();
}

function catLabel(cat) {
    var map = { NOTE:'观察笔记', SCIENCE:'科普分享', IDENTIFY_REQUEST:'求鉴定', BOTANY:'植物学', ZOOLOGY:'动物学', ECOLOGY:'生态学', QUESTION:'提问', DISCUSSION:'讨论' };
    return map[cat] || cat || '全部';
}
function catClass(cat) {
    return (cat || '').toLowerCase() + '-cat';
}

/** HTML 转义：用户输入的标题/正文不能直接拼进 innerHTML */
function esc(s) {
    return String(s == null ? '' : s)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function loadList() {
    var url = ctx + '/api/community/post/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
        + '&category=' + encodeURIComponent(CATEGORY || '')
        + '&keyword=' + encodeURIComponent(document.getElementById('keyword').value);
    fetch(url).then(r=>r.json()).then(d=>{
        if (d.code === 0) renderList(d.data);
        else { document.getElementById('list').innerHTML = '<div class="empty">加载失败: ' + esc(d.msg||'') + '</div>'; document.getElementById('pager').innerHTML = ''; }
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
        return '<div class="post-card" onclick="location.href=\'' + ctx + '/page/community/detail?postId=' + p.postId + '\'">' +
            '<div class="title-row">' +
                '<div class="title">' + esc(p.title) + '</div>' +
                (p.category ? '<span class="cat-tag ' + esc(catClass(p.category)) + '">' + esc(catLabel(p.category)) + '</span>' : '') +
            '</div>' +
            '<div class="excerpt">' + esc((p.content || '').slice(0, 160)) + '</div>' +
            '<div class="meta">' +
                '<span class="author">👤 ' + esc(p.authorName || '匿名') + '</span>' +
                '<span>👁 ' + (p.viewCount||0) + '</span>' +
                '<span>💬 ' + (p.commentCount||0) + '</span>' +
                '<span>👍 ' + (p.likeCount||0) + '</span>' +
                '<span>🕐 ' + esc(p.createTime||'-') + '</span>' +
            '</div>' +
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

loadList();
</script>
</body>
</html>
