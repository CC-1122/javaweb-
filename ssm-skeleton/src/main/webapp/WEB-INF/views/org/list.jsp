<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>组织管理</title>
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

        /* 无权访问提示 */
        .no-perm {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
            padding:60px 20px; text-align:center; color:#666;
        }
        .no-perm .big-icon { font-size:48px; margin-bottom:16px; }
        .no-perm h2 { color:#d32f2f; margin-bottom:10px; }

        /* 组织卡片 */
        .org-list { display:flex; flex-direction:column; gap:12px; }
        .org-card {
            background:#fff; border-radius:8px; box-shadow:0 2px 8px rgba(0,0,0,.06);
            overflow:hidden; cursor:pointer; transition:box-shadow .2s;
        }
        .org-card:hover { box-shadow:0 4px 14px rgba(0,0,0,.12); }
        .org-header {
            display:flex; justify-content:space-between; align-items:center;
            padding:16px 20px;
        }
        .org-left { display:flex; align-items:center; gap:14px; flex:1; }
        .org-icon {
            width:44px; height:44px; background:#e8f5e9; color:#2e7d32;
            border-radius:10px; display:flex; align-items:center; justify-content:center;
            font-size:22px; font-weight:600;
        }
        .org-name { font-size:16px; font-weight:600; color:#333; }
        .org-type {
            display:inline-block; padding:2px 10px; border-radius:12px;
            font-size:12px; margin-left:8px;
        }
        .org-type.GOV { background:#e3f2fd; color:#1565c0; }
        .org-type.NGO { background:#fff3e0; color:#ef6c00; }
        .org-type.ENTERPRISE { background:#f3e5f5; color:#7b1fa2; }
        .org-type.OTHER { background:#eceff1; color:#546e7a; }
        .org-meta { color:#666; font-size:13px; margin-top:6px; }
        .org-meta span { margin-right:16px; }
        .org-meta .stat { color:#2e7d32; font-weight:600; }

        .status-tag {
            padding:3px 12px; border-radius:12px; font-size:12px; font-weight:500;
        }
        .status-tag.ACTIVE { background:#e8f5e9; color:#2e7d32; }
        .status-tag.INACTIVE { background:#ffebee; color:#c62828; }
        .expand-icon { margin-left:12px; color:#999; transition:transform .2s; }
        .expand-icon.open { transform:rotate(180deg); }

        /* 成员列表 */
        .members-wrap {
            border-top:1px solid #eee; background:#fafbfc;
            padding:0 20px; max-height:0; overflow:hidden;
            transition:max-height .3s ease;
        }
        .members-wrap.open { max-height:400px; padding:14px 20px; overflow-y:auto; }
        .members-title { font-size:13px; color:#1e3a5f; font-weight:600; margin-bottom:10px; }
        .member-item {
            display:flex; align-items:center; gap:10px; padding:8px 0;
            border-bottom:1px dashed #eee;
        }
        .member-item:last-child { border-bottom:none; }
        .member-avatar {
            width:34px; height:34px; border-radius:50%;
            background:#1e3a5f; color:#fff; display:flex; align-items:center;
            justify-content:center; font-size:14px; font-weight:600;
        }
        .member-info { flex:1; }
        .member-name { font-size:13px; color:#333; }
        .member-role { font-size:11px; color:#999; }

        .empty { text-align:center; color:#999; padding:60px 20px; }
        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">🏛 组织管理</a>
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
        <div class="page-title">🏛 组织管理</div>
        <div id="mainArea"><div class="empty">加载中...</div></div>
        <div class="pager" id="pager"></div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var PAGE = 1, PAGESIZE = 10;

var ROLE = '${sessionScope.LOGIN_ROLE != null ? sessionScope.LOGIN_ROLE : ""}';
var ALLOWED = ['ADMIN', 'SUPER_ADMIN', 'ORG_MGR'];

function checkPerm() {
    return ALLOWED.indexOf(ROLE) >= 0;
}

function renderNoPerm() {
    document.getElementById('mainArea').innerHTML =
        '<div class="no-perm">' +
        '<div class="big-icon">🚫</div>' +
        '<h2>无权访问</h2>' +
        '<p>您当前的角色 <b>' + ROLE + '</b> 无权查看组织管理。</p>' +
        '<p>请联系管理员，或使用有权限的账号登录。</p>' +
        '<p style="margin-top:22px"><a href="' + ctx + '/index.jsp" style="color:#2e7d32;text-decoration:none">← 返回首页</a></p>' +
        '</div>';
}

function loadOrgs() {
    if (!checkPerm()) { renderNoPerm(); document.getElementById('pager').textContent = ''; return; }

    fetch(ctx + '/api/org/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE)
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                renderOrgs(d.data);
            } else {
                document.getElementById('mainArea').innerHTML =
                    '<div class="empty">加载失败：' + (d.msg || '未知错误') + '</div>';
            }
        })
        .catch(function(e){
            document.getElementById('mainArea').innerHTML =
                '<div class="empty">网络错误：' + e.message + '</div>';
        });
}

function renderOrgs(data) {
    var box = document.getElementById('mainArea');
    if (!data.list || data.list.length === 0) {
        box.innerHTML = '<div class="empty">暂无组织数据</div>';
        document.getElementById('pager').textContent = '';
        return;
    }

    var html = '<div class="org-list">';
    data.list.forEach(function(o){
        html += '<div class="org-card" data-id="' + o.orgId + '">' +
            '<div class="org-header" onclick="toggleOrg(this)">' +
            '<div class="org-left">' +
                '<div class="org-icon">' + (o.orgName ? o.orgName.charAt(0) : 'O') + '</div>' +
                '<div>' +
                    '<div>' +
                        '<span class="org-name">' + (o.orgName || '未知组织') + '</span>' +
                        '<span class="org-type ' + (o.orgType || 'OTHER') + '">' + (o.orgType || 'OTHER') + '</span>' +
                    '</div>' +
                    '<div class="org-meta">' +
                        '<span>📋 负责人：' + (o.managerName || '-') + '</span>' +
                        '<span>👥 成员 <span class="stat">' + (o.memberCount || 0) + '</span> 人</span>' +
                    '</div>' +
                '</div>' +
            '</div>' +
            '<div style="display:flex;align-items:center">' +
                '<span class="status-tag ' + (o.status || 'INACTIVE') + '">' +
                    ((o.status === 'ACTIVE') ? '启用' : '停用') + '</span>' +
                '<span class="expand-icon">▼</span>' +
            '</div>' +
            '</div>' +
            '<div class="members-wrap" id="members-' + o.orgId + '">' +
                '<div class="members-title">组织成员</div>' +
                '<div id="memberList-' + o.orgId + '"><div style="color:#999;font-size:12px;padding:10px 0">点击加载成员...</div></div>' +
            '</div>' +
        '</div>';
    });
    html += '</div>';
    box.innerHTML = html;
    renderPager(data);
}

function toggleOrg(headerEl) {
    var card = headerEl.parentElement;
    var wrap = card.querySelector('.members-wrap');
    var icon = headerEl.querySelector('.expand-icon');
    var orgId = card.getAttribute('data-id');

    var isOpen = wrap.classList.toggle('open');
    icon.classList.toggle('open', isOpen);

    if (isOpen) {
        loadMembers(orgId);
    }
}

function loadMembers(orgId) {
    var listEl = document.getElementById('memberList-' + orgId);
    if (!listEl || listEl.getAttribute('data-loaded') === '1') return;

    fetch(ctx + '/api/org/' + orgId + '/members')
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0 && d.data) {
                if (d.data.length === 0) {
                    listEl.innerHTML = '<div style="color:#999;font-size:12px;padding:10px 0">暂无成员</div>';
                } else {
                    listEl.innerHTML = d.data.map(function(m){
                        return '<div class="member-item">' +
                            '<div class="member-avatar">' + (m.realName ? m.realName.charAt(0) : 'U') + '</div>' +
                            '<div class="member-info">' +
                                '<div class="member-name">' + (m.realName || m.username || '-') + '</div>' +
                                '<div class="member-role">' + (m.role || '-') + '</div>' +
                            '</div>' +
                        '</div>';
                    }).join('');
                }
                listEl.setAttribute('data-loaded', '1');
            } else {
                listEl.innerHTML = '<div style="color:#d32f2f;font-size:12px;padding:10px 0">加载成员失败</div>';
            }
        });
}

function renderPager(data) {
    var p = document.getElementById('pager');
    if (!data.total || data.pages <= 1) { p.textContent = '共 ' + (data.total || 0) + ' 条'; return; }
    var h = '共 ' + data.total + ' 条  ';
    h += '<button ' + (data.pageNum <= 1 ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum - 1) + ';loadOrgs()">上一页</button>';
    for (var i = 1; i <= data.pages; i++)
        h += '<button class="' + (i === data.pageNum ? 'active' : '') + '" onclick="PAGE=' + i + ';loadOrgs()">' + i + '</button>';
    h += '<button ' + (data.pageNum >= data.pages ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum + 1) + ';loadOrgs()">下一页</button>';
    p.innerHTML = h;
}

loadOrgs();
</script>
</body>
</html>
