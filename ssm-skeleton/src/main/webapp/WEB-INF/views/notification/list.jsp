<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：通知中心
    路由：GET /page/notification/list（PageController.notificationList）
    数据：无服务端属性，列表由 /api/notification/my 异步加载
    交互：单条已读（.../read）跳转目标页；全部已读（.../read-all）；未读数来自 /api/notification/unread-count
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>通知中心</title>
    <style>
        .unread-count { color:var(--danger); font-size:13px; }

        /* 通知列表 */
        .notice-list {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
            overflow:hidden;
        }
        .notice-item {
            padding:16px 20px; border-bottom:1px solid var(--line);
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
        .notice-icon.EXPERT { background:#e8f5e9; color:var(--forest-700); }

        .notice-body { flex:1; min-width:0; }
        .notice-top {
            display:flex; justify-content:space-between; align-items:center;
            margin-bottom:4px;
        }
        .notice-title {
            font-size:15px; color:#333;
            font-weight:normal;
        }
        .notice-item.unread .notice-title { font-weight:700; color:var(--forest-950); }
        .notice-type {
            font-size:11px; padding:2px 8px; border-radius:10px; margin-left:8px;
        }
        .notice-type.SYSTEM { background:#e3f2fd; color:#1565c0; }
        .notice-type.COMMENT { background:#fce4ec; color:#c2185b; }
        .notice-type.TASK { background:#fff3e0; color:#ef6c00; }
        .notice-type.EXPERT { background:#e8f5e9; color:var(--forest-700); }
    .notice-type.QUESTION { background:#e8f5e9; color:var(--forest-700); }
    .notice-type.IDENTIFY { background:#ede7f6; color:#5e35b1; }
    .notice-type.OBSERVATION { background:#e0f2f1; color:#00695c; }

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
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid var(--line); background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:var(--forest-700); color:#fff; border-color:var(--forest-700); }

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

    <%-- 页面主体：标题栏（含未读数）+ 通知列表 + 分页 --%>
    <main id="mainContent" role="main" class="app-main page-shell">
        <div class="page-heading">
            <div>
                <span class="eyebrow">NOTIFICATION CENTER</span>
                <h1>通知中心</h1>
                <p>系统、评论、任务与专家通知汇总在此，未读消息可逐条或批量标记为已读。</p>
            </div>
            <div class="heading-actions">
                <span class="unread-count" id="unreadCount">未读：0</span>
                <button class="btn-app" id="markAllBtn" onclick="markAllRead()">全部标记已读</button>
            </div>
        </div>

        <%-- 通知列表容器（脚本渲染每条通知） --%>
        <div class="notice-list" id="noticeList"><div class="empty">加载中...</div></div>
        <div class="pager" id="pager"></div>
    </main>

    <div class="toast" id="toast"></div>

<%-- 内联脚本：加载通知、未读数、标记已读、生成分页 --%>
<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;

var TYPE_ICON = {
    SYSTEM: '⚙️',
    COMMENT: '💬',
    TASK: '📋',
    EXPERT: '👨‍🔬',
    QUESTION: '💬',
    IDENTIFY: '🔍',
    OBSERVATION: '🌿'
};
var TYPE_LABEL = {
    SYSTEM: '系统',
    COMMENT: '评论',
    TASK: '任务',
    EXPERT: '专家',
    QUESTION: '专家问答',
    IDENTIFY: '识别复核',
    OBSERVATION: '观察复核'
};

function esc(s){return String(s==null?'':s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');}

function showToast(msg, isError) {
    var t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    setTimeout(function(){ t.className = 'toast'; }, 2200);
}

function refreshUnreadCount() {
    fetch(ctx + '/api/notification/unread-count')
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                var n = (d.data && d.data.unreadCount) || 0;
                var el = document.getElementById('unreadCount');
                if (el) el.textContent = '未读：' + n;
                var btn = document.getElementById('markAllBtn');
                if (btn) btn.disabled = (n === 0);
            }
        })
        .catch(function(){});
}

function loadNotices() {
    fetch(ctx + '/api/notification/my?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                renderNotices(d.data);
                refreshUnreadCount();
            } else {
                document.getElementById('noticeList').innerHTML =
                    '<div class="empty">加载失败：' + esc(d.msg || '未知错误') + '</div>';
            }
        })
        .catch(function(e){
            document.getElementById('noticeList').innerHTML =
                '<div class="empty">网络错误：' + esc(e.message) + '</div>';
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
        var nt = n.targetType || 'SYSTEM';
        var typeIcon = TYPE_ICON[nt] || '📌';
        var label = TYPE_LABEL[nt] || '系统';
        var content = n.content || '';
        var sep = content.indexOf('：');
        var title = sep > 0 ? content.slice(0, sep) : content.slice(0, 20);
        var url = '';
        if (nt === 'QUESTION' && n.targetId) url = ctx + '/page/expert/question/detail?questionId=' + n.targetId;
        else if (nt === 'IDENTIFY') url = ctx + '/page/identify/list';
        else if (nt === 'OBSERVATION') url = ctx + '/page/observation/list';
        html += '<div class="notice-item' + (n.isRead ? '' : ' unread') + '" data-id="' + esc(n.notifId) + '" onclick="markOneRead(' + esc(n.notifId) + ',\'' + url + '\')">' +
            '<div class="notice-icon ' + esc(nt) + '">' + typeIcon + '</div>' +
            '<div class="notice-body">' +
                '<div class="notice-top">' +
                    '<div>' +
                        '<span class="notice-title">' + esc(title || label) + '</span>' +
                        '<span class="notice-type ' + esc(nt) + '">' + esc(label) + '</span>' +
                    '</div>' +
                '</div>' +
                '<div class="notice-summary">' + esc(content) + '</div>' +
                '<div class="notice-time">' + esc(Senzhi.dateText(n.createdAt)) + '</div>' +
            '</div>' +
            (n.isRead ? '' : '<div class="unread-dot"></div>') +
        '</div>';
    });
    box.innerHTML = html;

    document.getElementById('unreadCount').textContent = '未读：' + unreadTotal;
    document.getElementById('markAllBtn').disabled = (unreadTotal === 0);
    renderPager(data);
}

function markOneRead(id, url) {
    fetch(ctx + '/api/notification/' + id + '/read', { method: 'POST' })
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                if (url) { location.href = url; return; }
                loadNotices();
            }
        });
}

function markAllRead() {
    fetch(ctx + '/api/notification/read-all', { method: 'POST' })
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
