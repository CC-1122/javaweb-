<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <title>我的帖子</title>
    <style>
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; margin:0; }
        .wrap { max-width:860px; margin:24px auto; padding:0 16px; }
        .tabs button { margin-right:8px; padding:7px 14px; border:1px solid #ddd; background:#fff; border-radius:16px; cursor:pointer; }
        .tabs button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .card { background:#fff; border-radius:8px; padding:16px; margin-top:12px; }
        .card a { color:#1e3a5f; font-weight:600; text-decoration:none; }
        .meta { color:#888; font-size:12px; margin-top:6px; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="wrap">
    <h2 style="color:#1e3a5f">我的帖子</h2>
    <div class="tabs">
        <button data-st="" class="active" onclick="switchStatus(this,'')">全部</button>
        <button data-st="DRAFT" onclick="switchStatus(this,'DRAFT')">草稿箱</button>
        <button data-st="PENDING" onclick="switchStatus(this,'PENDING')">待审核</button>
        <button data-st="PUBLISHED" onclick="switchStatus(this,'PUBLISHED')">已发布</button>
        <button data-st="REJECTED" onclick="switchStatus(this,'REJECTED')">已退回</button>
    </div>
    <div id="list"></div>
</div>
<script src="${pageContext.request.contextPath}/js/senzhi-escape.js"></script>
<script>
var ctx = '${pageContext.request.contextPath}';
var STATUS = '';
function switchStatus(btn, st) {
    STATUS = st;
    document.querySelectorAll('.tabs button').forEach(function(b){ b.classList.remove('active'); });
    btn.classList.add('active');
    loadMine();
}
function loadMine() {
    fetch(ctx + '/api/community/post/mine?status=' + encodeURIComponent(STATUS))
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code !== 0) { document.getElementById('list').innerHTML = '<div class="card">' + esc(d.msg || '加载失败') + '</div>'; return; }
            var list = (d.data && d.data.list) || [];
            if (!list.length) { document.getElementById('list').innerHTML = '<div class="card">没有帖子</div>'; return; }
            document.getElementById('list').innerHTML = list.map(function(p){
                var pending = p.hasPending === 1 ? ' · 有待审修改' : '';
                return '<div class="card"><a href="' + ctx + '/page/community/edit?postId=' + p.postId + '">' + esc(p.title) + '</a>'
                    + '<div class="meta">' + esc(p.status) + pending + '</div></div>';
            }).join('');
        });
}
var preset = (location.search.match(/status=([^&]+)/) || [])[1];
if (preset) {
    var btn = document.querySelector('.tabs button[data-st="' + decodeURIComponent(preset) + '"]');
    if (btn) switchStatus(btn, decodeURIComponent(preset));
    else loadMine();
} else {
    loadMine();
}
</script>
</body>
</html>
