<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：我的收藏
    路由：GET /page/favorite/list（PageController.favoriteList）
    数据：无服务端属性，收藏列表由 /api/favorite/my 异步加载
    交互：全选/批量取消收藏、单条取消收藏（DELETE /api/favorite/{speciesId}）、进入物种详情
--%>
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
        .sp-card .cover {
            height:130px; background:#e0e0e0; display:flex;
            align-items:center; justify-content:center;
            color:#aaa; font-size:30px; cursor:pointer;
        }
        .sp-card .info { padding:10px 12px; }
        .sp-card .cn { font-size:14px; font-weight:600; color:var(--ink); cursor:pointer; }
        .sp-card .la { font-size:11px; color:#888; font-style:italic; margin-top:2px; }

        .sp-card .actions {
            display:flex; gap:8px; padding:8px 12px; border-top:1px solid var(--line);
        }
        .btn {
            flex:1; padding:6px 8px; border:none; border-radius:4px;
            cursor:pointer; font-size:12px; transition:background .2s;
        }
        .btn-detail { background:#e8f5e9; color:var(--forest-700); }
        .btn-detail:hover { background:#c8e6c9; }
        .btn-unfav { background:#ffebee; color:#c62828; }
        .btn-unfav:hover { background:#ffcdd2; }

        .empty { text-align:center; color:#999; padding:80px 20px; }
        .empty-icon { font-size:48px; margin-bottom:12px; }
        .empty h3 { color:var(--muted); margin-bottom:6px; font-weight:normal; }
        .empty a { color:var(--forest-700); text-decoration:none; font-size:13px; }

        .toast {
            position:fixed; top:60px; left:50%; transform:translateX(-50%);
            background:#323232; color:#fff; padding:10px 24px; border-radius:6px;
            font-size:14px; z-index:9999; opacity:0; transition:opacity .3s;
        }
        .toast.show { opacity:1; }
        .toast.error { background:#d32f2f; }

        .card-removing { opacity:.4; transform:scale(.95); transition:all .25s; }

        .fav-bar { display:flex; gap:12px; align-items:center; margin-bottom:14px; flex-wrap:wrap; font-size:13px; }
        .fav-bar label { display:flex; align-items:center; gap:6px; cursor:pointer; color:var(--muted); }
        .fav-bar button { padding:5px 12px; border:1px solid var(--line); background:var(--paper); border-radius:4px; cursor:pointer; }
        .fav-bar button:disabled { color:#aaa; cursor:not-allowed; }
        .sp-card .card-check { position:absolute; top:8px; left:8px; z-index:2; }
    </style>
</head>
<body>
    <%@ include file="/WEB-INF/views/common/nav.jsp" %>

    <%-- 页面主体：标题栏 + 批量操作条 + 物种卡片网格 --%>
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

        <%-- 批量操作条：全选、已选数量、批量取消收藏 --%>
        <div class="fav-bar">
            <label><input type="checkbox" id="checkAll"/> 全选本页</label>
            <span style="color:var(--muted);">已选 <span id="selectedCount">0</span> 项</span>
            <button id="btnBatchDel" type="button" disabled onclick="batchUnfavorite()">批量取消收藏</button>
        </div>

        <%-- 收藏卡片网格容器（脚本渲染） --%>
        <div class="species-grid" id="grid"><div class="empty">加载中...</div></div>
    </main>

    <div class="toast" id="toast"></div>

<%-- 内联脚本：加载收藏、渲染卡片、批量/单条取消收藏 --%>
<script>
var ctx = '${pageContext.request.contextPath}';

function showToast(msg, isError) {
    var t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    setTimeout(function(){ t.className = 'toast'; }, 2200);
}
function esc(s){return String(s==null?'':s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');}

function loadFavorites() {
    fetch(ctx + '/api/favorite/my')
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                renderFavorites(d.data);
            } else {
                document.getElementById('grid').innerHTML =
                    '<div class="empty"><div class="empty-icon">😢</div><h3>加载失败</h3><p>' + esc(d.msg || '未知错误') + '</p></div>';
                updateSelected();
            }
        })
        .catch(function(e){
            document.getElementById('grid').innerHTML =
                '<div class="empty"><div class="empty-icon">🌐</div><h3>网络错误</h3><p>' + esc(e.message) + '</p></div>';
            updateSelected();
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
        bindChecks();
        return;
    }

    var html = list.map(function(item){
        // BizFavorite 里可能直接带物种字段，也可能有 species 对象
        var sp = item.species || item;
        // fid 标识收藏记录，单条和批量取消都必须传物种编号 spId。
        var fid = item.favoriteId || item.id;
        var spId = sp.speciesId || item.speciesId;
        var cnName = sp.cnName || item.cnName || '未知物种';
        var laName = sp.latinName || item.latinName || '';
        var cover = sp.imageUrl || item.imageUrl || '';
        if (cover && cover.startsWith('/')) cover = ctx + cover;

        var coverHtml = cover
            ? '<img src="' + esc(cover) + '" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover" onerror="this.parentElement.innerHTML=\'🌿\'"/>'
            : '🌿';

        return '<div class="sp-card" data-fid="' + fid + '">' +
            '<div class="card-check"><input type="checkbox" class="row-check" value="' + spId + '"/></div>' +
            '<div class="cover" onclick="goDetail(' + spId + ')">' + coverHtml + '</div>' +
            '<div class="info">' +
                '<div class="cn" onclick="goDetail(' + spId + ')">' + esc(cnName) + '</div>' +
                (laName ? '<div class="la">' + esc(laName) + '</div>' : '') +
            '</div>' +
            '<div class="actions">' +
                '<button class="btn btn-detail" onclick="goDetail(' + spId + ')">查看详情</button>' +
                '<button class="btn btn-unfav" onclick="unfavorite(this, ' + spId + ')">取消收藏</button>' +
            '</div>' +
        '</div>';
    }).join('');

    document.getElementById('grid').innerHTML = html;
    bindChecks();
}

function rowChecks() {
    return Array.prototype.slice.call(document.querySelectorAll('#grid .row-check'));
}
function selectedSpeciesIds() {
    return rowChecks().filter(function (c) { return c.checked; }).map(function (c) { return c.value; });
}
function updateSelected() {
    var ids = selectedSpeciesIds(), n = ids.length;
    document.getElementById('selectedCount').textContent = n;
    document.getElementById('btnBatchDel').disabled = (n === 0);
    var all = rowChecks(), ca = document.getElementById('checkAll');
    if (ca) {
        ca.checked = all.length > 0 && all.every(function (c) { return c.checked; });
        ca.indeterminate = n > 0 && n < all.length;
    }
}
function bindChecks() {
    rowChecks().forEach(function (c) { c.onchange = updateSelected; });
    updateSelected();
}
function batchUnfavorite() {
    var ids = selectedSpeciesIds();
    if (!ids.length) return;
    if (!confirm('确认取消收藏选中的 ' + ids.length + ' 个物种？')) return;
    Promise.all(ids.map(function (speciesId) {
        return fetch(ctx + '/api/favorite/' + speciesId, { method: 'DELETE' })
            .then(function (r) { return r.json(); })
            .then(function (d) { return d.code === 0; })
            .catch(function () { return false; });
    })).then(function (results) {
        var ok = 0, fail = 0;
        results.forEach(function (r) { if (r) ok++; else fail++; });
        showToast('已取消收藏 ' + ok + ' 项，失败 ' + fail + ' 项', fail > 0);
        loadFavorites();
    });
}

function goDetail(speciesId) {
    if (!speciesId) { showToast('物种 ID 无效', true); return; }
    window.location.href = ctx + '/page/species/detail?speciesId=' + speciesId;
}

function unfavorite(btnEl, speciesId) {
    if (!confirm('确定要取消收藏这个物种吗？')) return;

    var cardEl = btnEl.closest('.sp-card');
    cardEl.classList.add('card-removing');

    fetch(ctx + '/api/favorite/' + speciesId, { method: 'DELETE' })
        .then(function(r){ return r.json(); })
        .then(function(d){
            if (d.code === 0) {
                showToast('✅ 已取消收藏');
                setTimeout(function(){ loadFavorites(); }, 200);
            } else {
                cardEl.classList.remove('card-removing');
                showToast(d.msg || '操作失败', true);
                loadFavorites();
            }
        })
        .catch(function(e){
            cardEl.classList.remove('card-removing');
            showToast('网络错误', true);
        });
}

var ca = document.getElementById('checkAll');
if (ca) ca.addEventListener('change', function () {
    var on = this.checked;
    rowChecks().forEach(function (c) { if (!c.disabled) c.checked = on; });
    updateSelected();
});

loadFavorites();
</script>
</body>
</html>
