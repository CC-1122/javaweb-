<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>识别历史 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading">
        <div><span class="eyebrow">IDENTIFICATION HISTORY</span><h1>识别历史</h1><p>只显示当前账号的任务；重新识别会新建任务并保留原结果。</p></div>
        <div class="heading-actions"><a class="btn-app" href="${pageContext.request.contextPath}/page/identify/upload"><i data-lucide="plus"></i>新建识别</a></div>
    </div>
    <div class="filter-bar">
        <select id="mediaType" class="form-select" style="width:160px" aria-label="媒体类型"><option value="">全部媒体</option><option value="IMAGE">图像</option><option value="AUDIO">音频</option></select>
        <select id="status" class="form-select" style="width:160px" aria-label="任务状态"><option value="">全部状态</option><option value="PENDING">待处理</option><option value="PROCESSING">处理中</option><option value="SUCCESS">成功</option><option value="FAILED">失败</option><option value="ARCHIVED">已归档</option></select>
        <button class="btn-app" id="filterButton" type="button"><i data-lucide="search"></i>查询</button>
        <button class="btn-app secondary" id="resetButton" type="button">重置</button>
    </div>
    <section class="data-panel">
        <div class="filter-bar" style="border:0;border-bottom:1px solid var(--line);border-radius:0;margin:0">
            <strong>当前页已选 <span id="selectedCount">0</span> 项</strong>
            <button class="btn btn-sm btn-outline-danger" id="batchDelete" type="button" disabled><i data-lucide="trash-2"></i>批量归档</button>
            <span class="text-muted">已有专家复核记录的任务暂不归档</span>
        </div>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead><tr><th><input type="checkbox" id="selectAll" aria-label="全选本页"/></th><th>任务</th><th>媒体 / 类型</th><th>状态</th><th>提交时间</th><th>异常原因</th><th style="width:220px">操作</th></tr></thead>
                <tbody id="taskBody"><tr><td colspan="7" class="loading-state">正在读取识别任务...</td></tr></tbody>
            </table>
        </div>
    </section>
    <div id="pagination"></div>
</main>
<div class="app-modal-mask" id="detailModal">
    <div class="app-modal">
        <div class="app-modal-head"><h2 id="detailTitle">识别任务详情</h2><button type="button" data-close aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body" id="detailBody"></div>
    </div>
</div>
<script src="${pageContext.request.contextPath}/static/js/identify-view.js"></script>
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
        if (Object.keys(selected).length) Senzhi.toast('已清空上一页的选择');
        selected = {}; updateSelection();
        document.getElementById('taskBody').innerHTML = '<tr><td colspan="7" class="loading-state">正在加载...</td></tr>';
        Senzhi.api('/api/identify/list?' + query()).then(render).catch(function (e) {
            document.getElementById('taskBody').innerHTML = '<tr><td colspan="7" class="empty-state"></td></tr>';
            document.querySelector('#taskBody .empty-state').textContent = e.message;
        });
    }
    function render(data) {
        if (page > Math.max(1, data.pages)) { page = Math.max(1, data.pages); load(); return; }
        var archived = document.getElementById('status').value === 'ARCHIVED';
        document.getElementById('selectAll').disabled = archived;
        currentTasks = data.list || [];
        var body = document.getElementById('taskBody'); body.innerHTML = '';
        document.getElementById('selectAll').checked = false;
        if (!currentTasks.length) { body.innerHTML = '<tr><td colspan="7"><div class="empty-state"><i data-lucide="inbox"></i><h3>暂无识别记录</h3><p>调整筛选条件或新建一次识别</p></div></td></tr>'; }
        currentTasks.forEach(function (task) {
            var tr = document.createElement('tr');
            var checkTd = document.createElement('td'), check = document.createElement('input'); check.type = 'checkbox'; check.disabled = archived; check.checked = !!selected[task.taskId]; check.setAttribute('aria-label', '选择任务 ' + task.taskId);
            check.addEventListener('change', function () { if (check.checked) selected[task.taskId] = true; else delete selected[task.taskId]; updateSelection(); }); checkTd.appendChild(check); tr.appendChild(checkTd);
            var id = document.createElement('td'); id.innerHTML = '<strong>#' + task.taskId + '</strong>'; tr.appendChild(id);
            var type = document.createElement('td'); type.textContent = (task.mediaType === 'AUDIO' ? '音频' : '图像') + ' / ' + (typeNames[task.subType] || task.subType); tr.appendChild(type);
            var status = document.createElement('td'), pill = document.createElement('span'); pill.className = 'status-pill ' + (task.status === 'FAILED' ? 'error' : task.status === 'SUCCESS' ? '' : 'pending'); pill.textContent = statusNames[task.status] || task.status; status.appendChild(pill); tr.appendChild(status);
            var time = document.createElement('td'); time.textContent = Senzhi.dateText(task.createdAt); tr.appendChild(time);
            var error = document.createElement('td'); error.textContent = task.errorMsg || '-'; tr.appendChild(error);
            var actions = document.createElement('td');
            var detail = actionButton('详情', 'secondary', function () { showDetail(task.taskId); }); actions.appendChild(detail);
            if (!archived && task.status === 'FAILED') actions.appendChild(actionButton('重试', 'secondary', function () { retry(task.taskId, false); }));
            else if (!archived) actions.appendChild(actionButton('再次识别', 'secondary', function () { retry(task.taskId, true); }));
            if (!archived) actions.appendChild(actionButton('归档', 'danger', function () { removeTasks([task.taskId]); }));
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
        if (!ids.length || !confirm('确认归档 ' + ids.length + ' 条识别历史？已有专家结论的任务会被保留。')) return;
        var data = new URLSearchParams(); ids.forEach(function (id) { data.append('ids', id); });
        Senzhi.api('/api/identify/task/batch-delete', { method:'POST', headers:{ 'Content-Type':'application/x-www-form-urlencoded' }, body:data.toString() })
            .then(function (result) {
                var message = '已归档 ' + result.successCount + ' 条';
                if (result.failedItems.length) message += '，' + result.failedItems.length + ' 条未归档：' + result.failedItems.map(function(x){return '#'+x.id+' '+x.reason;}).join('；');
                Senzhi.toast(message, result.failedItems.length ? 'info' : 'success'); load();
            }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function retry(id, resubmit) {
        Senzhi.api('/api/identify/task/' + id + (resubmit ? '/resubmit' : '/retry'), { method:'POST' }).then(function (data) {
            Senzhi.toast(resubmit ? '新识别任务已完成' : '重试完成'); load(); showDetail(data.task.taskId);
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
        var media = document.createElement(data.task.mediaType === 'AUDIO' ? 'audio' : 'img');
        media.src = ctx + '/api/file/' + data.task.fileId + '/content';
        media.style.maxWidth = '100%'; media.controls = true; media.alt = '识别原图';
        body.appendChild(media);
        if (data.task.elapsedMillis != null) meta.textContent += ' · 耗时 ' + data.task.elapsedMillis + ' 毫秒';
        if (data.task.errorMsg) { var error = document.createElement('div'); error.className = 'notice-box error'; error.textContent = data.task.errorMsg; body.appendChild(error); }
        (data.results || []).forEach(function (r) {
            var item = document.createElement('article'); item.className = 'candidate';
            var h3 = document.createElement('h3'); h3.textContent = '#' + r.rankNum + ' ' + (r.speciesName || '待鉴定') + ' · ' + (Number(r.score || 0) * 100).toFixed(1) + '%';
            var latin = document.createElement('p'); latin.className = 'text-muted'; latin.textContent = r.latinName || ''; item.appendChild(h3); item.appendChild(latin);
            if (r.speciesId) { var a = document.createElement('a'); a.href = ctx + '/page/species/detail?speciesId=' + r.speciesId; a.textContent = '查看关联物种档案'; item.appendChild(a); }
            IdentifyView.appendResult(item, data.task, r);
            var reviews = (data.reviews || {})[r.resultId] || [];
            var review = document.createElement('div'); review.className = 'notice-box ' + (reviews.length ? 'info' : ''); review.style.marginTop = '10px';
            review.textContent = reviews.length ? '专家结论：' + reviews[0].conclusion + '；意见：' + (reviews[0].opinion || '无') + '；时间：' + Senzhi.dateText(reviews[0].createdAt)
                : r.reviewStatus === 'PENDING' ? '复核申请已提交，等待专家处理' : '尚未申请专家复核';
            item.appendChild(review); body.appendChild(item);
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
