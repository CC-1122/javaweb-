<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：新增 / 编辑物种样本
    路由：GET /page/sample/edit（SamplePageController.sampleEdit）
    数据：request 属性 sample（SampleView，仅编辑且传 sampleId 时有）
    交互：先上传附件拿 fileId（/api/file/upload），再保存样本（POST /api/sample 或 PUT /api/sample/{id}）
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>样本编辑 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        .panel { background:var(--paper); border:1px solid var(--line); border-radius:10px; padding:24px; box-shadow:0 2px 12px rgba(18,45,36,.06); margin-top:20px; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 编辑面板 --%>
<main id="mainContent" role="main" class="app-main page-shell narrow">
    <div class="page-heading">
        <div>
            <span class="eyebrow">Samples</span>
            <h1>${empty sample ? '➕ 新增样本' : '✏️ 编辑样本'}</h1>
            <p>上传图片或音频附件，并补全物种与采集信息。</p>
        </div>
        <div class="heading-actions">
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/page/sample/list">返回列表</a>
        </div>
    </div>

    <%-- 编辑面板：附件上传、物种、介质、采集时间、作业区 --%>
    <div class="panel">

        <div class="mb-3">
            <label class="form-label">附件（图片 / 音频）</label>
            <div class="d-flex gap-2">
                <input type="file" id="file" class="form-control" accept="image/*,audio/*"/>
                <button class="btn-app secondary" onclick="upload()">上传</button>
            </div>
            <div class="mt-2" id="preview"></div>
            <div class="form-text">先上传拿到 fileId，再保存样本；同一附件重复保存会复用同一条样本</div>
        </div>

        <div class="mb-3">
            <label class="form-label">物种</label>
            <select id="speciesId" class="form-select">
                <option value="">— 待鉴定（暂不关联）—</option>
            </select>
        </div>

        <div class="row">
            <div class="col-md-6 mb-3">
                <label class="form-label">介质类型</label>
                <select id="mediaType" class="form-select">
                    <option value="IMAGE">图像 IMAGE</option>
                    <option value="AUDIO">音频 AUDIO</option>
                </select>
            </div>
            <div class="col-md-6 mb-3">
                <label class="form-label">采集时间</label>
                <input type="datetime-local" id="collectedAt" class="form-control"/>
            </div>
        </div>

        <div class="mb-3">
            <label class="form-label">作业区 ID（可空）</label>
            <input type="number" id="workAreaId" class="form-control"/>
        </div>

        <div class="d-flex gap-2">
            <button class="btn-app" onclick="save()">保存</button>
            <c:if test="${not empty sample}">
                <button class="btn-app danger ms-auto" onclick="delThis()">删除该样本</button>
            </c:if>
        </div>
        <div class="mt-3 text-muted" style="font-size:12px;" id="tip"></div>
    </div>
</main>

<%-- 内联脚本：物种下拉、编辑回填、上传与保存、删除 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var sampleId = '${sample.sampleId}';
    var fileId = '${sample.fileId}';

    // 物种下拉（复用现有物种接口）
    fetch(ctx + '/api/species/list?pageNum=1&pageSize=200')
        .then(function (r) { return r.json(); })
        .then(function (d) {
            if (d.code !== 0) return;
            var sel = document.getElementById('speciesId');
            (d.data.list || []).forEach(function (sp) {
                var o = document.createElement('option');
                o.value = sp.speciesId;
                o.textContent = sp.cnName + (sp.latinName ? ' (' + sp.latinName + ')' : '');
                sel.appendChild(o);
            });
            if ('${sample.speciesId}') sel.value = '${sample.speciesId}';
        });

    if (sampleId) {
        document.getElementById('mediaType').value = '${sample.mediaType}';
        if ('${sample.workAreaId}') {
            document.getElementById('workAreaId').value = '${sample.workAreaId}';
        }
        if ('${sample.collectedAt}') {
            document.getElementById('collectedAt').value =
                '${sample.collectedAt}'.replace(' ', 'T').substring(0, 16);
        }
        if ('${sample.fileUrl}') {
            document.getElementById('preview').innerHTML =
                '${sample.mediaType}' === 'AUDIO'
                    ? '<audio controls src="' + ctx + '${sample.fileUrl}' + '"></audio>'
                    : '<img src="' + ctx + '${sample.fileUrl}'
                      + '" style="max-height:160px;border-radius:6px;"/>';
        }
    }

    function upload() {
        var f = document.getElementById('file').files[0];
        if (!f) { alert('请选择文件'); return; }
        var fd = new FormData();
        fd.append('file', f);
        fetch(ctx + '/api/file/upload', {
            method: 'POST',
            headers: { 'X-Requested-With': 'XMLHttpRequest' },
            body: fd
        }).then(function (r) { return r.json(); }).then(function (d) {
            if (d.code !== 0) { alert(d.msg || '上传失败'); return; }
            fileId = d.data;
            var url = URL.createObjectURL(f);
            document.getElementById('preview').innerHTML =
                f.type.indexOf('audio') === 0
                    ? '<audio controls src="' + url + '"></audio>'
                    : '<img src="' + url + '" style="max-height:160px;border-radius:6px;"/>';
            document.getElementById('tip').textContent = '上传成功，fileId=' + fileId;
            // 按文件类型自动切换介质
            document.getElementById('mediaType').value =
                f.type.indexOf('audio') === 0 ? 'AUDIO' : 'IMAGE';
        });
    }

    function save() {
        if (!fileId) { alert('请先上传附件'); return; }
        var body = 'fileId=' + encodeURIComponent(fileId)
            + '&speciesId=' + encodeURIComponent(document.getElementById('speciesId').value)
            + '&mediaType=' + encodeURIComponent(document.getElementById('mediaType').value)
            + '&workAreaId=' + encodeURIComponent(document.getElementById('workAreaId').value)
            + '&collectedAt=' + encodeURIComponent(
                document.getElementById('collectedAt').value.replace('T', ' '));
        var url = sampleId ? (ctx + '/api/sample/' + sampleId) : (ctx + '/api/sample');
        var method = sampleId ? 'PUT' : 'POST';
        fetch(url, {
            method: method,
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: body
        }).then(function (r) { return r.json(); }).then(function (d) {
            if (d.code !== 0) { alert(d.msg || '保存失败'); return; }
            alert('保存成功');
            location.href = ctx + '/page/sample/list';
        });
    }

    function delThis() {
        if (!confirm('确定删除该样本？删除后不再出现在列表与统计中。')) return;
        fetch(ctx + '/api/sample/' + sampleId, {
            method: 'DELETE',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(function (r) { return r.json(); }).then(function (d) {
            alert(d.msg || '操作完成');
            location.href = ctx + '/page/sample/list';
        });
    }
</script>
</body>
</html>
