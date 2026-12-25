<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：生态社区帖子列表
    路由：GET /page/community/list（PageController.communityList）
    数据：scriptlet 取 session 的 LOGIN_USER 判断是否登录（未登录提示先登录）
    交互：输入框搜索、分类页签切换 → fetch /api/community/post/list；点击卡片进入 detail
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>生态社区</title>
    <%-- 内联样式：搜索栏、分类页签、帖子卡片、分页 --%>
    <style>
        .search-bar { display:flex; gap:10px; margin-bottom:16px; flex-wrap:wrap; }
        .search-bar input { flex:1; padding:9px 12px; border:1px solid var(--line); border-radius:6px; font-size:13px; background:var(--paper); }

        .cat-tabs { display:flex; gap:6px; margin-bottom:16px; flex-wrap:wrap; }
        .cat-tabs button {
            padding:7px 16px; border:1px solid var(--line); background:var(--paper); border-radius:20px;
            cursor:pointer; font-size:13px; color:var(--muted); transition:all .15s;
        }
        .cat-tabs button.active { background:var(--forest-700); color:#fff; border-color:var(--forest-700); }

        .empty-cat { color:var(--info); }
        .botany-cat { color:var(--forest-700); }
        .zoology-cat { color:var(--gold); }
        .ecology-cat { color:var(--info); }
        .question-cat { color:#9c27b0; }
        .discussion-cat { color:var(--muted); }

        .post-list { display:flex; flex-direction:column; gap:12px; }
        .post-card {
            background:var(--paper); border:1px solid var(--line); border-radius:8px; padding:18px 22px; box-shadow:0 2px 8px rgba(18,45,36,.05);
            cursor:pointer; transition:transform .15s, box-shadow .15s;
        }
        .post-card:hover { transform:translateY(-2px); box-shadow:0 4px 16px rgba(18,45,36,.10); }
        .post-card .title-row { display:flex; align-items:center; gap:10px; margin-bottom:8px; }
        .post-card .title { font-size:16px; font-weight:600; color:var(--forest-950); flex:1; }
        .post-card .cat-tag {
            padding:2px 10px; border-radius:10px; font-size:12px; font-weight:600; background:var(--forest-50); color:var(--muted);
        }
        .post-card .excerpt {
            color:var(--muted); font-size:13px; line-height:1.6;
            overflow:hidden; text-overflow:ellipsis; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical;
            margin-bottom:10px;
        }
        .post-card .meta {
            display:flex; gap:18px; font-size:12px; color:var(--muted); flex-wrap:wrap;
        }
        @media (max-width: 560px) {
            .post-card { padding:14px 16px; }
            .post-card .meta { gap:8px 14px; }
            .search-bar input { min-width: 0; }
        }
        .post-card .meta .author { color:var(--ink); }
        .post-card .meta span { display:flex; align-items:center; gap:4px; }
        .report-btn { margin-left:auto; padding:4px 12px; border:1px solid var(--line); border-radius:14px; background:var(--paper); color:var(--muted); cursor:pointer; font-size:12px; }
        .report-btn:hover { color:#9c2f2f; border-color:#9c2f2f; }
        .report-mask { position:fixed; inset:0; background:rgba(18,45,36,.35); display:none; align-items:center; justify-content:center; z-index:40; }
        .report-dialog { width:min(440px,92vw); background:var(--paper); border-radius:10px; padding:18px 20px; }
        .report-dialog h2 { font-size:16px; margin:0 0 10px; }
        .report-dialog textarea { width:100%; min-height:110px; padding:10px; border:1px solid var(--line); border-radius:6px; font-family:inherit; }
        .report-dialog .actions { display:flex; justify-content:flex-end; gap:8px; margin-top:12px; }
        .report-dialog .field-error { color:#9c2f2f; min-height:1.2em; font-size:13px; margin-top:6px; }
        .post-card .meta svg, .page-heading h1 svg, .btn-app svg, .loading svg { width:16px; height:16px; }
        .post-photo { width:100%; max-height:220px; object-fit:cover; border-radius:8px; margin:0 0 12px; display:block; background:var(--canvas); }

        .empty { text-align:center; color:var(--muted); padding:60px 20px; font-size:14px; background:var(--paper); border-radius:8px; }
        .loading { text-align:center; color:var(--muted); padding:40px; }

        .pager { margin-top:20px; text-align:center; font-size:13px; color:var(--muted); }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid var(--line); background:var(--paper); border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:var(--forest-700); color:#fff; border-color:var(--forest-700); }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <% Object u = session.getAttribute("LOGIN_USER"); %>
    <script>document.body.setAttribute('data-login', '<%= u != null ? "1" : "0" %>');</script>

    <%-- 页面主体：标题栏 + 搜索 + 分类 + 帖子列表 + 分页 --%>
    <main id="mainContent" role="main" class="app-main page-shell">
        <div class="page-heading">
            <div>
                <span class="eyebrow">Community</span>
                <h1><i data-lucide="messages-square"></i> 生态社区</h1>
                <p>分享观察笔记、科普内容与鉴定求助，和社区一起记录自然。</p>
            </div>
            <div class="heading-actions">
                <% if (u != null) { %>
                    <a class="btn-app" href="${pageContext.request.contextPath}/page/community/post"><i data-lucide="pencil"></i> 发帖</a>
                <% } else { %>
                    <a class="btn-app" href="${pageContext.request.contextPath}/page/login">登录后发帖</a>
                <% } %>
            </div>
        </div>

        <%-- 关键词搜索栏 --%>
        <div class="search-bar">
            <input type="text" id="keyword" placeholder="搜索帖子标题/内容..." onkeydown="if(event.key==='Enter') loadList()"/>
            <button class="btn-app" onclick="loadList()"><i data-lucide="search"></i> 搜索</button>
        </div>

        <%-- 分类页签：全部 / 观察笔记 / 科普分享 / 求鉴定 --%>
        <div class="cat-tabs" id="catTabs">
            <button data-cat="" class="active" onclick="switchCat(this,'')">全部</button>
            <button data-cat="NOTE" onclick="switchCat(this,'NOTE')">观察笔记</button>
            <button data-cat="SCIENCE" onclick="switchCat(this,'SCIENCE')">科普分享</button>
            <button data-cat="IDENTIFY_REQUEST" onclick="switchCat(this,'IDENTIFY_REQUEST')">求鉴定</button>
        </div>

        <%-- 帖子列表容器（脚本渲染） --%>
        <div class="post-list" id="list"><div class="loading"><i data-lucide="loader"></i> 加载中...</div></div>
        <div class="pager" id="pager"></div>
    </main>
    <div class="report-mask" id="reportMask">
        <form class="report-dialog" id="reportForm">
            <h2>举报这条分享</h2>
            <p>请写明举报原因。提交后由管理员在内容审核页处理。</p>
            <textarea id="reportReason" maxlength="500" placeholder="例如：内容与自然观察无关，或包含不实信息"></textarea>
            <div class="field-error" id="reportError"></div>
            <div class="actions">
                <button class="btn-app secondary" type="button" id="reportCancel">取消</button>
                <button class="btn-app" type="submit">提交举报</button>
            </div>
        </form>
    </div>

<%-- 内联脚本：加载列表、渲染卡片、生成分页 --%>
<script>
var ctx = '${pageContext.request.contextPath}';
var CATEGORY = '';
var PAGE = 1, PAGESIZE = 10;
var IS_LOGIN = document.body.getAttribute('data-login') === '1';
var reportPostId = null;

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
function icon(name) { return '<i data-lucide="' + name + '"></i>'; }
function paintIcons() { if (window.lucide) window.lucide.createIcons(); }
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
        box.innerHTML = '<div class="empty">暂无帖子，<a href="${pageContext.request.contextPath}/page/community/post" style="color:var(--forest-700)">成为第一个发帖的人吧！</a></div>';
        document.getElementById('pager').innerHTML = '';
        return;
    }
    box.innerHTML = data.list.map(function(p) {
        var photo = (/^\d+$/.test(String(p.imageFileId || '')))
            ? '<img class="post-photo" src="' + ctx + '/api/file/' + p.imageFileId + '/content" alt=""/>'
            : '';
        return '<div class="post-card" onclick="location.href=\'' + ctx + '/page/community/detail?postId=' + p.postId + '\'">' +
            photo +
            '<div class="title-row">' +
                '<div class="title">' + esc(p.title) + '</div>' +
                (p.category ? '<span class="cat-tag ' + esc(catClass(p.category)) + '">' + esc(catLabel(p.category)) + '</span>' : '') +
            '</div>' +
            '<div class="excerpt">' + esc((p.content || '').slice(0, 160)) + '</div>' +
            '<div class="meta">' +
                '<span class="author">' + icon('user') + esc(p.authorName || '匿名') + '</span>' +
                '<span>' + icon('message-circle') + (p.commentCount||0) + '</span>' +
                '<span>' + icon('thumbs-up') + (p.likeCount||0) + '</span>' +
                '<span>' + icon('clock') + Senzhi.dateText(p.createdAt) + '</span>' +
                '<button type="button" class="report-btn" onclick="reportPost(event,' + Number(p.postId) + ')">举报</button>' +
            '</div>' +
        '</div>';
    }).join('');
    paintIcons();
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

function reportPost(event, postId) {
    if (event) { event.stopPropagation(); event.preventDefault(); }
    if (!/^\d+$/.test(String(postId))) return;
    if (!IS_LOGIN) {
        location.href = ctx + '/page/login?returnUrl=' + encodeURIComponent(location.pathname + location.search);
        return;
    }
    reportPostId = postId;
    document.getElementById('reportReason').value = '';
    document.getElementById('reportError').textContent = '';
    document.getElementById('reportMask').style.display = 'flex';
}
function closeReport() { document.getElementById('reportMask').style.display = 'none'; }
document.getElementById('reportCancel').addEventListener('click', closeReport);
document.getElementById('reportMask').addEventListener('click', function (event) {
    if (event.target.id === 'reportMask') closeReport();
});
document.getElementById('reportForm').addEventListener('submit', function (event) {
    event.preventDefault();
    var reason = document.getElementById('reportReason').value.trim();
    if (!reason) { document.getElementById('reportError').textContent = '请填写举报原因'; return; }
    Senzhi.api('/api/community/post/report', { method:'POST', data:{ targetType:'POST', targetId:reportPostId, reason:reason } })
        .then(function () { closeReport(); Senzhi.toast('举报已提交，等待管理员处理'); })
        .catch(function (e) { document.getElementById('reportError').textContent = e.message; });
});

paintIcons();
loadList();
</script>
</body>
</html>
