<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>我的收藏</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .container { padding:24px 30px; }
        .page-title { font-size:20px; color:#1e3a5f; margin-bottom:18px; font-weight:600; }

        .toolbar {
            display:flex; justify-content:space-between; align-items:center;
            margin-bottom:16px;
        }
        .toolbar .count-info { color:#666; font-size:13px; }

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
        .sp-card .cover {
            height:130px; background:#e0e0e0; display:flex;
            align-items:center; justify-content:center;
            color:#aaa; font-size:30px; cursor:pointer;
        }
        .sp-card .info { padding:10px 12px; }
        .sp-card .cn { font-size:14px; font-weight:600; color:#333; cursor:pointer; }
        .sp-card .la { font-size:11px; color:#888; font-style:italic; margin-top:2px; }

        .sp-card .actions {
            display:flex; gap:8px; padding:8px 12px; border-top:1px solid #f0f0f0;
        }
        .btn {
            flex:1; padding:6px 8px; border:none; border-radius:4px;
            cursor:pointer; font-size:12px; transition:background .2s;
        }
        .btn-detail { background:#e8f5e9; color:#2e7d32; }
        .btn-detail:hover { background:#c8e6c9; }
        .btn-unfav { background:#ffebee; color:#c62828; }
        .btn-unfav:hover { background:#ffcdd2; }

        .empty { text-align:center; color:#999; padding:80px 20px; }
        .empty-icon { font-size:48px; margin-bottom:12px; }
        .empty h3 { color:#666; margin-bottom:6px; font-weight:normal; }
        .empty a { color:#2e7d32; text-decoration:none; font-size:13px; }

        .toast {
            position:fixed; top:60px; left:50%; transform:translateX(-50%);
            background:#323232; color:#fff; padding:10px 24px; border-radius:6px;
            font-size:14px; z-index:9999; opacity:0; transition:opacity .3s;
        }
        .toast.show { opacity:1; }
        .toast.error { background:#d32f2f; }

        .card-removing { opacity:.4; transform:scale(.95); transition:all .25s; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a href="${pageContext.request.contextPath}/page/species/list">📚 物种图鉴</a>
            <a style="font-weight:700;color:#a5d6a7">⭐ 我的收藏</a>
        </div>
        <div>
            <% Object u = session.getAttribute("LOGIN_USER"); %>
            <% if (u != null) { %>
                👤 ${sessionScope.LOGIN_USER.realName}
                <a href="${pageContext.request.contextPath}/api/auth/logout" style="margin-left:12px">退出</a>
            <% } else { %>
                <a href="${pageContext.request.contextPath}/page/login">登录</a>
            <% } %>
        </div>
    </header>

    <div class="container">
        <div class="page-title">⭐ 我的收藏</div>

        <div class="toolbar">
            <div class="count-info" id="countInfo">加载中...</div>
        </div>

        <div class="species-grid" id="grid"><div class="empty">加载中...</div></div>
    </div>

    <div class="toast" id="toast"></div>

<script>
var ctx = '${pageContext.request.contextPath}';

function showToast(msg, isError) {
    var t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    setTimeout(function(){ t.className = 'toast'; }, 2200);
}

function loadFavorites() {
    fetch(ctx + '/api/favorite/my')
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                renderFavorites(d.data);
            } else {
                document.getElementById('grid').innerHTML =
                    '<div class="empty"><div class="empty-icon">😢</div><h3>加载失败</h3><p>' + (d.msg || '未知错误') + '</p></div>';
            }
        })
        .catch(function(e){
            document.getElementById('grid').innerHTML =
                '<div class="empty"><div class="empty-icon">🌐</div><h3>网络错误</h3><p>' + e.message + '</p></div>';
        });
}

function renderFavorites(list) {
    list = list || [];
    document.getElementById('countInfo').textContent = '共收藏 ' + list.length + ' 种物种';

    if (list.length === 0) {
        document.getElementById('grid').innerHTML =
            '<div class="empty">' +
            '<div class="empty-icon">📭</div>' +
            '<h3>暂无收藏</h3>' +
            '<p style="margin-top:6px">快去物种图鉴里收藏喜欢的物种吧</p>' +
            '<p style="margin-top:14px"><a href="' + ctx + '/page/species/list">→ 浏览物种图鉴</a></p>' +
            '</div>';
        return;
    }

    var html = list.map(function(item){
        // BizFavorite 里可能直接带物种字段，也可能有 species 对象
        var sp = item.species || item;
        var fid = item.favoriteId || item.id;
        var spId = sp.speciesId || item.speciesId;
        var cnName = sp.cnName || item.cnName || '未知物种';
        var laName = sp.latinName || item.latinName || '';
        var cover = sp.imageUrl || item.imageUrl || '';

        var coverHtml = cover
            ? '<img src="' + cover + '" style="width:100%;height:100%;object-fit:cover" onerror="this.parentElement.innerHTML=\'🌿\'"/>'
            : '🌿';

        return '<div class="sp-card" data-fid="' + fid + '">' +
            '<div class="cover" onclick="goDetail(' + spId + ')">' + coverHtml + '</div>' +
            '<div class="info">' +
                '<div class="cn" onclick="goDetail(' + spId + ')">' + cnName + '</div>' +
                (laName ? '<div class="la">' + laName + '</div>' : '') +
            '</div>' +
            '<div class="actions">' +
                '<button class="btn btn-detail" onclick="goDetail(' + spId + ')">查看详情</button>' +
                '<button class="btn btn-unfav" onclick="unfavorite(this, ' + fid + ')">取消收藏</button>' +
            '</div>' +
        '</div>';
    }).join('');

    document.getElementById('grid').innerHTML = html;
}

function goDetail(speciesId) {
    if (!speciesId) { showToast('物种 ID 无效', true); return; }
    window.location.href = ctx + '/page/species/detail?speciesId=' + speciesId;
}

function unfavorite(btnEl, favoriteId) {
    if (!confirm('确定要取消收藏这个物种吗？')) return;

    var cardEl = btnEl.closest('.sp-card');
    cardEl.classList.add('card-removing');

    fetch(ctx + '/api/favorite/' + favoriteId, { method: 'DELETE' })
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                showToast('✅ 已取消收藏');
                setTimeout(function(){ loadFavorites(); }, 200);
            } else {
                cardEl.classList.remove('card-removing');
                showToast(d.msg || '操作失败', true);
            }
        })
        .catch(function(e){
            cardEl.classList.remove('card-removing');
            showToast('网络错误', true);
        });
}

loadFavorites();
</script>
</body>
</html>
