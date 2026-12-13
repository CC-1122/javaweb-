<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：识别历史
    路由：GET /page/identify/list（PageController.identifyList）
    数据：无服务端属性，列表全部由 /api/identify/list 异步加载
    交互：筛选媒体类型/状态、查看任务详情、重试/再次识别、批量删除
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>识别历史 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 筛选栏 + 任务表格 + 分页 --%>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading">
        <div><span class="eyebrow">IDENTIFICATION HISTORY</span><h1>识别历史</h1><p>只显示当前账号的任务；重新识别会新建任务并保留原结果。</p></div>
        <div class="heading-actions"><a class="btn-app" href="${pageContext.request.contextPath}/page/identify/upload"><i data-lucide="plus"></i>新建识别</a></div>
    </div>
    <%-- 顶部筛选栏：媒体类型、任务状态 --%>
    <div class="filter-bar">
        <select id="mediaType" class="form-select" style="width:160px" aria-label="媒体类型"><option value="">全部媒体</option><option value="IMAGE">图像</option><option value="AUDIO">音频</option></select>
        <select id="status" class="form-select" style="width:160px" aria-label="任务状态"><option value="">全部状态</option><option value="PENDING">待处理</option><option value="PROCESSING">处理中</option><option value="SUCCESS">成功</option><option value="FAILED">失败</option></select>
        <button class="btn-app" id="filterButton" type="button"><i data-lucide="search"></i>查询</button>
        <button class="btn-app secondary" id="resetButton" type="button">重置</button>
    </div>
    <%-- 任务表格容器：批量操作条 + 表格 --%>
    <section class="data-panel">
        <div class="filter-bar" style="border:0;border-bottom:1px solid var(--line);border-radius:0;margin:0">
            <strong>当前页已选 <span id="selectedCount">0</span> 项</strong>
            <button class="btn btn-sm btn-outline-danger" id="batchDelete" type="button" disabled><i data-lucide="trash-2"></i>批量删除</button>
            <span class="text-muted">已有专家复核记录的任务不能删除</span>
        </div>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead><tr><th><input type="checkbox" id="selectAll" aria-label="全选本页"/></th><th>任务</th><th>媒体 / 类型</th><th>状态</th><th>提交时间</th><th>异常原因</th><th style="width:220px">操作</th></tr></thead>
                <tbody id="taskBody"><tr><td colspan="7" class="loading-state">正在读取识别任务...</td></tr></tbody>
            </table>
        </div>
    </section>
    <%-- 分页容器（由 Senzhi.pagination 渲染） --%>
    <div id="pagination"></div>
</main>
<%-- 弹层：识别任务详情与候选结果 --%>
<div class="app-modal-mask" id="detailModal">
    <div class="app-modal">
        <div class="app-modal-head"><h2 id="detailTitle">识别任务详情</h2><button type="button" data-close aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body" id="detailBody"></div>
    </div>
</div>
<%-- 公共识别结果渲染脚本 --%>
<script src="${pageContext.request.contextPath}/static/js/identify-view.js?v=mock3"></script>
<%-- 内联脚本：加载任务列表、批量删除、重试、详情弹层 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', page = 1, pageSize = 10, selected = {}, currentTasks = [];
    var typeNames = { PLANT:'植物识别', ANIMAL:'动物识别', INDIVIDUAL:'个体比对', DRONE_COUNT:'无人机计数', BIRD_VOICE:'声音辨识' };
    var statusNames = { PENDING:'待处理', PROCESSING:'处理中', SUCCESS:'成功', FAILED:'失败' };
    function query() {
        var p = new URLSearchParams({ pageNum:page, pageSize:pageSize });
        if (document.getElementById('mediaType').value) p.set('mediaType', document.getElementById('mediaType').value);
        if (document.getElementById('status').value) p.set('status', document.getElementById('status').value);
        return p.toString();
    }
    function load() {
        selected = {}; updateSelection();
        document.getElementById('taskBody').innerHTML = '<tr><td colspan="7" class="loading-state">正在加载...</td></tr>';
        Senzhi.api('/api/identify/list?' + query()).then(render).catch(function (e) {
            document.getElementById('taskBody').innerHTML = '<tr><td colspan="7" class="empty-state"></td></tr>';
            document.querySelector('#taskBody .empty-state').textContent = e.message;
        });
    }
    function render(data) {
        currentTasks = data.list || [];
        var body = document.getElementById('taskBody'); body.innerHTML = '';
        document.getElementById('selectAll').checked = false;
        if (!currentTasks.length) { body.innerHTML = '<tr><td colspan="7"><div class="empty-state"><i data-lucide="inbox"></i><h3>暂无识别记录</h3><p>调整筛选条件或新建一次识别</p></div></td></tr>'; }
        currentTasks.forEach(function (task) {
            var tr = document.createElement('tr');
            var checkTd = document.createElement('td'), check = document.createElement('input'); check.type = 'checkbox'; check.checked = !!selected[task.taskId]; check.setAttribute('aria-label', '选择任务 ' + task.taskId);
            check.addEventListener('change', function () { if (check.checked) selected[task.taskId] = true; else delete selected[task.taskId]; updateSelection(); }); checkTd.appendChild(check); tr.appendChild(checkTd);
            var id = document.createElement('td'); id.innerHTML = '<strong>#' + task.taskId + '</strong>'; tr.appendChild(id);
            var type = document.createElement('td'); type.textContent = (task.mediaType === 'AUDIO' ? '音频' : '图像') + ' / ' + (typeNames[task.subType] || task.subType); tr.appendChild(type);
            var status = document.createElement('td'), pill = document.createElement('span'); pill.className = 'status-pill ' + (task.status === 'FAILED' ? 'error' : task.status === 'SUCCESS' ? '' : 'pending'); pill.textContent = statusNames[task.status] || task.status; status.appendChild(pill); tr.appendChild(status);
            var time = document.createElement('td'); time.textContent = Senzhi.dateText(task.createdAt); tr.appendChild(time);
            var error = document.createElement('td'); error.textContent = task.errorMsg || '-'; tr.appendChild(error);
            var actions = document.createElement('td');
            var detail = actionButton('详情', 'secondary', function () { showDetail(task.taskId); }); actions.appendChild(detail);
            if (task.status === 'FAILED') actions.appendChild(actionButton('重试', 'secondary', function () { retry(task.taskId, false); }));
            else if (task.status === 'PENDING') actions.appendChild(actionButton('继续识别', 'secondary', function () { retry(task.taskId, false); }));
            else if (task.status === 'SUCCESS') actions.appendChild(actionButton('再次识别', 'secondary', function () { retry(task.taskId, true); }));
            actions.appendChild(actionButton('删除', 'danger', function () { removeTasks([task.taskId]); }));
            tr.appendChild(actions); body.appendChild(tr);
        });
        Senzhi.pagination('#pagination', data, function (p) { page = p; load(); }, function (size) { pageSize = size; page = 1; load(); });
        if (window.lucide) window.lucide.createIcons();
    }
    function actionButton(text, style, handler) {
        var b = document.createElement('button'); b.type = 'button'; b.className = 'btn btn-sm ' + (style === 'danger' ? 'btn-outline-danger' : 'btn-outline-secondary') + ' me-1'; b.textContent = text; b.addEventListener('click', handler); return b;
    }
    function updateSelection() {
        var count = Object.keys(selected).length;
        document.getElementById('selectedCount').textContent = count;
        document.getElementById('batchDelete').disabled = count === 0;
    }
    function removeTasks(ids) {
        if (!ids.length || !confirm('确认删除 ' + ids.length + ' 条识别历史？已有专家结论的任务会被保留。')) return;
        var data = new URLSearchParams(); ids.forEach(function (id) { data.append('ids', id); });
        Senzhi.api('/api/identify/task/batch-delete', { method:'POST', headers:{ 'Content-Type':'application/x-www-form-urlencoded' }, body:data.toString() })
            .then(function (result) {
                var message = '成功删除 ' + result.successCount + ' 条';
                if (result.failedItems.length) message += '，' + result.failedItems.length + ' 条未删除：' + result.failedItems.map(function(x){return '#'+x.id+' '+x.reason;}).join('；');
                Senzhi.toast(message, result.failedItems.length ? 'info' : 'success'); load();
            }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function retry(id, resubmit) {
        Senzhi.api('/api/identify/task/' + id + (resubmit ? '/resubmit' : '/retry'), { method:'POST' }).then(function (data) {
            Senzhi.toast(resubmit ? '新识别任务已完成' : '重试完成');
            load();
            document.getElementById('detailModal').classList.add('show');
            showResult(data);
        }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function showDetail(id) {
        document.getElementById('detailBody').innerHTML = '<div class="loading-state">正在读取任务详情...</div>';
        document.getElementById('detailModal').classList.add('show');
        Senzhi.api('/api/identify/task/' + id).then(showResult).catch(function (e) { document.getElementById('detailBody').textContent = e.message; });
    }
    function showResult(data) {
        document.getElementById('detailTitle').textContent = '任务 #' + data.task.taskId + ' · ' + (typeNames[data.task.subType] || data.task.subType);
        var body = document.getElementById('detailBody'); body.innerHTML = '';
        var meta = document.createElement('p'); meta.className = 'text-muted'; meta.textContent = (statusNames[data.task.status] || data.task.status) + ' · ' + Senzhi.dateText(data.task.createdAt) + ' · 调用模式 ' + data.task.invokeMode; body.appendChild(meta);
        IdentifyView.appendMedia(body, data.task);
        if (data.task.errorMsg) { var error = document.createElement('div'); error.className = 'notice-box error'; error.textContent = data.task.errorMsg; body.appendChild(error); }
        (data.results || []).forEach(function (r) {
            var item = document.createElement('article'); item.className = 'candidate';
            var h3 = document.createElement('h3'); h3.textContent = data.task.subType === 'DRONE_COUNT' ? '目标计数 · ' + r.source : '#' + r.rankNum + ' ' + (r.speciesName || '待鉴定') + (r.score == null ? '' : ' · ' + (Number(r.score) * 100).toFixed(1) + '%') + ' · ' + r.source;
            var latin = document.createElement('p'); latin.className = 'text-muted'; latin.textContent = r.latinName || ''; item.appendChild(h3); item.appendChild(latin);
            if (r.speciesId) { var a = document.createElement('a'); a.href = ctx + '/page/species/detail?speciesId=' + r.speciesId; a.textContent = '查看关联物种档案'; item.appendChild(a); }
            IdentifyView.appendResult(item, data.task, r);
            var reviews = (data.reviews || {})[r.resultId] || [];
            if (r.observationId || r.reviewBackground) {
                var context = document.createElement('p');
                context.textContent = (r.observationId ? '已保存观察 #' + r.observationId + ' ' : '') +
                    (r.reviewBackground ? '申请背景：' + r.reviewBackground : '');
                item.appendChild(context);
            }
            if (!reviews.length) {
                var status = document.createElement('p');
                status.textContent = r.reviewStatus === 'PENDING' ? '复核已申请，等待专家处理' : '尚未申请专家复核';
                item.appendChild(status);
            }
            var labels = {CONFIRM:'确认', NEED_MORE:'需要补充材料', UNCERTAIN:'暂不能确定'};
            reviews.forEach(function (entry) {
                var review = document.createElement('div');
                review.className = 'notice-box info';
                review.textContent = (entry.verifierName || '专家 #' + entry.verifierId) + ' · ' +
                    Senzhi.dateText(entry.createdAt) + ' · ' + (labels[entry.conclusion] || entry.conclusion) +
                    '　意见：' + (entry.opinion || '无');
                item.appendChild(review);
            });
            body.appendChild(item);
        });
    }
    document.getElementById('filterButton').addEventListener('click', function () { page = 1; load(); });
    document.getElementById('resetButton').addEventListener('click', function () { document.getElementById('mediaType').value = ''; document.getElementById('status').value = ''; page = 1; load(); });
    document.getElementById('selectAll').addEventListener('change', function () {
        var checked = this.checked; selected = {};
        document.querySelectorAll('#taskBody input[type=checkbox]').forEach(function (box) { box.checked = checked; });
        if (checked) currentTasks.forEach(function (t) { selected[t.taskId] = true; }); updateSelection();
    });
    document.getElementById('batchDelete').addEventListener('click', function () { removeTasks(Object.keys(selected)); });
    document.querySelector('[data-close]').addEventListener('click', function () { document.getElementById('detailModal').classList.remove('show'); });
    document.getElementById('detailModal').addEventListener('click', function (e) { if (e.target === this) this.classList.remove('show'); });
    load();
});
</script>
</body>
</html>
