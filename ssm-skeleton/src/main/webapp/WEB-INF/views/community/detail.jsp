<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：社区帖子详情
    路由：GET /page/community/detail（PageController.communityDetail）
    数据：scriptlet 取 session 的 LOGIN_USER，把登录态输出给脚本（IS_LOGIN）
    交互：/api/community/post/{id} 取帖子；点赞 POST/DELETE .../like；评论 .../comments、.../comment
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>帖子详情</title>
    <%-- 内联样式：帖子卡片、点赞、评论区 --%>
    <style>
        .post-card {
            background:var(--paper); border:1px solid var(--line); border-radius:10px; box-shadow:0 2px 12px rgba(18,45,36,.06); padding:28px; margin-bottom:20px;
        }
        .post-card .title { font-size:22px; color:var(--forest-950); margin-bottom:14px; line-height:1.4; }
        .post-card .meta {
            display:flex; gap:16px; font-size:13px; color:var(--muted); padding-bottom:14px; border-bottom:1px solid var(--line); margin-bottom:18px;
            align-items:center;
        }
        .post-card .cat-tag {
            padding:2px 10px; border-radius:10px; background:var(--forest-100); color:var(--forest-700); font-size:12px; font-weight:600;
        }
        .post-card .content {
            font-size:15px; color:var(--ink); line-height:1.9; white-space:pre-wrap; word-break:break-word;
        }
        .post-photo { width:100%; max-height:460px; object-fit:cover; border-radius:8px; margin:0 0 16px; display:block; background:var(--canvas); }
        .post-card .meta svg, .stat-tags svg, .like-btn svg, .cmt-author svg, .page-heading h1 svg, .comments-panel h3 svg, .loading svg { width:16px; height:16px; }
        .status-pill { margin-left:auto; padding:2px 10px; border-radius:10px; background:var(--canvas); color:var(--forest-700); font-size:12px; }

        .like-row {
            margin-top:22px; display:flex; align-items:center; gap:14px; padding-top:14px;
            border-top:1px solid var(--line);
        }
        .like-btn {
            padding:8px 20px; border:1px solid var(--line); background:var(--paper); border-radius:20px;
            cursor:pointer; font-size:14px; color:var(--muted); display:flex; align-items:center; gap:6px;
            transition:all .15s;
        }
        .like-btn:hover { border-color:var(--gold); color:var(--gold); }
        .like-btn.liked { background:var(--gold); color:#fff; border-color:var(--gold); }

        .stat-tags { font-size:13px; color:var(--muted); }
        .stat-tags span { margin-right:18px; }

        .comments-panel {
            background:var(--paper); border:1px solid var(--line); border-radius:10px; box-shadow:0 2px 12px rgba(18,45,36,.06); padding:24px 28px;
        }
        .comments-panel h3 { font-size:16px; color:var(--forest-950); margin-bottom:18px; }

        .comment-form { margin-bottom:22px; }
        .comment-form textarea {
            width:100%; padding:12px; border:1px solid var(--line); border-radius:6px; min-height:80px;
            font-family:inherit; font-size:13px; resize:vertical;
        }
        .comment-form textarea:focus { border-color:var(--forest-700); outline:none; }
        .comment-form .actions { display:flex; justify-content:space-between; align-items:center; margin-top:8px; }
        .comment-form .tip { color:var(--muted); font-size:12px; }

        .comment-list .cmt-item {
            padding:14px 0; border-bottom:1px solid var(--line);
        }
        .comment-list .cmt-item:last-child { border-bottom:none; }
        .cmt-item .cmt-head {
            display:flex; justify-content:space-between; margin-bottom:6px; font-size:13px;
        }
        .cmt-item .cmt-author { color:var(--forest-950); font-weight:600; }
        .cmt-item .cmt-time { color:var(--muted); font-size:12px; }
        .cmt-item .cmt-content { color:var(--ink); font-size:14px; line-height:1.7; white-space:pre-wrap; word-break:break-word; }

        .empty { text-align:center; color:var(--muted); padding:60px 20px; font-size:14px; }
        .loading { text-align:center; color:var(--muted); padding:40px; }
        .login-hint { color:var(--muted); font-size:13px; }
        .login-hint a { color:var(--forest-700); text-decoration:none; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <% Object u = session.getAttribute("LOGIN_USER"); %>

    <%-- 页面主体：标题栏 + 帖子容器 + 评论面板 --%>
    <main id="mainContent" role="main" class="app-main page-shell">
        <div class="page-heading">
            <div>
                <span class="eyebrow">Community</span>
                <h1><i data-lucide="messages-square"></i> 帖子详情</h1>
                <p>浏览帖子内容、点赞并参与评论。</p>
            </div>
            <div class="heading-actions">
                <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/community/list"><i data-lucide="arrow-left"></i> 返回列表</a>
            </div>
        </div>

        <%-- 帖子主体容器（脚本渲染标题、作者、正文、点赞数） --%>
        <div id="postArea"><div class="loading"><i data-lucide="loader"></i> 加载中...</div></div>

        <%-- 评论面板：登录才显示输入框，否则提示登录 --%>
        <div class="comments-panel" id="commentsPanel">
            <h3><i data-lucide="message-circle"></i> 评论 <span id="cmtCount" style="color:var(--muted);font-size:13px;font-weight:normal"></span></h3>

            <div id="cmtStatusHint" style="display:none;padding:12px;background:var(--canvas);border-radius:5px;text-align:center;margin-bottom:16px"></div>

            <% if (u != null) { %>
            <div class="comment-form" id="commentFormWrap">
                <textarea id="cmtInput" placeholder="写下你的评论..."></textarea>
                <div class="actions">
                    <span class="tip">请文明发言，尊重他人</span>
                    <button class="btn-app" id="cmtBtn" onclick="postComment()">发表评论</button>
                </div>
            </div>
            <% } else { %>
            <div class="comment-form" style="margin-bottom:22px">
                <div class="login-hint" style="padding:12px;background:var(--canvas);border-radius:5px;text-align:center">
                    请先 <a href="${pageContext.request.contextPath}/page/login">登录</a> 后发表评论
                </div>
            </div>
            <% } %>

            <div class="comment-list" id="cmtList"><div class="loading">加载评论...</div></div>
        </div>
    </main>

<%-- 内联脚本：加载帖子与评论、点赞、发表评论、按状态控制入口 --%>
<script>
var ctx = '${pageContext.request.contextPath}';
var POST_ID = null;
var IS_LOGIN = <%= (u != null) ? "true" : "false" %>;
var POST_STATUS_LABELS = { DRAFT:'草稿', PENDING:'待审核', REJECTED:'已退回修改', OFFLINE:'已下架' };

/** 根据帖子状态控制评论/点赞入口：仅已发布内容可评论、可点赞 */
function applyPostStatus(status) {
    var published = status === 'PUBLISHED';
    var wrap = document.getElementById('commentFormWrap');
    var hint = document.getElementById('cmtStatusHint');
    var like = document.getElementById('likeBtn');
    if (wrap) wrap.style.display = published ? '' : 'none';
    if (like) like.style.display = published ? '' : 'none';
    if (hint) {
        if (published) {
            hint.style.display = 'none';
            hint.textContent = '';
        } else {
            hint.style.display = '';
            hint.textContent = '当前帖子状态：' + (POST_STATUS_LABELS[status] || status) + '，审核通过发布后才能评论和点赞。';
        }
    }
}

function getQuery(name) {
    var m = new RegExp('[?&]' + name + '=([^&]*)').exec(location.search);
    return m ? decodeURIComponent(m[1]) : null;
}

function catLabel(cat) {
    var map = { NOTE:'观察笔记', SCIENCE:'科普分享', IDENTIFY_REQUEST:'求鉴定', BOTANY:'植物学', ZOOLOGY:'动物学', ECOLOGY:'生态学', QUESTION:'提问', DISCUSSION:'讨论' };
    return map[cat] || cat || '';
}
function icon(name) { return '<i data-lucide="' + name + '"></i>'; }
function paintIcons() { if (window.lucide) window.lucide.createIcons(); }
function statusText(status) {
    var map = { DRAFT:'草稿', PENDING:'待审核', REJECTED:'已退回', OFFLINE:'已下线', PUBLISHED:'已发布' };
    return map[status] || status || '';
}

function loadPost() {
    fetch(ctx + '/api/community/post/' + POST_ID)
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) { renderPost(d.data.post); applyPostStatus(d.data.post.status); }
            else {
                document.getElementById('postArea').innerHTML = '<div class="empty">' + esc(d.msg||'加载失败') + '</div>';
                var panel = document.getElementById('commentsPanel');
                if (panel) panel.style.display = 'none';
            }
        })
        .catch(()=>{ document.getElementById('postArea').innerHTML = '<div class="empty">网络错误</div>'; });
}

POST_ID = getQuery('postId');
if (!POST_ID) {
    document.getElementById('postArea').innerHTML = '<div class="empty">缺少 postId 参数</div>';
} else {
    loadPost();
    loadComments();
}

/** HTML 转义：帖子与评论内容不能直接拼进 innerHTML */
function esc(s) {
    return String(s == null ? '' : s)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function renderPost(post) {
    if (!post) { document.getElementById('postArea').innerHTML = '<div class="empty">帖子不存在</div>'; return; }
    var area = document.getElementById('postArea');
    var photo = (/^\d+$/.test(String(post.imageFileId || '')))
        ? '<img class="post-photo" src="' + ctx + '/api/file/' + post.imageFileId + '/content" alt="观察照片"/>'
        : '';
    var pending = post.status && post.status !== 'PUBLISHED'
        ? '<span class="status-pill">' + esc(statusText(post.status)) + '</span>' : '';
    area.innerHTML =
        '<div class="post-card">' +
            '<div class="title">' + esc(post.title) + '</div>' +
            '<div class="meta">' +
                (post.status && post.status !== 'PUBLISHED'
                    ? '<span class="cat-tag">' + esc(POST_STATUS_LABELS[post.status] || post.status) + '</span>' : '') +
                '<span class="cat-tag">' + esc(post.category ? catLabel(post.category) : '全部') + '</span>' +
                '<span>' + icon('user') + esc(post.authorName || '匿名') + '</span>' +
                '<span>' + icon('clock') + Senzhi.dateText(post.createdAt) + '</span>' +
                pending +
            '</div>' +
            photo +
            '<div class="content">' + esc(post.content || '') + '</div>' +
            '<div class="like-row">' +
                '<button class="like-btn ' + (post.liked ? 'liked' : '') + '" id="likeBtn" onclick="toggleLike()">' +
                    icon(post.liked ? 'heart' : 'heart') + ' 点赞' +
                '</button>' +
                '<div class="stat-tags">' +
                    '<span>' + icon('eye') + (post.viewCount||0) + '</span>' +
                    '<span>' + icon('message-circle') + (post.commentCount||0) + '</span>' +
                    '<span>' + icon('thumbs-up') + (post.likeCount||0) + '</span>' +
                '</div>' +
            '</div>' +
        '</div>';
    paintIcons();
}

function toggleLike() {
    if (!IS_LOGIN) { Senzhi.toast('请先登录', 'error'); return; }
    var btn = document.getElementById('likeBtn');
    var liked = btn ? btn.classList.contains('liked') : false;
    fetch(ctx + '/api/community/post/' + POST_ID + '/like', { method: liked ? 'DELETE' : 'POST' })
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) {
                // 先给按钮即时反馈，再用服务端真实状态刷新整张卡片（含点赞数）
                if (btn) {
                    btn.classList.toggle('liked');
                    var on = btn.classList.contains('liked');
                    btn.innerHTML = icon('heart') + ' 点赞';
                    paintIcons();
                }
                loadPost();
            } else {
                Senzhi.toast(d.msg || '操作失败', 'error');
            }
        })
        .catch(()=>Senzhi.toast('网络错误', 'error'));
}

function loadComments() {
    fetch(ctx + '/api/community/post/' + POST_ID + '/comments')
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) renderComments(d.data);
            else { document.getElementById('cmtList').innerHTML = '<div class="empty">加载评论失败</div>'; document.getElementById('cmtCount').textContent=''; }
        })
        .catch(()=>{ alert('操作失败'); document.getElementById('cmtList').innerHTML = '<div class="empty">网络错误</div>'; });
}

function renderComments(comments) {
    var list = comments || [];
    document.getElementById('cmtCount').textContent = '(' + list.length + ')';
    if (list.length === 0) {
        document.getElementById('cmtList').innerHTML = '<div class="empty" style="padding:30px 0">暂无评论，快来抢沙发！</div>';
        return;
    }
    document.getElementById('cmtList').innerHTML = list.map(function(c){
        return '<div class="cmt-item">' +
            '<div class="cmt-head">' +
                '<span class="cmt-author">' + icon('user') + esc(c.authorName||'匿名') + '</span>' +
                '<span class="cmt-time">' + Senzhi.dateText(c.createdAt) + '</span>' +
            '</div>' +
            '<div class="cmt-content">' + esc(c.content||'') + '</div>' +
        '</div>';
    }).join('');
    paintIcons();
}

function postComment() {
    if (!IS_LOGIN) { alert('请先登录'); return; }
    var input = document.getElementById('cmtInput');
    var content = input.value.trim();
    if (!content) { alert('评论内容不能为空'); return; }
    var btn = document.getElementById('cmtBtn');
    btn.disabled = true; btn.textContent = '发表中...';
    fetch(ctx + '/api/community/post/' + POST_ID + '/comment', {
        method:'POST',
        headers:{ 'Content-Type':'application/x-www-form-urlencoded' },
        body:'content=' + encodeURIComponent(content)
    })
    .then(r=>r.json())
    .then(d=>{
        btn.disabled = false; btn.textContent = '发表评论';
        if (d.code === 0) {
            input.value = '';
            loadComments();
            loadPost();   // 刷新帖子卡片的评论数统计
            Senzhi.toast('评论成功');
        } else {
            Senzhi.toast(d.msg || '评论失败', 'error');
        }
    })
    .catch(()=>{
        btn.disabled = false; btn.textContent = '发表评论';
        Senzhi.toast('网络错误', 'error');
    });
}
</script>
</body>
</html>
