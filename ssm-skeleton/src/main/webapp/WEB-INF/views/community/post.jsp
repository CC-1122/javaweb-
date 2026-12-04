<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>分享观察 - 森知社区</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell narrow">
    <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/community/list" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回社区</a>
    <div class="page-heading"><div><span class="eyebrow">COMMUNITY EDITOR</span><h1>分享自然观察</h1><p>内容先保存为草稿，再提交审核；审核通过后才会公开显示。</p></div></div>
    <form class="identify-form" id="postForm">
        <div class="field"><label for="category">分享分类</label><select id="category" required><option value="NOTE">观察笔记</option><option value="SCIENCE">科普分享</option><option value="IDENTIFY_REQUEST">求鉴定</option></select></div>
        <div class="field"><label for="title">标题</label><input id="title" required maxlength="100" placeholder="用一句话说明这次观察或分享"/><span class="field-hint"><span id="titleCount">0</span>/100</span></div>
        <div class="field"><label for="content">正文</label><textarea id="content" required maxlength="10000" style="min-height:280px" placeholder="记录观察时间、地点范围、物种特征和判断依据。科普内容请说明资料来源。"></textarea><span class="field-hint">请使用纯文本，页面会统一转义输出，避免脚本注入。</span></div>
        <div class="notice-box info"><i data-lucide="shield-check"></i><span>提交后状态为“待审核”。如果审核退回，可根据意见修改后重新提交；精确位置和敏感物种信息请勿公开。</span></div>
        <div class="field-error" id="postError" role="alert"></div>
        <div class="heading-actions"><button class="btn-app" id="publishButton" type="submit"><i data-lucide="send"></i>保存并提交审核</button><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/community/list">取消</a></div>
    </form>
</main>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var title = document.getElementById('title');
    var editId = new URLSearchParams(location.search).get('postId');
    if (editId && /^\d+$/.test(editId)) {
        Senzhi.api('/api/community/post/' + editId).then(function (data) {
            var post = data.post;
            if (['DRAFT','REJECTED'].indexOf(post.status) < 0) throw new Error('只有草稿或退回修改的内容可以编辑');
            document.getElementById('category').value = post.category;
            document.getElementById('category').disabled = true;
            title.value = post.title || ''; document.getElementById('content').value = post.content || '';
            document.getElementById('titleCount').textContent = title.value.length;
            document.querySelector('.page-heading h1').textContent = '编辑分享';
        }).catch(function (e) { document.getElementById('postError').textContent = e.message; document.getElementById('publishButton').disabled = true; });
    }
    title.addEventListener('input', function () { document.getElementById('titleCount').textContent = title.value.length; });
    document.getElementById('postForm').addEventListener('submit', function (event) {
        event.preventDefault();
        var button = document.getElementById('publishButton'), error = document.getElementById('postError');
        var data = { category:document.getElementById('category').value, title:title.value.trim(), content:document.getElementById('content').value.trim() };
        if (!data.title || !data.content) { error.textContent = '标题和正文不能为空'; return; }
        error.textContent = ''; button.disabled = true;
        var save = editId ? Senzhi.api('/api/community/post/' + editId, { method:'PUT', data:{ title:data.title, content:data.content } }).then(function(){return {postId:Number(editId)};})
            : Senzhi.api('/api/community/post', { method:'POST', data:data });
        save.then(function (post) {
            return Senzhi.api('/api/community/post/' + post.postId + '/submit', { method:'POST' }).then(function () { return post; });
        }).then(function (post) {
            Senzhi.toast('分享已提交审核'); location.href = (window.APP_CONTEXT || '') + '/page/community/detail?postId=' + post.postId;
        }).catch(function (e) { error.textContent = e.message; button.disabled = false; });
    });
});
</script>
</body>
</html>
