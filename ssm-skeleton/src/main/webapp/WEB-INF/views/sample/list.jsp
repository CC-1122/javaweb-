<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：物种样本列表（服务端渲染 + 分页）
    路由：GET /page/sample/list（SamplePageController.sampleList）
    数据：request 属性 page（PageInfo<SampleView>）、speciesId、unidentified、mediaType、keyword、queryString；
          session 的 LOGIN_USER（姓名与 creatorId）用于按钮权限；application 的 PLATFORM_NAME
    交互：筛选表单 GET 回填；删除/批量删除、批量关联物种走 /api/sample/**；物种下拉来自 /api/species/list
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>物种样本 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        .panel { background:var(--paper); border:1px solid var(--line); border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(18,45,36,.06); margin-top:20px; }
        .toolbar { display:flex; gap:10px; flex-wrap:wrap; align-items:center; margin-bottom:14px; }
        .toolbar input, .toolbar select { height:34px; font-size:13px; }
        .tag { font-size:11px; padding:2px 8px; border-radius:10px; }
        .tag-img { background:var(--info-soft); color:var(--info); }
        .tag-audio { background:#f3e5f5; color:#6a1b9a; }
        .tag-wait { background:var(--gold-soft); color:#8d671f; }
        .thumb { width:44px; height:44px; object-fit:cover; border-radius:4px; background:var(--line); }
        .batchbar { position:sticky; bottom:0; background:var(--paper); border-top:1px solid var(--line); padding:12px; display:flex; gap:12px; align-items:center; flex-wrap:wrap; }
        .pager a, .pager span { margin:0 4px; padding:4px 9px; border:1px solid var(--line); border-radius:4px; font-size:13px; text-decoration:none; color:var(--ink); }
        .pager span.cur { background:var(--forest-700); color:#fff; border-color:var(--forest-700); }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<!-- 当前用户与角色：用于按钮权限 -->
<c:set var="isManager"
       value="${sessionScope.LOGIN_ROLE eq 'ADMIN' or sessionScope.LOGIN_ROLE eq 'SUPER_ADMIN'
                or sessionScope.LOGIN_ROLE eq 'EXPERT'}"/>
<%-- 页面主体：标题栏 + 面板（筛选、表格、分页、批量条） --%>
<main id="mainContent" role="main" class="app-main page-shell">

    <div class="page-heading">
        <div>
            <span class="eyebrow">Samples</span>
            <h1>📦 物种样本管理</h1>
            <p>管理图像与音频样本，支持筛选、批量关联与删除。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted me-3">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app"
               href="${pageContext.request.contextPath}/page/sample/edit">➕ 新增样本</a>
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 数据面板：筛选表单 + 样本表格 + 分页 + 批量操作条 --%>
    <div class="panel">
        <!-- 筛选：GET 提交，参数进入 URL，便于返回保留 -->
        <form class="toolbar" id="filterForm" method="get"
              action="${pageContext.request.contextPath}/page/sample/list"
              onsubmit="return confirmLeave()">
            <select name="pageSize" id="pageSize" class="form-select" style="width:120px;"
                    onchange="if(confirmLeave()) document.getElementById('filterForm').submit();">
                <option value="10" ${page.pageSize eq 10 ? 'selected' : ''}>10 条/页</option>
                <option value="20" ${page.pageSize eq 20 ? 'selected' : ''}>20 条/页</option>
                <option value="50" ${page.pageSize eq 50 ? 'selected' : ''}>50 条/页</option>
            </select>
            <select name="speciesId" id="speciesId" class="form-select" style="width:190px;">
                <option value="">全部物种</option>
            </select>
            <select name="mediaType" class="form-select" style="width:120px;">
                <option value="">全部介质</option>
                <option value="IMAGE" ${mediaType eq 'IMAGE' ? 'selected' : ''}>图像</option>
                <option value="AUDIO" ${mediaType eq 'AUDIO' ? 'selected' : ''}>音频</option>
            </select>
            <label class="d-flex align-items-center gap-1" style="font-size:13px;">
                <input type="checkbox" name="unidentified" value="true"
                       ${unidentified ? 'checked' : ''}/> 只看待鉴定
            </label>
            <input type="text" name="keyword" class="form-control" style="width:180px;"
                   placeholder="物种名/文件名" value="${keyword}"/>
            <button class="btn-app" type="submit">查询</button>
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/page/sample/list">重置</a>
        </form>

        <%-- 样本表格：预览、物种、介质、采集时间、创建人、操作 --%>
        <table class="table table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:40px;"><input type="checkbox" id="chkAll"/></th>
                <th style="width:60px;">ID</th>
                <th style="width:120px;">预览</th>
                <th>物种</th>
                <th style="width:80px;">介质</th>
                <th style="width:170px;">采集时间</th>
                <th style="width:100px;">创建人</th>
                <th style="width:80px;">观察数</th>
                <th style="width:150px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${page.list}" var="s">
                <c:set var="canManage"
                       value="${isManager or s.creatorId eq sessionScope.LOGIN_USER.userId}"/>
                <tr>
                    <td><input type="checkbox" class="rowchk" value="${s.sampleId}"/></td>
                    <td>${s.sampleId}</td>
                    <td>
                        <c:choose>
                            <c:when test="${s.mediaType eq 'IMAGE' and not empty s.fileUrl}">
                                <img class="thumb"
                                     src="${pageContext.request.contextPath}<c:out value="${s.fileUrl}"/>" alt="" loading="lazy" decoding="async"/>
                            </c:when>
                            <c:when test="${s.mediaType eq 'AUDIO' and not empty s.fileUrl}">
                                <audio controls preload="none" style="height:32px;max-width:110px;"
                                       src="${pageContext.request.contextPath}<c:out value="${s.fileUrl}"/>"></audio>
                            </c:when>
                            <c:when test="${s.mediaType eq 'AUDIO'}">🎵</c:when>
                            <c:otherwise>—</c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${empty s.speciesName}">
                                <span class="tag tag-wait">待鉴定</span>
                            </c:when>
                            <c:otherwise>
                                <c:out value="${s.speciesName}"/>
                                <span class="text-muted" style="font-size:12px;"><c:out value="${s.latinName}"/></span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <span class="tag ${s.mediaType eq 'IMAGE' ? 'tag-img' : 'tag-audio'}"><c:out value="${s.mediaType}"/></span>
                    </td>
                    <td style="font-size:12px;"><c:out value="${s.collectedAtText}"/></td>
                    <td style="font-size:12px;"><c:out value="${s.creatorName}"/></td>
                    <td>${s.obsCount}</td>
                    <td>
                        <a class="btn btn-sm btn-outline-primary"
                           href="${pageContext.request.contextPath}/page/sample/edit?sampleId=${s.sampleId}">编辑</a>
                        <c:choose>
                            <c:when test="${canManage}">
                                <button class="btn btn-sm btn-outline-danger"
                                        onclick="delOne(${s.sampleId})">删除</button>
                            </c:when>
                            <c:otherwise>
                                <button class="btn btn-sm btn-outline-secondary" disabled
                                        title="只能删除本人创建的样本">删除</button>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="9" class="text-center text-muted py-4">💭 暂无样本数据</td></tr>
            </c:if>
            </tbody>
        </table>

        <%-- 分页区：链接带 queryString 以保留筛选条件 --%>
        <!-- 分页：保留筛选条件；切页前提示已选将被清空 -->
        <div class="pager text-center">
            共 ${page.total} 条，第 ${page.pageNum}/${page.pages} 页
            <c:if test="${page.pageNum > 1}">
                <a href="?pageNum=${page.pageNum - 1}${queryString}"
                   onclick="return confirmLeave()">上一页</a>
            </c:if>
            <c:forEach begin="1" end="${page.pages}" var="p">
                <c:choose>
                    <c:when test="${p eq page.pageNum}"><span class="cur">${p}</span></c:when>
                    <c:otherwise>
                        <a href="?pageNum=${p}${queryString}" onclick="return confirmLeave()">${p}</a>
                    </c:otherwise>
                </c:choose>
            </c:forEach>
            <c:if test="${page.pageNum < page.pages}">
                <a href="?pageNum=${page.pageNum + 1}${queryString}"
                   onclick="return confirmLeave()">下一页</a>
            </c:if>
        </div>

        <%-- 批量操作条：批量删除，管理员/专家还可批量关联物种 --%>
        <!-- 批量操作条 -->
        <div class="batchbar">
            <span style="font-size:13px;">已选 <b id="selCount">0</b> 项</span>
            <button id="btnBatch" class="btn-app danger" disabled onclick="batchDelete()">
                批量删除
            </button>
            <c:if test="${isManager}">
                <span class="vr mx-1" style="border-left:1px solid var(--line);height:22px;"></span>
                <select id="assignSpeciesId" class="form-select" style="width:200px;height:32px;">
                    <option value="">选择要关联的物种</option>
                </select>
                <button id="btnAssign" class="btn-app" disabled onclick="batchAssign()">
                    批量关联物种
                </button>
            </c:if>
            <span class="text-muted" style="font-size:12px;">
                未选择时不可操作；删除为逻辑删除，历史记录仍保留
            </span>
        </div>
    </div>
</main>

<%-- 内联脚本：全选、物种下拉填充、删除、批量删除与批量关联 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var PAGE_NUM = ${page.pageNum};
    var PAGE_QS = '${queryString}';

    /** 删除后：若本页被删空且不是第一页，回到上一页；否则刷新 */
    function reloadAfterDelete(removed) {
        var rows = chks().length;
        if (removed > 0 && rows - removed <= 0 && PAGE_NUM > 1) {
            location.href = '?pageNum=' + (PAGE_NUM - 1) + PAGE_QS;
        } else {
            location.reload();
        }
    }

    function chks() {
        return Array.prototype.slice.call(document.querySelectorAll('.rowchk'));
    }

    function selectedIds() {
        return chks().filter(function (c) { return c.checked; })
                     .map(function (c) { return c.value; });
    }

    function refreshBar() {
        var n = selectedIds().length;
        document.getElementById('selCount').textContent = n;
        document.getElementById('btnBatch').disabled = (n === 0);
        var btnAssign = document.getElementById('btnAssign');
        if (btnAssign) btnAssign.disabled = (n === 0);
    }

    /** 切页/改筛选前提示：已选会被清空 */
    function confirmLeave() {
        if (selectedIds().length === 0) return true;
        return confirm('切换页面或筛选条件后，已选样本将被清空，是否继续？');
    }

    document.getElementById('chkAll').addEventListener('change', function () {
        var on = this.checked;
        chks().forEach(function (c) { c.checked = on; });
        refreshBar();
    });

    chks().forEach(function (c) { c.addEventListener('change', refreshBar); });
    refreshBar();

    // 物种下拉（筛选 + 批量关联共用）
    fetch(ctx + '/api/species/list?pageNum=1&pageSize=200')
        .then(function (r) { return r.json(); })
        .then(function (d) {
            if (d.code !== 0) return;
            var list = d.data.list || [];
            var filterSel = document.getElementById('speciesId');
            var assignSel = document.getElementById('assignSpeciesId');
            list.forEach(function (sp) {
                var label = sp.cnName + (sp.latinName ? ' (' + sp.latinName + ')' : '');
                var o1 = document.createElement('option');
                o1.value = sp.speciesId; o1.textContent = label;
                filterSel.appendChild(o1);
                if (assignSel) {
                    var o2 = document.createElement('option');
                    o2.value = sp.speciesId; o2.textContent = label;
                    assignSel.appendChild(o2);
                }
            });
            filterSel.value = '${speciesId}';
        });

    function post(url, body) {
        return fetch(ctx + url, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body
        }).then(function (r) { return r.json(); });
    }

    function delOne(id) {
        if (!confirm('确定删除样本 #' + id + ' 吗？删除后不再出现在列表与统计中。')) return;
        fetch(ctx + '/api/sample/' + id, {
            method: 'DELETE',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(function (r) { return r.json(); }).then(function (d) {
            alert(d.msg || (d.code === 0 ? '删除成功' : '删除失败'));
            if (d.code === 0) reloadAfterDelete(1);
        });
    }

    function batchDelete() {
        var ids = selectedIds();
        if (!ids.length) return;
        if (!confirm('将删除 ' + ids.length + ' 条样本，删除后不再出现在列表与统计中。是否继续？')) return;
        var body = ids.map(function (i) { return 'ids=' + encodeURIComponent(i); }).join('&');
        post('/api/sample/batch-delete', body).then(function (d) {
            if (d.code !== 0) { alert(d.msg || '操作失败'); return; }
            var res = d.data;
            var msg = '成功 ' + res.successCount + ' 条';
            if (res.failedItems && res.failedItems.length) {
                msg += '\n失败 ' + res.failedItems.length + ' 条：\n';
                res.failedItems.forEach(function (f) {
                    msg += '  #' + f.id + ' ' + f.reason + '\n';
                });
            }
            alert(msg);
            reloadAfterDelete(res.successCount);
        });
    }

    function batchAssign() {
        var ids = selectedIds();
        var speciesId = document.getElementById('assignSpeciesId').value;
        if (!ids.length) { alert('请先选择样本'); return; }
        if (!speciesId) { alert('请选择要关联的物种'); return; }
        if (!confirm('将把 ' + ids.length + ' 条样本关联到所选物种，是否继续？')) return;
        var body = ids.map(function (i) { return 'ids=' + encodeURIComponent(i); }).join('&')
                 + '&speciesId=' + encodeURIComponent(speciesId);
        post('/api/sample/batch-assign', body).then(function (d) {
            alert(d.msg || (d.code === 0 ? '操作完成' : '操作失败'));
            if (d.code === 0) location.reload();
        });
    }
</script>
</body>
</html>
