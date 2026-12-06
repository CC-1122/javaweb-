<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>我的收藏</title>
    <style>
        .count-info { color:var(--muted); font-size:13px; }

        .species-grid {
            display:grid;
            grid-template-columns:repeat(auto-fill,minmax(220px,1fr));
            gap:14px;
        }
        .sp-card {
            background:#fff; border-radius:8px; overflow:hidden;
            box-shadow:0 2px 8px rgba(0,0,0,.06);
            transition:transform .15s, box-shadow .15s;
            position:relative;
        }
        .sp-card:hover {
            transform:translateY(-3px);
            box-shadow:0 6px 16px rgba(0,0,0,.12);
        }
        .sp-card .cover img { width:100%; height:100%; object-fit:cover; }
        .sp-card .cover {
            height:130px; background:#e0e0e0; display:flex;
            align-items:center; justify-content:center;
            color:#aaa; font-size:30px; cursor:pointer;
        }
        .sp-card .info { padding:10px 12px; }
        .sp-card .cn { font-size:14px; font-weight:600; color:var(--ink); }
        .sp-card .la { font-size:11px; color:#888; font-style:italic; margin-top:2px; }

        .sp-card .actions {
            display:flex; gap:8px; padding:8px 12px; border-top:1px solid var(--line);
        }
        .btn {
            flex:1; padding:6px 8px; border:none; border-radius:4px;
            cursor:pointer; font-size:12px; transition:background .2s;
        }
        .btn-detail { background:#e8f5e9; color:var(--forest-700); text-align:center; }
        .btn-detail:hover { background:#c8e6c9; }
        .btn-unfav { background:#ffebee; color:#c62828; }
        .btn-unfav:hover { background:#ffcdd2; }

        .empty { text-align:center; color:#999; padding:80px 20px; }
        .empty-icon { font-size:48px; margin-bottom:12px; }
        .empty h3 { color:var(--muted); margin-bottom:6px; font-weight:normal; }
        .empty a { color:var(--forest-700); text-decoration:none; font-size:13px; }

        .fav-bar { display:flex; gap:12px; align-items:center; margin-bottom:14px; flex-wrap:wrap; font-size:13px; }
        .fav-bar label { display:flex; align-items:center; gap:6px; cursor:pointer; color:var(--muted); }
        .fav-bar button { padding:5px 12px; border:1px solid var(--line); background:var(--paper); border-radius:4px; cursor:pointer; }
        .fav-bar button:disabled { color:#aaa; cursor:not-allowed; }
        .sp-card .card-check { position:absolute; top:8px; left:8px; z-index:2; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>

    <main id="mainContent" role="main" class="app-main page-shell">
        <div class="page-heading">
            <div>
                <span class="eyebrow">MY FAVORITES</span>
                <h1>我的收藏</h1>
                <p>收藏的物种集中显示在这里，可随时查看详情或取消收藏。</p>
            </div>
            <div class="heading-actions">
                <span class="count-info" id="countInfo">加载中...</span>
            </div>
        </div>

        <div class="fav-bar">
            <label><input type="checkbox" id="checkAll"/> 全选本页</label>
            <span style="color:var(--muted);">已选 <span id="selectedCount">0</span> 项</span>
            <button id="btnBatchDel" type="button" disabled>批量取消收藏</button>
        </div>

        <div class="species-grid" id="grid"><div class="empty">加载中...</div></div>
    </main>

    <script src="${pageContext.request.contextPath}/static/js/favorite-list.js"></script>
</body>
</html>
