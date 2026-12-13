<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：发布 / 编辑社区分享
    路由：GET /page/community/post（PageController.communityPost）
    数据：无服务端属性；URL 参数 postId 存在时为编辑模式（仅草稿/退回内容可编辑）
    交互：上传照片 → POST /api/file/upload；保存 → POST/PUT /api/community/post，再调 .../submit 提交审核
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>分享观察 - 森知社区</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：返回链接 + 标题 + 表单 --%>
<main id="mainContent" class="app-main page-shell narrow">
    <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/community/list" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回社区</a>
    <div class="page-heading"><div><span class="eyebrow">COMMUNITY EDITOR</span><h1>分享自然观察</h1><p>内容先保存为草稿，再提交审核；审核通过后才会公开显示。</p></div></div>
    <%-- 分享表单：分类、标题、正文、照片、提交按钮 --%>
    <form class="identify-form" id="postForm">
        <div class="field"><label for="category">分享分类</label><select id="category" required><option value="NOTE">观察笔记</option><option value="SCIENCE">科普分享</option><option value="IDENTIFY_REQUEST">求鉴定</option></select></div>
        <div class="field"><label for="title">标题</label><input id="title" required maxlength="100" placeholder="例如：校园银杏观察记录"/><span class="field-hint"><span id="titleCount">0</span>/100</span></div>
        <div class="field"><label for="content">正文</label><textarea id="content" required maxlength="10000" style="min-height:280px" placeholder="写下观察经过。例如：教学楼前的银杏叶已经转黄，记录叶片形状和当天天气。"></textarea><span class="field-hint">请使用纯文本，页面会统一转义输出，避免脚本注入。</span></div>
        <div class="field"><label for="photo">照片</label><input id="photo" type="file" accept="image/jpeg,image/png,image/gif,image/bmp,.jpg,.jpeg,.png,.gif,.bmp"/><span class="field-hint">上传一张观察照片。填写标题和正文后，连同照片一起提交，进入待审核。</span><img id="photoPreview" alt="照片预览" style="display:none;max-width:100%;max-height:280px;margin-top:12px;border-radius:8px;object-fit:cover"/></div>
        <div class="notice-box info"><i data-lucide="shield-check"></i><span>提交后状态为“待审核”。如果审核退回，可根据意见修改后重新提交；精确位置和敏感物种信息请勿公开。</span></div>
        <div class="field-error" id="postError" role="alert"></div>
        <div class="heading-actions"><button class="btn-app" id="publishButton" type="submit"><i data-lucide="send"></i>保存并提交审核</button><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/community/list">取消</a></div>
    </form>
</main>
<%-- 内联脚本：编辑态回填、图片预览与上传、保存并提交审核 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var title = document.getElementById('title');
    var photo = document.getElementById('photo');
    var preview = document.getElementById('photoPreview');
    var editId = new URLSearchParams(location.search).get('postId');
    var currentImageId = null;
    photo.addEventListener('change', function () {
        var file = photo.files && photo.files[0];
        if (!file) { preview.style.display = 'none'; return; }
        preview.src = URL.createObjectURL(file);
        preview.style.display = 'block';
    });
    if (editId && /^\d+$/.test(editId)) {
        Senzhi.api('/api/community/post/' + editId).then(function (data) {
            var post = data.post;
            if (['DRAFT','REJECTED'].indexOf(post.status) < 0) throw new Error('只有草稿或退回修改的内容可以编辑');
            document.getElementById('category').value = post.category;
            document.getElementById('category').disabled = true;
            title.value = post.title || ''; document.getElementById('content').value = post.content || '';
            document.getElementById('titleCount').textContent = title.value.length;
            currentImageId = post.imageFileId || null;
            if (currentImageId) {
                preview.src = (window.APP_CONTEXT || '') + '/api/file/' + currentImageId + '/content';
                preview.style.display = 'block';
            }
            document.querySelector('.page-heading h1').textContent = '编辑分享';
        }).catch(function (e) { document.getElementById('postError').textContent = e.message; document.getElementById('publishButton').disabled = true; });
    }
    title.addEventListener('input', function () { document.getElementById('titleCount').textContent = title.value.length; });
    function uploadPhoto(file) {
        if (!file) return Promise.resolve(currentImageId);
        if (file.size <= 0 || file.size > 50 * 1024 * 1024) return Promise.reject(new Error('照片不能超过 50MB'));
        var body = new FormData();
        body.append('file', file);
        body.append('bizType', 'COMMUNITY');
        return fetch((window.APP_CONTEXT || '') + '/api/file/upload', { method:'POST', body:body, headers:{ 'X-Requested-With':'XMLHttpRequest' } })
            .then(function (r) { return r.json(); })
            .then(function (d) { if (d.code !== 0) throw new Error(d.msg || '照片上传失败'); return d.data; });
    }
    document.getElementById('postForm').addEventListener('submit', function (event) {
        event.preventDefault();
        var button = document.getElementById('publishButton'), error = document.getElementById('postError');
        var data = { category:document.getElementById('category').value, title:title.value.trim(), content:document.getElementById('content').value.trim() };
        var file = photo.files && photo.files[0];
        if (!data.title || !data.content) { error.textContent = '标题和正文不能为空'; return; }
        if (!file && !currentImageId) { error.textContent = '请上传观察照片'; return; }
        error.textContent = ''; button.disabled = true;
        uploadPhoto(file).then(function (imageFileId) {
            data.imageFileId = imageFileId;
            var save = editId ? Senzhi.api('/api/community/post/' + editId, { method:'PUT', data:{ title:data.title, content:data.content, imageFileId:imageFileId } }).then(function(){return {postId:Number(editId)};})
                : Senzhi.api('/api/community/post', { method:'POST', data:data });
            return save;
        }).then(function (post) {
            return Senzhi.api('/api/community/post/' + post.postId + '/submit', { method:'POST' }).then(function () { return post; });
        }).then(function (post) {
            Senzhi.toast('分享已提交审核'); location.href = (window.APP_CONTEXT || '') + '/page/community/detail?postId=' + post.postId;
        }).catch(function (e) { error.textContent = e.message; button.disabled = false; });
    });
});
</script>
</body>
</html>
