<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>账号管理 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .panel { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:20px; }
        .toolbar { display:flex; gap:10px; flex-wrap:wrap; align-items:center; margin-bottom:14px; }
        .toolbar input, .toolbar select { height:34px; font-size:13px; }
        .badge-on { background:#e8f5e9; color:#2e7d32; }
        .badge-off { background:#ffebee; color:#c62828; }
        .role-tag { display:inline-block; font-size:11px; padding:2px 8px; border-radius:10px;
                    background:#e3f2fd; color:#1565c0; margin:2px 4px 2px 0; }
        .pager button { margin:0 3px; padding:4px 10px; border:1px solid #ddd; background:#fff; border-radius:4px; }
        .pager button:disabled { color:#bbb; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="container" style="max-width:1200px;padding:16px;">
    <div class="d-flex justify-content-between align-items-center">
        <h4 style="color:#1e3a5f;margin:0;">👥 账号管理</h4>
        <div>
            <span class="text-muted me-3">👤 ${sessionScope.LOGIN_USER.realName}</span>
            <a class="btn btn-sm btn-outline-secondary"
               href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <div class="panel">
        <div class="toolbar">
            <input type="text" id="keyword" class="form-control" style="width:220px;"
                   placeholder="账号 / 姓名"/>
            <select id="status" class="form-select" style="width:140px;">
                <option value="">全部状态</option>
                <option value="1">启用</option>
                <option value="0">禁用</option>
            </select>
            <button class="btn btn-success btn-sm" onclick="PAGE=1;loadList()">查询</button>
            <button class="btn btn-outline-secondary btn-sm" onclick="resetFilter()">重置</button>
        </div>

        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:60px;">ID</th>
                <th style="width:150px;">账号</th>
                <th style="width:120px;">姓名</th>
                <th>邮箱</th>
                <th style="width:90px;">状态</th>
                <th style="width:260px;">角色</th>
                <th style="width:260px;">操作</th>
            </tr>
            </thead>
            <tbody id="tbody"><tr><td colspan="7" class="text-muted text-center py-4">加载中…</td></tr></tbody>
        </table>
        <div class="pager text-center" id="pager" style="font-size:13px;"></div>
    </div>
</div>

<!-- 角色分配弹窗 -->
<div id="roleMask" style="display:none;position:fixed;inset:0;background:rgba(0,0,0,.4);z-index:200;">
    <div style="background:#fff;width:420px;margin:120px auto;border-radius:10px;padding:20px;">
        <h5 style="color:#1e3a5f;">分配角色 <small id="roleUser" class="text-muted"></small></h5>
        <div id="roleBox" style="margin:14px 0;"></div>
        <div class="text-end">
            <button class="btn btn-sm btn-outline-secondary" onclick="closeRole()">取消</button>
            <button class="btn btn-sm btn-success" onclick="saveRoles()">保存</button>
        </div>
    </div>
</div>

<script>
    var ctx = '${pageContext.request.contextPath}';
    var PAGE = 1, PAGESIZE = 10;
    var ROLES = [];
    var CUR_USER = null;

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    function api(url, opts) {
        return fetch(ctx + url, opts).then(function (r) { return r.json(); });
    }

    function loadRoles() {
        return api('/api/admin/user/roles').then(function (d) {
            if (d.code === 0) ROLES = d.data || [];
        });
    }

    function loadList() {
        var kw = document.getElementById('keyword').value.trim();
        var st = document.getElementById('status').value;
        var url = '/api/admin/user/list?pageNum=' + PAGE + '&pageSize=' + PAGESIZE
                + '&keyword=' + encodeURIComponent(kw)
                + (st === '' ? '' : '&status=' + st);
        api(url).then(function (d) {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            render(d.data);
        });
    }

    function render(data) {
        var tb = document.getElementById('tbody');
        if (!data.list || !data.list.length) {
            tb.innerHTML = '<tr><td colspan="7" class="text-muted text-center py-4">暂无用户</td></tr>';
            document.getElementById('pager').innerHTML = '';
            return;
        }
        tb.innerHTML = data.list.map(function (u) {
            var on = u.status === 1;
            return '<tr>' +
                '<td>' + u.userId + '</td>' +
                '<td>' + esc(u.username) + '</td>' +
                '<td>' + esc(u.realName) + '</td>' +
                '<td>' + esc(u.email || '-') + '</td>' +
                '<td><span class="badge ' + (on ? 'badge-on' : 'badge-off') + '">'
                    + (on ? '启用' : '禁用') + '</span></td>' +
                '<td id="roles_' + u.userId + '" class="text-muted" style="font-size:12px;">—</td>' +
                '<td>' +
                    '<button class="btn btn-sm ' + (on ? 'btn-outline-danger' : 'btn-outline-success') + '" ' +
                        'onclick="toggleStatus(' + u.userId + ',' + (on ? 0 : 1) + ')">'
                        + (on ? '禁用' : '启用') + '</button> ' +
                    '<button class="btn btn-sm btn-outline-primary" onclick="openRole(' + u.userId + ',\'' + esc(u.username) + '\')">角色</button> ' +
                    '<button class="btn btn-sm btn-outline-secondary" onclick="resetPwd(' + u.userId + ')">重置密码</button>' +
                '</td></tr>';
        }).join('');
        renderPager(data);
        data.list.forEach(function (u) { loadUserRoles(u.userId); });
    }

    function loadUserRoles(userId) {
        api('/api/admin/user/' + userId + '/roles').then(function (d) {
            if (d.code !== 0) return;
            var names = (d.data || []).map(function (rid) {
                var r = ROLES.filter(function (x) { return x.roleId === rid; })[0];
                return r ? r.roleName : ('#' + rid);
            });
            var el = document.getElementById('roles_' + userId);
            if (el) {
                el.innerHTML = names.length
                    ? names.map(function (n) { return '<span class="role-tag">' + esc(n) + '</span>'; }).join('')
                    : '—';
            }
        });
    }

    function renderPager(data) {
        var p = document.getElementById('pager');
        if (!data.pages || data.pages <= 1) { p.textContent = '共 ' + (data.total || 0) + ' 条'; return; }
        var h = '共 ' + data.total + ' 条  ';
        h += '<button ' + (data.pageNum <= 1 ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum - 1) + ';loadList()">上一页</button>';
        h += '<span> ' + data.pageNum + ' / ' + data.pages + ' </span>';
        h += '<button ' + (data.pageNum >= data.pages ? 'disabled' : '') + ' onclick="PAGE=' + (data.pageNum + 1) + ';loadList()">下一页</button>';
        p.innerHTML = h;
    }

    function toggleStatus(userId, status) {
        var msg = status === 1 ? '确定启用该账号？' : '确定禁用该账号？禁用后无法登录。';
        if (!confirm(msg)) return;
        var body = 'status=' + status;
        api('/api/admin/user/' + userId + '/status', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-Requested-With': 'XMLHttpRequest' },
            body: body
        }).then(function (d) {
            alert(d.msg || '操作完成');
            if (d.code === 0) loadList();
        });
    }

    function resetPwd(userId) {
        var pwd = prompt('请输入新密码（至少 6 位）');
        if (!pwd) return;
        if (!/^(?=.*[A-Za-z])(?=.*\d).{8,128}$/.test(pwd)) { alert('密码至少 8 位，且包含字母和数字'); return; }
        api('/api/admin/user/' + userId + '/reset-password', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-Requested-With': 'XMLHttpRequest' },
            body: 'newPassword=' + encodeURIComponent(pwd)
        }).then(function (d) { alert(d.msg || '操作完成'); });
    }

    function openRole(userId, username) {
        CUR_USER = userId;
        document.getElementById('roleUser').textContent = '（' + username + '）';
        api('/api/admin/user/' + userId + '/roles').then(function (d) {
            var owned = (d.code === 0 && d.data) ? d.data : [];
            document.getElementById('roleBox').innerHTML = ROLES.map(function (r) {
                var checked = owned.indexOf(r.roleId) >= 0 ? 'checked' : '';
                return '<label style="display:block;margin:6px 0;font-size:14px;">' +
                    '<input type="checkbox" class="roleChk" value="' + r.roleId + '" ' + checked + '/> ' +
                    esc(r.roleName) + ' <span class="text-muted" style="font-size:12px;">(' + esc(r.roleCode) + ')</span></label>';
            }).join('');
            document.getElementById('roleMask').style.display = 'block';
        });
    }

    function closeRole() { document.getElementById('roleMask').style.display = 'none'; }

    function saveRoles() {
        var ids = Array.prototype.slice.call(document.querySelectorAll('.roleChk:checked'))
            .map(function (c) { return c.value; });
        if (!ids.length) { alert('至少选择一个角色'); return; }
        var body = ids.map(function (i) { return 'roleIds=' + encodeURIComponent(i); }).join('&');
        api('/api/admin/user/' + CUR_USER + '/roles', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-Requested-With': 'XMLHttpRequest' },
            body: body
        }).then(function (d) {
            alert(d.msg || '操作完成');
            if (d.code === 0) { closeRole(); loadList(); }
        });
    }

    function resetFilter() {
        document.getElementById('keyword').value = '';
        document.getElementById('status').value = '';
        PAGE = 1;
        loadList();
    }

    loadRoles().then(loadList);
</script>
</body>
</html>
