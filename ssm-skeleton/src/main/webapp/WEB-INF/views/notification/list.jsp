<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>通知中心</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container { padding:24px 30px; }
        .page-title { font-size:20px; color:#1e3a5f; margin-bottom:18px; font-weight:600; }

        .toolbar {
            display:flex; justify-content:space-between; align-items:center;
            margin-bottom:14px;
        }
        .toolbar .unread-count { color:#d32f2f; font-size:13px; }
        .btn {
            padding:7px 16px; border:none; border-radius:5px; cursor:pointer;
            font-size:13px; transition:background .2s;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#1b5e20; }
        .btn-primary:disabled { background:#a5d6a7; cursor:not-allowed; }

        /* 通知列表 */
        .notice-list {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
            overflow:hidden;
        }
        .notice-item {
            padding:16px 20px; border-bottom:1px solid #f0f0f0;
            display:flex; gap:14px; transition:background .15s;
            cursor:pointer;
        }
        .notice-item:last-child { border-bottom:none; }
        .notice-item:hover { background:#fafbfc; }
        .notice-item.unread { background:#f0f7ff; }
        .notice-item.unread:hover { background:#e3f2fd; }

        .notice-icon {
            width:40px; height:40px; border-radius:50%; flex-shrink:0;
            display:flex; align-items:center; justify-content:center;
            font-size:18px;
        }
        .notice-icon.SYSTEM { background:#e3f2fd; color:#1565c0; }
        .notice-icon.COMMENT { background:#fce4ec; color:#c2185b; }
        .notice-icon.TASK { background:#fff3e0; color:#ef6c00; }
        .notice-icon.EXPERT { background:#e8f5e9; color:#2e7d32; }

        .notice-body { flex:1; min-width:0; }
        .notice-top {
            display:flex; justify-content:space-between; align-items:center;
            margin-bottom:4px;
        }
        .notice-title {
            font-size:15px; color:#333;
            font-weight:normal;
        }
        .notice-item.unread .notice-title { font-weight:700; color:#1e3a5f; }
        .notice-type {
            font-size:11px; padding:2px 8px; border-radius:10px; margin-left:8px;
        }
        .notice-type.SYSTEM { background:#e3f2fd; color:#1565c0; }
        .notice-type.COMMENT { background:#fce4ec; color:#c2185b; }
        .notice-type.TASK { background:#fff3e0; color:#ef6c00; }
        .notice-type.EXPERT { background:#e8f5e9; color:#2e7d32; }

        .notice-summary {
            font-size:13px; color:#666; line-height:1.5;
            overflow:hidden; text-overflow:ellipsis; white-space:nowrap;
        }
        .notice-time { font-size:12px; color:#999; margin-top:6px; }

        .unread-dot {
            width:8px; height:8px; border-radius:50%; background:#d32f2f;
            flex-shrink:0; align-self:center;
        }

        .empty { text-align:center; color:#999; padding:60px 20px; }
        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }

        .toast {
            position:fixed; top:60px; left:50%; transform:translateX(-50%);
            background:#323232; color:#fff; padding:10px 24px; border-radius:6px;
            font-size:14px; z-index:9999; opacity:0; transition:opacity .3s;
        }
        .toast.show { opacity:1; }
        .toast.error { background:#d32f2f; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">🔔 通知中心</a>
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

    <div class="container">
        <div class="page-title">🔔 通知中心</div>

        <div class="toolbar">
            <div class="unread-count" id="unreadCount">未读：0</div>
            <button class="btn btn-primary" id="markAllBtn" onclick="markAllRead()">全部标记已读</button>
        </div>

        <div class="notice-list" id="noticeList"><div class="empty">加载中...</div></div>
        <div class="pager" id="pager"></div>
    </div>

    <div class="toast" id="toast"></div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;

var TYPE_ICON = {
    SYSTEM: '⚙️',
    COMMENT: '💬',
    TASK: '📋',
    EXPERT: '👨‍🔬'
};

function showToast(msg, isError) {
    var t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    setTimeout(function(){ t.className = 'toast'; }, 2200);
}

function loadNotices() {
    fetch(ctx + '/api/notification/my?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                renderNotices(d.data);
            } else {
                document.getElementById('noticeList').innerHTML =
                    '<div class="empty">加载失败：' + (d.msg || '未知错误') + '</div>';
            }
        })
        .catch(function(e){
            document.getElementById('noticeList').innerHTML =
                '<div class="empty">网络错误：' + e.message + '</div>';
        });
}

function renderNotices(data) {
    var box = document.getElementById('noticeList');
    var unreadTotal = 0;
    var list = data.list || [];

    if (list.length === 0) {
        box.innerHTML = '<div class="empty">🎉 暂无通知</div>';
        document.getElementById('pager').textContent = '';
        document.getElementById('unreadCount').textContent = '未读：0';
        return;
    }

    var html = '';
    list.forEach(function(n){
        if (!n.isRead) unreadTotal++;
        var typeIcon = TYPE_ICON[n.type] || '📌';
        html += '<div class="notice-item' + (n.isRead ? '' : ' unread') + '" data-id="' + n.noticeId + '" onclick="markOneRead(' + n.noticeId + ')">' +
            '<div class="notice-icon ' + (n.type || 'SYSTEM') + '">' + typeIcon + '</div>' +
            '<div class="notice-body">' +
                '<div class="notice-top">' +
                    '<div>' +
                        '<span class="notice-title">' + (n.title || '无标题') + '</span>' +
                        '<span class="notice-type ' + (n.type || 'SYSTEM') + '">' + (n.type || 'SYSTEM') + '</span>' +
                    '</div>' +
                '</div>' +
                '<div class="notice-summary">' + (n.content || '') + '</div>' +
                '<div class="notice-time">' + (n.createTime || '') + '</div>' +
            '</div>' +
            (n.isRead ? '' : '<div class="unread-dot"></div>') +
        '</div>';
    });
    box.innerHTML = html;

    document.getElementById('unreadCount').textContent = '未读：' + unreadTotal;
    document.getElementById('markAllBtn').disabled = (unreadTotal === 0);
    renderPager(data);
}

function markOneRead(id) {
    fetch(ctx + '/api/notification/' + id + '/read', { method: 'POST' })
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                loadNotices();
            }
        });
}

function markAllRead() {
    fetch(ctx + '/api/notification/my/read-all', { method: 'POST' })
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                showToast('✅ 已全部标记为已读');
                loadNotices();
            } else {
                showToast(d.msg || '操作失败', true);
            }
        })
        .catch(function(e){ showToast('网络错误', true); });
}

function renderPager(data) {
    var p = document.getElementById('pager');
    if (!data.total || data.pages <= 1) { p.textContent = '共 ' + (data.total || 0) + ' 条'; return; }
    var h = '共 ' + data.total + ' 条  ';
    h += '<button ' + (data.pageNum <= 1 ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum - 1) + ';loadNotices()">上一页</button>';
    for (var i = 1; i <= data.pages; i++)
        h += '<button class="' + (i === data.pageNum ? 'active' : '') + '" onclick="PAGE=' + i + ';loadNotices()">' + i + '</button>';
    h += '<button ' + (data.pageNum >= data.pages ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum + 1) + ';loadNotices()">下一页</button>';
    p.innerHTML = h;
}

loadNotices();
</script>
</body>
</html>
