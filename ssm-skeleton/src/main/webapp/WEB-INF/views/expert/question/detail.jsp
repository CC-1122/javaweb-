<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>问题详情</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet"/>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container-main { background:#fff; border-radius:10px; padding:28px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .back-btn { display:inline-flex; align-items:center; color:#1e3a5f; text-decoration:none; font-size:13px; margin-bottom:16px; }
        .back-btn:hover { color:#2e7d32; }

        /* 问题块 */
        .q-header { border-bottom:2px solid #eef2f6; padding-bottom:16px; margin-bottom:20px; }
        .q-title { font-size:20px; font-weight:700; color:#1e3a5f; }
        .q-meta { font-size:12px; color:#888; margin-top:10px; }
        .q-meta span { margin-right:16px; }
        .status-badge { font-size:11px; padding:3px 10px; border-radius:12px; font-weight:500; }
        .status-PENDING { background:#fff3cd; color:#856404; }
        .status-ANSWERED { background:#d4edda; color:#155724; }
        .status-PROCESSING { background:#cce5ff; color:#004085; }
        .status-CLOSED { background:#e2e3e5; color:#383d41; }
        .q-content {
            background:#f8fafb; border-left:3px solid #2e7d32; padding:16px 20px;
            border-radius:0 6px 6px 0; line-height:1.8; color:#333; font-size:14px;
            white-space:pre-wrap; word-break:break-word;
        }

        /* 回答列表 */
        .section-title {
            font-size:15px; font-weight:600; color:#1e3a5f; margin:24px 0 14px;
            padding-bottom:8px; border-bottom:1px solid #eef2f6;
        }
        .reply-item {
            border:1px solid #e8ecf0; border-radius:8px; padding:16px 18px;
            margin-bottom:12px; background:#fff;
        }
        .reply-head {
            display:flex; align-items:center; gap:10px; margin-bottom:10px;
            font-size:13px; color:#555;
        }
        .reply-head .expert-name { font-weight:600; color:#1e3a5f; }
        .reply-head .expert-role {
            background:#2e7d32; color:#fff; font-size:10px; padding:2px 8px;
            border-radius:10px;
        }
        .reply-head .time { color:#999; font-size:12px; margin-left:auto; }
        .reply-body { font-size:14px; line-height:1.8; color:#333; white-space:pre-wrap; word-break:break-word; }

        /* 回答表单 */
        .reply-form {
            background:#f6fbf6; border:1px solid #d4e6d4; border-radius:8px;
            padding:20px; margin-top:8px;
        }
        .reply-form h6 { color:#2e7d32; margin-bottom:14px; }
        .login-tip {
            text-align:center; padding:30px; color:#888;
            background:#f8fafb; border-radius:8px; margin-top:8px;
        }
        .empty { text-align:center; color:#999; padding:40px 20px; font-size:13px; }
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

<div class="container" style="max-width:880px;margin:20px auto;padding:0 16px;">
    <a class="back-btn" onclick="history.back()" href="javascript:void(0)">← 返回问题列表</a>

    <div class="container-main">
        <div id="qBox">
            <div class="empty">加载中...</div>
        </div>

        <!-- 回答列表 -->
        <div id="repliesBox"></div>

        <!-- 回答表单区 -->
        <div id="replyArea"></div>
    </div>
</div>

<script>
var ctx = '${pageContext.request.contextPath}';
var params = new URLSearchParams(location.search);
var questionId = params.get('questionId');
var isLoggedIn = <%= session.getAttribute("LOGIN_USER") != null %>;

if (!questionId) {
    document.getElementById('qBox').innerHTML = '<div class="empty">缺少 questionId 参数</div>';
} else {
    loadQuestion();
}

function loadQuestion() {
    fetch(ctx + '/api/expert/question/' + questionId)
        .then(r=>r.json())
        .then(d=>{
            if (d.code !== 0) { document.getElementById('qBox').innerHTML = '<div class="empty">加载失败: '+(d.msg||'')+'</div>'; return; }
            var q = d.data || {};
            renderQuestion(q);
            renderReplies(q.replies || q.replyList || q.answers || []);
            renderReplyForm(q);
        });
}

function renderQuestion(q) {
    var statusLabel = { PENDING:'待答', PROCESSING:'解答中', ANSWERED:'已回答', CLOSED:'已关闭' }[q.status] || q.status || 'PENDING';
    var statusClass = 'status-' + (q.status || 'PENDING');
    document.getElementById('qBox').innerHTML =
        '<div class="q-header">' +
            '<div class="q-title">' + (q.title || '（无标题）') +
                '<span class="status-badge ' + statusClass + '" style="margin-left:10px;">' + statusLabel + '</span>' +
            '</div>' +
            '<div class="q-meta">' +
                '<span>👤 提问者: ' + (q.askerName || '匿名') + '</span>' +
                '<span>🕐 提问时间: ' + (q.createdAt || q.createTime || '—') + '</span>' +
                (q.expertName ? '<span>🏅 专家: ' + q.expertName + '</span>' : '') +
            '</div>' +
        '</div>' +
        '<div class="q-content">' + (q.content || q.description || '（无详细描述）') + '</div>';
}

function renderReplies(replies) {
    var box = document.getElementById('repliesBox');
    if (!replies || !replies.length) { box.innerHTML = ''; return; }

    var html = '<div class="section-title">📝 回答 ('+replies.length+')</div>';
    html += replies.map(function(r){
        return '<div class="reply-item">' +
            '<div class="reply-head">' +
                '<span class="expert-name">🏅 ' + (r.expertName || r.userName || r.name || '专家') + '</span>' +
                (r.expertTitle ? '<span class="expert-role">' + r.expertTitle + '</span>' : '') +
                '<span class="time">🕐 ' + (r.createdAt || r.createTime || '—') + '</span>' +
            '</div>' +
            '<div class="reply-body">' + (r.content || '—') + '</div>' +
        '</div>';
    }).join('');
    box.innerHTML = html;
}

function renderReplyForm(q) {
    var area = document.getElementById('replyArea');
    if (!isLoggedIn) {
        area.innerHTML = '<div class="login-tip">🔒 登录后才能回答问题 <a href="'+ctx+'/page/login">去登录</a></div>';
        return;
    }
    // 可回答状态：PENDING 或 PROCESSING
    if (q.status === 'CLOSED') {
        area.innerHTML = '<div class="login-tip">该问题已关闭，无法继续回答</div>';
        return;
    }

    area.innerHTML =
        '<div class="section-title">✨ 我来回答</div>' +
        '<div class="reply-form">' +
            '<h6>撰写回答</h6>' +
            '<div class="mb-3">' +
                '<textarea class="form-control" id="replyContent" rows="5" placeholder="请给出专业、清晰的回答..."></textarea>' +
            '</div>' +
            '<div class="text-end">' +
                '<button class="btn btn-sm btn-success" onclick="submitReply()">提交回答</button>' +
            '</div>' +
        '</div>';
}

function submitReply() {
    var content = document.getElementById('replyContent').value.trim();
    if (!content) { alert('请填写回答内容'); return; }

    fetch(ctx + '/api/expert/question/' + questionId + '/reply', {
        method:'POST',
        headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body:'content=' + encodeURIComponent(content)
    }).then(r=>r.json()).then(d=>{
        if (d.code !== 0) { alert(d.msg || '提交失败'); return; }
        alert('回答成功！');
        loadQuestion();
    });
}
</script>
</body>
</html>
