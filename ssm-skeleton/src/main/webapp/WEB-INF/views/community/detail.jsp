<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>帖子详情</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:820px; margin:24px auto; padding:0 20px; }

        .back-btn {
            display:inline-block; padding:7px 16px; background:#fff; border:1px solid #ddd;
            border-radius:5px; cursor:pointer; font-size:13px; color:#333; text-decoration:none;
            margin-bottom:16px;
        }
        .back-btn:hover { background:#f0f0f0; }

        .post-card {
            background:#fff; border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.06); padding:28px; margin-bottom:20px;
        }
        .post-card .title { font-size:22px; color:#1e3a5f; margin-bottom:14px; line-height:1.4; }
        .post-card .meta {
            display:flex; gap:16px; font-size:13px; color:#888; padding-bottom:14px; border-bottom:1px solid #eee; margin-bottom:18px;
            align-items:center;
        }
        .post-card .cat-tag {
            padding:2px 10px; border-radius:10px; background:#e8f5e9; color:#2e7d32; font-size:12px; font-weight:600;
        }
        .post-card .content {
            font-size:15px; color:#333; line-height:1.9; white-space:pre-wrap; word-break:break-word;
        }

        .like-row {
            margin-top:22px; display:flex; align-items:center; gap:14px; padding-top:14px;
            border-top:1px solid #eee;
        }
        .like-btn {
            padding:8px 20px; border:1px solid #ddd; background:#fff; border-radius:20px;
            cursor:pointer; font-size:14px; color:#666; display:flex; align-items:center; gap:6px;
            transition:all .15s;
        }
        .like-btn:hover { border-color:#ff9800; color:#ff9800; }
        .like-btn.liked { background:#ff9800; color:#fff; border-color:#ff9800; }

        .stat-tags { font-size:13px; color:#999; }
        .stat-tags span { margin-right:18px; }

        .comments-panel {
            background:#fff; border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.06); padding:24px 28px;
        }
        .comments-panel h3 { font-size:16px; color:#1e3a5f; margin-bottom:18px; }

        .comment-form { margin-bottom:22px; }
        .comment-form textarea {
            width:100%; padding:12px; border:1px solid #ddd; border-radius:6px; min-height:80px;
            font-family:inherit; font-size:13px; resize:vertical;
        }
        .comment-form textarea:focus { border-color:#2e7d32; outline:none; }
        .comment-form .actions { display:flex; justify-content:space-between; align-items:center; margin-top:8px; }
        .btn {
            padding:7px 18px; border:none; border-radius:5px; cursor:pointer; font-size:13px;
            background:#2e7d32; color:#fff; text-decoration:none; display:inline-block; text-align:center;
        }
        .btn:hover { background:#256228; }
        .btn:disabled { background:#bbb; cursor:not-allowed; }
        .comment-form .tip { color:#888; font-size:12px; }

        .comment-list .cmt-item {
            padding:14px 0; border-bottom:1px solid #f5f5f5;
        }
        .comment-list .cmt-item:last-child { border-bottom:none; }
        .cmt-item .cmt-head {
            display:flex; justify-content:space-between; margin-bottom:6px; font-size:13px;
        }
        .cmt-item .cmt-author { color:#1e3a5f; font-weight:600; }
        .cmt-item .cmt-time { color:#bbb; font-size:12px; }
        .cmt-item .cmt-content { color:#333; font-size:14px; line-height:1.7; white-space:pre-wrap; word-break:break-word; }

        .empty { text-align:center; color:#999; padding:60px 20px; font-size:14px; }
        .loading { text-align:center; color:#aaa; padding:40px; }
        .login-hint { color:#888; font-size:13px; }
        .login-hint a { color:#1976d2; text-decoration:none; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a href="${pageContext.request.contextPath}/page/community/list" style="font-weight:700;color:#a5d6a7">💬 社区</a>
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
        <a class="back-btn" href="${pageContext.request.contextPath}/page/community/list">← 返回列表</a>

        <script src="${pageContext.request.contextPath}/js/senzhi-escape.js"></script>
        <div id="postArea"><div class="loading">🔄 加载中...</div></div>

        <div class="comments-panel">
            <h3>💬 评论 <span id="cmtCount" style="color:#999;font-size:13px;font-weight:normal"></span></h3>

            <% if (u != null) { %>
            <div class="comment-form">
                <textarea id="cmtInput" placeholder="写下你的评论..."></textarea>
                <div class="actions">
                    <span class="tip">请文明发言，尊重他人</span>
                    <button class="btn" id="cmtBtn" onclick="postComment()">发表评论</button>
                </div>
            </div>
            <% } else { %>
            <div class="comment-form" style="margin-bottom:22px">
                <div class="login-hint" style="padding:12px;background:#f9f9f9;border-radius:5px;text-align:center">
                    请先 <a href="${pageContext.request.contextPath}/page/login">登录</a> 后发表评论
                </div>
            </div>
            <% } %>

            <div class="comment-list" id="cmtList"><div class="loading">加载评论...</div></div>
        </div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var POST_ID = null;
var IS_LOGIN = <%= (u != null) ? "true" : "false" %>;

function getQuery(name) {
    var m = new RegExp('[?&]' + name + '=([^&]*)').exec(location.search);
    return m ? decodeURIComponent(m[1]) : null;
}

function catLabel(cat) {
    var map = { SCIENCE:'科普', NOTE:'动态', IDENTIFY_REQUEST:'求证' };
    return map[cat] || cat || '';
}

POST_ID = getQuery('postId');
if (!POST_ID) {
    document.getElementById('postArea').innerHTML = '<div class="empty">缺少 postId 参数</div>';
} else {
    // 加载帖子
    fetch(ctx + '/api/community/post/' + POST_ID)
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) renderPost(d.data);
            else document.getElementById('postArea').innerHTML = '<div class="empty">' + (d.msg||'加载失败') + '</div>';
        })
        .catch(()=>{ alert('操作失败'); document.getElementById('postArea').innerHTML = '<div class="empty">网络错误</div>'; });

    // 加载评论
    loadComments();
}

function renderPost(post) {
    if (!post) { document.getElementById('postArea').innerHTML = '<div class="empty">帖子不存在</div>'; return; }
    var area = document.getElementById('postArea');
    area.innerHTML =
        '<div class="post-card">' +
            '<div class="title">' + esc(post.title) + '</div>' +
            '<div class="meta">' +
                '<span class="cat-tag">' + (post.category ? catLabel(post.category) : '全部') + '</span>' +
                '<span>👤 作者 ' + esc(post.authorId) + '</span>' +
                '<span>🕐 ' + esc(post.createdAt || post.createTime || '-') + '</span>' +
            '</div>' +
            '<div class="content">' + esc(post.content || '') + '</div>' +
            '<div class="like-row">' +
                '<button class="like-btn ' + (post.liked ? 'liked' : '') + '" id="likeBtn" onclick="toggleLike()">' +
                    (post.liked ? '已赞' : '点赞') + ' ' + (post.likeCount || 0) +
                '</button>' +
                '<button class="like-btn" onclick="reportPost()">举报</button>' +
                '<div class="stat-tags">' +
                    '<span>👁 ' + (post.viewCount||0) + '</span>' +
                    '<span>💬 ' + (post.commentCount||0) + '</span>' +
                    '<span>👍 ' + (post.likeCount||0) + '</span>' +
                '</div>' +
            '</div>' +
        '</div>';
}

function toggleLike() {
    if (!IS_LOGIN) { alert('请先登录'); return; }
    var btn = document.getElementById('likeBtn');
    var liked = btn.classList.contains('liked');
    fetch(ctx + '/api/community/post/' + POST_ID + '/like', { method: liked ? 'DELETE' : 'POST' })
        .then(r=>r.json())
        .then(d=>{
            if (d.code === 0) location.reload();
            else alert(d.msg || '操作失败');
        })
        .catch(()=>alert('操作失败'));
}

function reportPost() {
    if (!IS_LOGIN) { alert('请先登录'); return; }
    var reason = prompt('请填写举报原因');
    if (!reason) return;
    var body = new URLSearchParams();
    body.set('postId', POST_ID);
    body.set('reason', reason);
    fetch(ctx + '/api/community/post/report', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    }).then(function(r){ return r.json(); }).then(function(d){
        alert(d.code === 0 ? '举报已提交' : (d.msg || '举报失败'));
    });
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
                '<span class="cmt-author">👤 ' + (c.authorName||'匿名') + '</span>' +
                '<span class="cmt-time">' + (c.createTime||'-') + '</span>' +
            '</div>' +
            '<div class="cmt-content">' + esc(c.content||'') + '</div>' +
        '</div>';
    }).join('');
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
            alert('✅ 评论成功');
        } else {
            alert('❌ ' + (d.msg||'评论失败'));
        }
    })
    .catch(()=>{
        btn.disabled = false; btn.textContent = '发表评论';
        alert('操作失败');
    });
}
</script>
</body>
</html>
