<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <title>编辑帖子</title>
    <style>
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; margin:0; }
        .wrap { max-width:760px; margin:24px auto; padding:0 16px; }
        .panel { background:#fff; border-radius:10px; padding:24px; }
        label { display:block; margin:12px 0 6px; font-weight:600; }
        input, select, textarea { width:100%; padding:10px; border:1px solid #ddd; border-radius:5px; font-family:inherit; }
        textarea { min-height:220px; }
        .actions { margin-top:16px; display:flex; gap:10px; }
        button, .link { padding:10px 18px; border-radius:5px; border:1px solid #ddd; background:#fff; cursor:pointer; text-decoration:none; color:#333; }
        .primary { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .hint { color:#888; font-size:13px; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="wrap">
    <div class="panel">
        <h2 style="color:#1e3a5f;margin-top:0">编辑帖子</h2>
        <p class="hint" id="hint"></p>
        <label>分类</label>
        <select id="category">
            <option value="NOTE">社区动态</option>
            <option value="SCIENCE">科普</option>
            <option value="IDENTIFY_REQUEST">识别求证</option>
        </select>
        <label>标题</label>
        <input id="title" maxlength="100"/>
        <label>正文</label>
        <textarea id="content"></textarea>
        <div class="actions">
            <button onclick="save(false)">保存</button>
            <button class="primary" onclick="save(true)">提交审核</button>
            <a class="link" href="${pageContext.request.contextPath}/page/community/mine">返回</a>
        </div>
    </div>
</div>
<script src="${pageContext.request.contextPath}/js/senzhi-escape.js"></script>
<script>
var ctx = '${pageContext.request.contextPath}';
var postId = (location.search.match(/postId=(\d+)/) || [])[1];
var published = false;
if (!postId) { document.getElementById('hint').textContent = '缺少帖子编号'; }
else {
    fetch(ctx + '/api/community/post/' + postId).then(function(r){ return r.json(); }).then(function(d){
        if (d.code !== 0) { document.getElementById('hint').textContent = d.msg || '无法打开'; return; }
        var p = d.data;
        published = p.status === 'PUBLISHED';
        document.getElementById('category').value = (published && p.pendingCategory) ? p.pendingCategory : p.category;
        document.getElementById('title').value = (published && p.pendingTitle) ? p.pendingTitle : p.title;
        document.getElementById('content').value = (published && p.pendingContent) ? p.pendingContent : p.content;
        document.getElementById('hint').textContent = published
            ? '这是已发布帖子。保存后只写入待审版本，游客仍看到当前公开内容。'
            : '当前状态：' + p.status;
    });
}
function save(submit) {
    var body = new URLSearchParams();
    body.set('category', document.getElementById('category').value);
    body.set('title', document.getElementById('title').value.trim());
    body.set('content', document.getElementById('content').value.trim());
    fetch(ctx + '/api/community/post/' + postId, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: body.toString()
    }).then(function(r){ return r.json(); }).then(function(d){
        if (d.code !== 0) { alert(d.msg || '保存失败'); return; }
        if (!submit || published) { alert(d.msg || '已保存'); location.href = ctx + '/page/community/mine'; return; }
        fetch(ctx + '/api/community/post/' + postId + '/submit', { method: 'POST' })
            .then(function(r){ return r.json(); })
            .then(function(s){
                if (s.code !== 0) { alert(s.msg || '提交失败'); return; }
                alert('已提交审核');
                location.href = ctx + '/page/community/mine?status=PENDING';
            });
    });
}
</script>
</body>
</html>
