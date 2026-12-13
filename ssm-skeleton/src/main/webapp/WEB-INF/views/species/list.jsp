<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：物种图鉴列表
    路由：GET /page/species/list（PageController.speciesList）
    数据：无服务端属性；URL 参数 category / taxonId / keyword 决定初始筛选
    交互：加载时调 /api/taxon/children 渲染左侧分类树、/api/species/list 渲染物种卡片；点击进入 detail
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>物种图鉴 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 分类目录 + 物种卡片区 --%>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading">
        <div><span class="eyebrow">BIOLOGICAL FIELD GUIDE</span><h1>物种图鉴</h1><p>按“界、门、纲、目、科、属、种”浏览，档案与媒体共用同一物种编号。</p></div>
        <div class="heading-actions"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/knowledge/graph"><i data-lucide="waypoints"></i>知识关系图谱</a></div>
    </div>
    <button class="btn-app secondary catalog-mobile-toggle" id="catalogToggle" type="button"><i data-lucide="list-tree"></i>分类目录</button>
    <%-- 两栏布局：左侧分类树，右侧物种列表 --%>
    <div class="catalog-layout">
        <%-- 左侧生物分类目录：植物界 / 动物界切换 + 分类节点树 --%>
        <aside class="taxon-panel" aria-label="生物分类目录">
            <div class="taxon-head"><div style="display:flex;align-items:center;justify-content:space-between"><h2>生物分类目录</h2><button class="icon-btn catalog-close" id="closeCatalog" type="button" aria-label="关闭分类目录"><i data-lucide="x"></i></button></div><div class="taxon-tabs"><button id="plantTab" class="active" type="button">植物界</button><button id="animalTab" type="button">动物界</button></div><input class="taxon-search" id="treeSearch" placeholder="搜索中文名或学名" aria-label="搜索分类节点"/></div>
            <div class="taxon-tree" id="taxonTree"><div class="loading-state">正在读取分类...</div></div>
        </aside>
        <section>
            <%-- 顶部搜索栏：中文名 / 学名关键词 --%>
            <div class="filter-bar">
                <input id="keyword" class="form-control" style="flex:1;min-width:180px" placeholder="搜索物种中文名或学名" aria-label="搜索物种"/>
                <button class="btn-app" id="searchButton" type="button"><i data-lucide="search"></i>搜索</button>
                <button class="btn-app secondary" id="resetButton" type="button">重置</button>
            </div>
            <div class="section-heading"><div><h2 id="catalogTitle">全部植物</h2><p id="taxonPath">选择左侧分类可筛选其全部下级物种</p></div></div>
            <%-- 物种卡片网格容器（脚本渲染） --%>
            <div class="species-grid" id="speciesGrid"><div class="loading-state">正在读取物种档案...</div></div>
            <div id="pagination"></div>
        </section>
    </div>
    <div class="taxon-backdrop" id="taxonBackdrop"></div>
</main>
<%-- 内联脚本：分类树展开/检索、物种列表加载与分页、URL 状态同步 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', category = 'PLANT', currentTaxon = null, page = 1, pageSize = 9;
    var tree = document.getElementById('taxonTree'), grid = document.getElementById('speciesGrid');
    var initial = new URLSearchParams(location.search);
    if (initial.get('category') === 'ANIMAL') category = 'ANIMAL';
    if (initial.get('taxonId')) currentTaxon = Number(initial.get('taxonId'));
    document.getElementById('keyword').value = initial.get('keyword') || '';

    function updateUrl() {
        var q = new URLSearchParams(); q.set('category', category);
        if (currentTaxon) q.set('taxonId', currentTaxon);
        if (document.getElementById('keyword').value.trim()) q.set('keyword', document.getElementById('keyword').value.trim());
        history.replaceState(null, '', location.pathname + '?' + q.toString());
        try { sessionStorage.setItem('senzhi_catalog', q.toString()); } catch (e) {}
    }
    function updateTabs() {
        document.getElementById('plantTab').classList.toggle('active', category === 'PLANT');
        document.getElementById('animalTab').classList.toggle('active', category === 'ANIMAL');
        document.getElementById('catalogTitle').textContent = category === 'PLANT' ? '全部植物' : '全部动物';
    }
    function loadChildren(parentId) {
        var q = new URLSearchParams({ category:category }); if (parentId) q.set('parentId', parentId);
        return Senzhi.api('/api/taxon/children?' + q.toString()).then(function (nodes) {
            if (!parentId) { tree.innerHTML = ''; var root = document.createElement('ul'); root.id = 'taxonRoot'; tree.appendChild(root); appendNodes(root, nodes); }
            else {
                var row = tree.querySelector('[data-id="' + parentId + '"]'); if (!row) return;
                var old = row.parentElement.querySelector('ul'); if (old) old.remove();
                var ul = document.createElement('ul'); appendNodes(ul, nodes); row.parentElement.appendChild(ul); row.dataset.expanded = 'true';
                var icon = row.querySelector('.taxon-toggle'); icon.textContent = nodes.length ? '−' : '';
            }
            return nodes;
        });
    }
    function appendNodes(ul, nodes) {
        if (!nodes || !nodes.length) { var empty = document.createElement('li'); empty.className = 'text-muted'; empty.style.padding = '10px'; empty.textContent = '暂无下级分类'; ul.appendChild(empty); return; }
        nodes.forEach(function (node) {
            var li = document.createElement('li'), row = document.createElement('div'); row.className = 'taxon-row'; row.dataset.id = node.taxonId;
            var toggle = document.createElement('button'); toggle.type = 'button'; toggle.className = 'taxon-toggle'; toggle.textContent = '+'; toggle.title = '展开或折叠';
            toggle.addEventListener('click', function () {
                var child = li.querySelector('ul');
                if (child) { child.remove(); toggle.textContent = '+'; row.dataset.expanded = 'false'; }
                else { toggle.textContent = '…'; loadChildren(node.taxonId).then(function(){ toggle.textContent = '−'; }); }
            });
            var button = document.createElement('button'); button.type = 'button'; button.className = 'taxon-node';
            var name = document.createElement('span'); name.textContent = node.cnName;
            var rank = document.createElement('span'); rank.className = 'rank'; rank.textContent = ' ' + (node.rank || '');
            button.appendChild(name); button.appendChild(rank); button.title = node.latinName || node.cnName;
            button.addEventListener('click', function () { selectNode(node, row); });
            row.appendChild(toggle); row.appendChild(button); li.appendChild(row); ul.appendChild(li);
        });
    }
    function selectNode(node, row) {
        currentTaxon = node.taxonId; page = 1;
        tree.querySelectorAll('.taxon-row').forEach(function (r) { r.classList.remove('active'); });
        if (row) row.classList.add('active');
        document.getElementById('catalogTitle').textContent = node.cnName;
        document.getElementById('taxonPath').textContent = '正在读取分类路径...';
        Senzhi.api('/api/taxon/' + node.taxonId + '/path').then(function (path) { document.getElementById('taxonPath').textContent = path; });
        loadSpecies(); updateUrl();
        if (window.innerWidth <= 700) document.body.classList.remove('taxon-open');
    }
    function searchTree() {
        var keyword = document.getElementById('treeSearch').value.trim();
        if (!keyword) { loadChildren(null); return; }
        Senzhi.api('/api/taxon/search?keyword=' + encodeURIComponent(keyword)).then(function (nodes) {
            tree.innerHTML = ''; var ul = document.createElement('ul'); tree.appendChild(ul); appendNodes(ul, nodes || []);
            // 点击搜索结果后沿父节点逐级展开，保留完整返回路径。
            ul.querySelectorAll('.taxon-node').forEach(function (button, index) {
                button.replaceWith(button.cloneNode(true));
            });
            var rows = ul.querySelectorAll('.taxon-row');
            rows.forEach(function (row, index) {
                var node = nodes[index], old = row.querySelector('.taxon-node'), replacement = old.cloneNode(true);
                replacement.addEventListener('click', function () { revealNode(node); }); old.replaceWith(replacement);
            });
        });
    }
    function revealNode(node) {
        category = node.category || category; updateTabs();
        var chain = [], current = node, guard = 0;
        function walk(id) {
            return Senzhi.api('/api/taxon/' + id).then(function (n) {
                chain.unshift(n);
                if (n.parentId && guard++ < 30) return walk(n.parentId);
            });
        }
        walk(node.taxonId).then(function () {
            document.getElementById('treeSearch').value = '';
            return loadChildren(null).then(function () {
                var sequence = Promise.resolve();
                chain.slice(0, -1).forEach(function (parent) {
                    sequence = sequence.then(function () {
                        var row = tree.querySelector('[data-id="' + parent.taxonId + '"]');
                        return row && !row.parentElement.querySelector('ul') ? loadChildren(parent.taxonId) : null;
                    });
                });
                return sequence;
            });
        }).then(function () {
            var row = tree.querySelector('[data-id="' + node.taxonId + '"]'); selectNode(node, row);
        }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function loadSpecies() {
        grid.innerHTML = '<div class="loading-state">正在加载物种档案...</div>';
        var q = new URLSearchParams({ pageNum:page, pageSize:pageSize, category:category, keyword:document.getElementById('keyword').value.trim() });
        if (currentTaxon) q.set('taxonId', currentTaxon);
        Senzhi.api('/api/species/list?' + q.toString()).then(renderSpecies).catch(function (e) { grid.innerHTML = '<div class="empty-state"></div>'; grid.querySelector('.empty-state').textContent = e.message; });
    }
    function renderSpecies(data) {
        grid.innerHTML = '';
        if (!data.list || !data.list.length) { grid.innerHTML = '<div class="empty-state" style="grid-column:1/-1"><i data-lucide="sprout"></i><h3>没有找到物种</h3><p>尝试更换关键词或上级分类</p></div>'; }
        (data.list || []).forEach(function (species) {
            var card = document.createElement('a'); card.className = 'species-card'; card.href = ctx + '/page/species/detail?speciesId=' + species.speciesId + '&back=' + encodeURIComponent(location.search);
            var cover = document.createElement('div'); cover.className = 'species-cover';
            var fallback = document.createElement('div'); fallback.className = 'species-fallback'; fallback.innerHTML = '<i data-lucide="' + (species.category === 'PLANT' ? 'leaf' : 'paw-print') + '"></i>'; cover.appendChild(fallback);
            var tag = document.createElement('span'); tag.className = 'category-tag'; tag.textContent = species.category === 'PLANT' ? '植物' : '动物'; cover.appendChild(tag);
            var copy = document.createElement('div'); copy.className = 'species-card-copy';
            var h3 = document.createElement('h3'); h3.textContent = species.cnName;
            var latin = document.createElement('span'); latin.className = 'latin'; latin.textContent = species.latinName || '学名待补充';
            var habitat = document.createElement('p'); habitat.className = 'habitat'; habitat.textContent = species.habitat || '生境资料待补充';
            copy.appendChild(h3); copy.appendChild(latin); copy.appendChild(habitat); card.appendChild(cover); card.appendChild(copy); grid.appendChild(card);
            if (species.coverUrl) setCover(cover, species.coverUrl, species.cnName);
            else loadFirstImage(species.speciesId, cover, species.cnName);
        });
        Senzhi.pagination('#pagination', data, function (p) { page = p; loadSpecies(); }, function (size) { pageSize = size; page = 1; loadSpecies(); });
        if (window.lucide) window.lucide.createIcons();
    }
    function setCover(cover, url, name) {
        var img = document.createElement('img'); img.alt = name + '样本图像'; img.loading = 'lazy';
        img.src = /^https?:\/\//.test(url) ? url : ctx + (url.charAt(0) === '/' ? '' : '/') + url;
        img.addEventListener('error', function () { img.remove(); }); cover.insertBefore(img, cover.firstChild);
    }
    function loadFirstImage(speciesId, cover, name) {
        Senzhi.api('/api/sample/by-species/' + speciesId).then(function (samples) {
            var image = (samples || []).find(function (s) { return s.mediaType === 'IMAGE' && s.fileUrl; });
            if (image) setCover(cover, image.fileUrl, name);
        }).catch(function () {});
    }
    document.getElementById('plantTab').addEventListener('click', function () { category = 'PLANT'; currentTaxon = null; page = 1; document.getElementById('taxonPath').textContent = '全部植物分类'; updateTabs(); loadChildren(null); loadSpecies(); updateUrl(); });
    document.getElementById('animalTab').addEventListener('click', function () { category = 'ANIMAL'; currentTaxon = null; page = 1; document.getElementById('taxonPath').textContent = '全部动物分类'; updateTabs(); loadChildren(null); loadSpecies(); updateUrl(); });
    document.getElementById('searchButton').addEventListener('click', function () { page = 1; loadSpecies(); updateUrl(); });
    document.getElementById('keyword').addEventListener('keydown', function (e) { if (e.key === 'Enter') { page = 1; loadSpecies(); updateUrl(); } });
    document.getElementById('resetButton').addEventListener('click', function () { document.getElementById('keyword').value = ''; currentTaxon = null; page = 1; updateTabs(); loadChildren(null); loadSpecies(); updateUrl(); });
    var treeTimer; document.getElementById('treeSearch').addEventListener('input', function () { clearTimeout(treeTimer); treeTimer = setTimeout(searchTree, 300); });
    document.getElementById('catalogToggle').addEventListener('click', function () { document.body.classList.toggle('taxon-open'); });
    document.getElementById('closeCatalog').addEventListener('click', function () { document.body.classList.remove('taxon-open'); });
    document.getElementById('taxonBackdrop').addEventListener('click', function () { document.body.classList.remove('taxon-open'); });
    updateTabs(); loadChildren(null).then(function () {
        if (currentTaxon) Senzhi.api('/api/taxon/' + currentTaxon).then(revealNode);
    }); loadSpecies();
});
</script>
</body>
</html>
