<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/species-catalog.css"/>
    <title>物种图鉴 - 森知平台</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell species-catalog">
    <div class="page-heading">
        <div><span class="eyebrow">BIOLOGICAL FIELD GUIDE</span><h1>物种图鉴</h1><p>按“界、门、纲、目、科、属、种”浏览，档案与媒体共用同一物种编号。</p></div>
        <div class="heading-actions catalog-heading-graph"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/knowledge/graph"><i data-lucide="waypoints"></i>知识关系图谱</a></div>
    </div>
    <button class="btn-app secondary catalog-mobile-toggle" id="catalogToggle" type="button" aria-controls="catalogTaxonomy" aria-expanded="false"><i data-lucide="list-tree"></i>分类目录</button>
    <div class="catalog-layout">
        <nav class="catalog-navigation" aria-labelledby="catalogNavigationTitle">
            <h2 id="catalogNavigationTitle">图鉴导航</h2>
            <button type="button" data-catalog-category="PLANT"><i data-lucide="leaf"></i>植物图鉴</button>
            <button type="button" data-catalog-category="ANIMAL"><i data-lucide="paw-print"></i>动物图鉴</button>
            <a href="${pageContext.request.contextPath}/page/knowledge/graph"><i data-lucide="waypoints"></i>知识关系图谱</a>
            <% if (session.getAttribute("LOGIN_USER") != null) { %>
                <a href="${pageContext.request.contextPath}/page/favorite/list"><i data-lucide="bookmark"></i>我的收藏</a>
            <% } %>
        </nav>
        <aside class="taxon-panel" id="catalogTaxonomy" aria-labelledby="catalogTaxonomyTitle">
            <div class="taxon-head">
                <div class="catalog-taxon-title">
                    <h2 id="catalogTaxonomyTitle">生物分类目录</h2>
                    <button class="icon-btn catalog-close" id="closeCatalog" type="button" aria-label="关闭分类目录"><i data-lucide="x"></i></button>
                </div>
                <div class="taxon-tabs">
                    <button type="button" data-catalog-category="PLANT">植物界</button>
                    <button type="button" data-catalog-category="ANIMAL">动物界</button>
                </div>
                <input class="taxon-search" id="treeSearch" type="search" maxlength="80" placeholder="搜索中文名或学名" aria-label="搜索分类节点"/>
            </div>
            <div class="taxon-tree" id="taxonTree" aria-live="polite"><div class="loading-state">正在读取分类...</div></div>
        </aside>
        <section class="catalog-results" aria-labelledby="catalogTitle">
            <form id="speciesFilters" class="filter-bar" role="search">
                <input id="keyword" class="form-control" maxlength="80" placeholder="搜索物种中文名或学名" aria-label="搜索物种"/>
                <button class="btn-app" type="submit"><i data-lucide="search"></i>搜索</button>
                <button class="btn-app secondary" id="resetButton" type="button">重置</button>
            </form>
            <div class="section-heading"><div><h2 id="catalogTitle">全部植物</h2><p id="taxonPath">选择分类后可查看该分类下的物种</p></div></div>
            <section class="catalog-preview" id="speciesPreview" aria-labelledby="speciesPreviewTitle" hidden>
                <div class="catalog-preview-header">
                    <h3 id="speciesPreviewTitle" tabindex="-1">物种预览</h3>
                    <button class="icon-btn" id="closeSpeciesPreview" type="button" aria-label="关闭物种预览"><i data-lucide="x"></i></button>
                </div>
                <div id="speciesPreviewContent" aria-live="polite"></div>
                <a class="btn-app secondary" id="speciesPreviewDetail">查看完整档案<i data-lucide="arrow-right"></i></a>
            </section>
            <div class="species-grid" id="speciesGrid"><div class="loading-state">正在读取物种档案...</div></div>
            <div id="pagination"></div>
        </section>
    </div>
    <div class="taxon-backdrop" id="taxonBackdrop"></div>
</main>
<script>
document.addEventListener('DOMContentLoaded', function () {
    const context = window.APP_CONTEXT || '';
    const initial = new URLSearchParams(location.search);
    const defaultPageSize = 10;
    const title = document.getElementById('catalogTitle');
    const path = document.getElementById('taxonPath');
    const tree = document.getElementById('taxonTree');
    const treeSearch = document.getElementById('treeSearch');
    const keyword = document.getElementById('keyword');
    const grid = document.getElementById('speciesGrid');
    const pagination = document.getElementById('pagination');
    const drawerToggle = document.getElementById('catalogToggle');
    const categoryButtons = document.querySelectorAll('[data-catalog-category]');
    const preview = document.getElementById('speciesPreview');
    const previewTitle = document.getElementById('speciesPreviewTitle');
    const previewContent = document.getElementById('speciesPreviewContent');
    const previewDetail = document.getElementById('speciesPreviewDetail');
    const mobile = window.matchMedia('(max-width: 700px)');
    const rankNames = { KINGDOM: '界', PHYLUM: '门', CLASS: '纲', ORDER: '目', FAMILY: '科', GENUS: '属', SPECIES: '种' };

    let category = initial.get('category') === 'ANIMAL' ? 'ANIMAL' : 'PLANT';
    let currentTaxon = null;
    let page = positiveInteger(initial.get('pageNum')) || 1;
    let pageSize = positiveInteger(initial.get('pageSize')) || defaultPageSize;
    let treeRequest = 0;
    let speciesRequest = 0;
    let previewRequest = 0;
    let treeTimer;
    let previewButton;
    keyword.value = initial.get('keyword') || '';

    function positiveInteger(value) {
        const number = Number(value);
        return Number.isInteger(number) && number > 0 && number <= 2147483647 ? number : null;
    }

    function element(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        return node;
    }

    function showStatus(container, message, className) {
        container.textContent = '';
        container.appendChild(element('div', className, message));
    }

    function updateUrl() {
        const params = new URLSearchParams({ category: category });
        if (currentTaxon) params.set('taxonId', currentTaxon);
        if (keyword.value.trim()) params.set('keyword', keyword.value.trim());
        if (page > 1) params.set('pageNum', page);
        if (pageSize !== defaultPageSize) params.set('pageSize', pageSize);
        history.replaceState(null, '', location.pathname + '?' + params.toString());
        try { sessionStorage.setItem('senzhi_catalog', params.toString()); } catch (e) {}
    }

    function updateCategoryButtons() {
        categoryButtons.forEach(function (button) {
            const active = button.dataset.catalogCategory === category;
            button.classList.toggle('active', active);
            button.setAttribute('aria-pressed', String(active));
        });
    }

    function showCategory() {
        title.textContent = category === 'PLANT' ? '全部植物' : '全部动物';
        path.textContent = '选择分类后可查看该分类下的物种';
    }

    function requestChildren(parentId, group) {
        const params = new URLSearchParams({ category: group });
        if (parentId !== null) params.set('parentId', parentId);
        return Senzhi.api('/api/taxon/children?' + params.toString());
    }

    function markSelected(row, selected) {
        row.classList.toggle('active', selected);
        const button = row.querySelector('.taxon-node');
        if (selected) button.setAttribute('aria-current', 'true');
        else button.removeAttribute('aria-current');
    }

    function appendNodes(list, nodes, searchResults) {
        nodes.forEach(function (node) {
            const entry = element('li');
            const row = element('div', 'taxon-row');
            const button = element('button', 'taxon-node');
            const name = element('span', 'taxon-name', node.cnName);
            const rank = rankNames[node.rank] || node.rank || '';
            const count = node.directChildCount;
            const tip = [node.cnName, node.latinName, rank, '直接下级 ' + count + ' 个'].filter(Boolean).join(' · ');

            row.dataset.id = node.taxonId;
            button.type = 'button';
            button.title = tip;
            button.setAttribute('aria-label', tip);
            button.appendChild(name);
            if (rank) button.appendChild(element('span', 'rank', rank));
            if (searchResults && node.latinName) button.appendChild(element('span', 'taxon-latin', node.latinName));
            button.addEventListener('click', function () {
                if (searchResults) revealNode(node, false);
                else selectNode(node, row, false);
            });

            if (!searchResults) {
                const toggle = element(count > 0 ? 'button' : 'span', 'taxon-toggle');
                if (count > 0) {
                    toggle.type = 'button';
                    setBranchExpanded(toggle, node.cnName, false);
                    toggle.addEventListener('click', function () { toggleBranch(entry, row, node, toggle); });
                } else {
                    toggle.setAttribute('aria-hidden', 'true');
                }
                row.appendChild(toggle);
            }
            row.appendChild(button);
            const counter = element('span', 'taxon-count', count);
            counter.title = '直接下级分类数量';
            counter.setAttribute('aria-hidden', 'true');
            row.appendChild(counter);
            entry.appendChild(row);
            if (!searchResults && currentTaxon === node.taxonId) markSelected(row, true);
            list.appendChild(entry);
        });
    }

    function renderTree(nodes, searchResults) {
        if (!nodes.length) {
            showStatus(tree, searchResults ? '没有找到匹配的分类节点' : '暂无分类节点', 'catalog-tree-message');
            return;
        }
        tree.textContent = '';
        const list = element('ul');
        appendNodes(list, nodes, searchResults);
        tree.appendChild(list);
    }

    async function refreshTree() {
        const request = ++treeRequest;
        const search = treeSearch.value.trim();
        showStatus(tree, search ? '正在查找分类…' : '正在读取分类…', 'catalog-tree-message');
        try {
            const nodes = search
                ? await Senzhi.api('/api/taxon/search?keyword=' + encodeURIComponent(search))
                : await requestChildren(null, category);
            if (request === treeRequest) renderTree(nodes, Boolean(search));
        } catch (error) {
            if (request === treeRequest) showStatus(tree, '分类读取失败：' + error.message, 'catalog-tree-message');
        }
    }

    function setBranchExpanded(toggle, name, expanded) {
        toggle.textContent = expanded ? '−' : '+';
        toggle.setAttribute('aria-expanded', String(expanded));
        toggle.setAttribute('aria-label', (expanded ? '折叠' : '展开') + name);
    }

    async function loadBranch(row, node, request, group) {
        const children = await requestChildren(node.taxonId, group);
        if (request !== treeRequest || !tree.contains(row) || row.parentElement.querySelector('ul')) return;
        const list = element('ul');
        if (children.length) appendNodes(list, children, false);
        else list.appendChild(element('li', 'catalog-tree-message', '暂无下级分类'));
        row.parentElement.appendChild(list);
        const toggle = row.querySelector('button.taxon-toggle');
        if (toggle) setBranchExpanded(toggle, node.cnName, true);
    }

    async function toggleBranch(entry, row, node, toggle) {
        const list = entry.querySelector('ul');
        if (list) {
            list.remove();
            setBranchExpanded(toggle, node.cnName, false);
            return;
        }
        toggle.disabled = true;
        try {
            await loadBranch(row, node, treeRequest, node.category);
        } catch (error) {
            if (tree.contains(row)) Senzhi.toast('无法展开分类：' + error.message, 'error');
        } finally {
            toggle.disabled = false;
        }
    }

    function selectNode(node, row, keepPage) {
        currentTaxon = node.taxonId;
        if (!keepPage) page = 1;
        tree.querySelectorAll('.taxon-row.active').forEach(function (item) { markSelected(item, false); });
        markSelected(row, true);
        title.textContent = node.cnName;
        path.textContent = '正在读取分类路径…';
        Senzhi.api('/api/taxon/' + node.taxonId + '/path').then(function (value) {
            if (currentTaxon === node.taxonId) path.textContent = value;
        }).catch(function (error) {
            if (currentTaxon === node.taxonId) path.textContent = '分类路径读取失败：' + error.message;
        });
        loadSpecies();
        setDrawer(false, true);
    }

    async function revealNode(selection, keepPage) {
        clearTimeout(treeTimer);
        const request = ++treeRequest;
        treeSearch.value = '';
        showStatus(tree, '正在定位分类…', 'catalog-tree-message');
        try {
            const node = typeof selection === 'number' ? await Senzhi.api('/api/taxon/' + selection) : selection;
            const parents = [];
            const visited = new Set([node.taxonId]);
            let parentId = node.parentId;
            while (parentId != null && request === treeRequest) {
                if (visited.has(parentId) || parents.length >= 30) throw new Error('分类路径结构异常');
                visited.add(parentId);
                const parent = await Senzhi.api('/api/taxon/' + parentId);
                parents.unshift(parent);
                parentId = parent.parentId;
            }
            if (request !== treeRequest) return;
            const roots = await requestChildren(null, node.category);
            if (request !== treeRequest) return;
            renderTree(roots, false);
            for (const parent of parents) {
                const row = tree.querySelector('[data-id="' + parent.taxonId + '"]');
                if (!row) throw new Error('找不到该分类的上级目录');
                await loadBranch(row, parent, request, node.category);
                if (request !== treeRequest) return;
            }
            const row = tree.querySelector('[data-id="' + node.taxonId + '"]');
            if (!row) throw new Error('分类节点不在目录中');
            category = node.category;
            updateCategoryButtons();
            selectNode(node, row, keepPage);
        } catch (error) {
            if (request !== treeRequest) return;
            Senzhi.toast('无法定位分类：' + error.message, 'error');
            currentTaxon = null;
            showCategory();
            refreshTree();
            loadSpecies();
        }
    }

    async function loadSpecies() {
        const request = ++speciesRequest;
        closePreview(false);
        showStatus(grid, '正在加载物种档案…', 'loading-state');
        pagination.textContent = '';
        updateUrl();
        const params = new URLSearchParams({
            pageNum: page, pageSize: pageSize, category: category, keyword: keyword.value.trim()
        });
        if (currentTaxon) params.set('taxonId', currentTaxon);
        try {
            const data = await Senzhi.api('/api/species/list?' + params.toString());
            if (request === speciesRequest) renderSpecies(data);
        } catch (error) {
            if (request === speciesRequest) showStatus(grid, '物种档案读取失败：' + error.message, 'empty-state');
        }
    }

    function detailUrl(speciesId) {
        return context + '/page/species/detail?speciesId=' + speciesId + '&back=' + encodeURIComponent(location.search);
    }

    function renderSpecies(data) {
        page = data.pageNum || 1;
        pageSize = data.pageSize || defaultPageSize;
        updateUrl();
        grid.textContent = '';
        if (!data.list.length) showStatus(grid, '没有找到物种，请更换关键词或选择上级分类。', 'empty-state');

        data.list.forEach(function (species) {
            const card = element('article', 'species-card');
            const link = element('a', 'catalog-species-link');
            const cover = element('div', 'species-cover');
            const fallback = element('div', 'species-fallback');
            const plant = species.category === 'PLANT';
            fallback.innerHTML = plant ? '<i data-lucide="leaf"></i>' : '<i data-lucide="paw-print"></i>';
            cover.appendChild(fallback);
            cover.appendChild(element('span', 'category-tag', plant ? '植物' : '动物'));

            const copy = element('div', 'species-card-copy');
            copy.appendChild(element('h3', '', species.cnName));
            copy.appendChild(element('span', 'latin', species.latinName || '学名待补充'));
            copy.appendChild(element('p', 'habitat', species.habitat || '生境资料待补充'));
            link.href = detailUrl(species.speciesId);
            link.appendChild(cover);
            link.appendChild(copy);
            card.appendChild(link);

            const button = element('button', 'catalog-preview-button', '预览');
            button.type = 'button';
            button.setAttribute('aria-controls', 'speciesPreview');
            button.setAttribute('aria-expanded', 'false');
            button.setAttribute('aria-label', '预览' + species.cnName);
            button.addEventListener('click', function () { openPreview(species, button); });
            card.appendChild(button);
            grid.appendChild(card);

            if (species.coverUrl) setCover(cover, species.coverUrl, species.cnName);
            else loadFirstImage(species.speciesId, cover, species.cnName);
        });

        Senzhi.pagination(pagination, data, function (value) {
            page = value;
            loadSpecies();
        }, function (size) {
            pageSize = size;
            page = 1;
            loadSpecies();
        });
        if (window.lucide) window.lucide.createIcons();
    }

    function setCover(cover, url, name) {
        const image = element('img');
        image.alt = name + '样本图像';
        image.loading = 'lazy';
        image.src = /^https?:\/\//.test(url) ? url : context + (url.charAt(0) === '/' ? '' : '/') + url;
        image.addEventListener('error', function () { image.remove(); });
        cover.insertBefore(image, cover.firstChild);
    }

    function loadFirstImage(speciesId, cover, name) {
        Senzhi.api('/api/sample/by-species/' + speciesId).then(function (samples) {
            const image = samples.find(function (sample) { return sample.mediaType === 'IMAGE' && sample.fileUrl; });
            if (image && grid.contains(cover)) setCover(cover, image.fileUrl, name);
        }).catch(function () {});
    }

    function closePreview(restoreFocus) {
        previewRequest++;
        preview.hidden = true;
        if (previewButton) {
            previewButton.setAttribute('aria-expanded', 'false');
            if (restoreFocus) previewButton.focus();
            previewButton = null;
        }
    }

    async function openPreview(record, button) {
        if (previewButton === button) {
            closePreview(true);
            return;
        }

        closePreview(false);
        const request = previewRequest;
        previewButton = button;
        button.setAttribute('aria-expanded', 'true');
        previewTitle.textContent = record.cnName;
        previewDetail.href = detailUrl(record.speciesId);
        preview.hidden = false;
        showStatus(previewContent, '正在读取档案预览…', 'catalog-preview-message');
        previewTitle.focus();
        try {
            const data = await Senzhi.api('/api/species/' + record.speciesId);
            if (request !== previewRequest) return;
            const species = data.species;
            const facts = element('dl', 'catalog-preview-facts');
            [
                ['学名', species.latinName],
                ['分类路径', data.taxonPath],
                ['生境', species.habitat],
                ['形态特征', species.morphology],
                ['资料来源', species.source]
            ].forEach(function (fact) {
                if (!fact[1]) return;
                facts.appendChild(element('dt', '', fact[0]));
                facts.appendChild(element('dd', '', fact[1]));
            });
            previewContent.textContent = '';
            if (species.description) previewContent.appendChild(element('p', 'catalog-preview-description', species.description));
            if (facts.children.length) previewContent.appendChild(facts);
        } catch (error) {
            if (request === previewRequest) showStatus(previewContent, '预览读取失败：' + error.message, 'catalog-preview-message');
        }
    }

    function setDrawer(open, restoreFocus) {
        if (!mobile.matches) return;
        const changed = document.body.classList.toggle('taxon-open', open);
        drawerToggle.setAttribute('aria-expanded', String(changed));
        if (open) treeSearch.focus();
        else if (restoreFocus && document.activeElement.closest('#catalogTaxonomy')) drawerToggle.focus();
    }

    function resetClassification() {
        clearTimeout(treeTimer);
        currentTaxon = null;
        page = 1;
        treeSearch.value = '';
        updateCategoryButtons();
        showCategory();
        refreshTree();
        loadSpecies();
    }

    categoryButtons.forEach(function (button) {
        button.addEventListener('click', function () {
            category = button.dataset.catalogCategory;
            resetClassification();
        });
    });
    document.getElementById('speciesFilters').addEventListener('submit', function (event) {
        event.preventDefault();
        page = 1;
        loadSpecies();
    });
    document.getElementById('resetButton').addEventListener('click', function () {
        keyword.value = '';
        resetClassification();
    });
    treeSearch.addEventListener('input', function () {
        treeRequest++;
        clearTimeout(treeTimer);
        treeTimer = setTimeout(refreshTree, 300);
    });
    drawerToggle.addEventListener('click', function () { setDrawer(true, false); });
    document.getElementById('closeCatalog').addEventListener('click', function () { setDrawer(false, true); });
    document.getElementById('taxonBackdrop').addEventListener('click', function () { setDrawer(false, true); });
    document.getElementById('closeSpeciesPreview').addEventListener('click', function () { closePreview(true); });
    document.addEventListener('keydown', function (event) {
        if (event.key !== 'Escape') return;
        if (document.body.classList.contains('taxon-open')) setDrawer(false, true);
        else if (preview.contains(document.activeElement)) closePreview(true);
    });

    updateCategoryButtons();
    showCategory();
    const initialTaxon = positiveInteger(initial.get('taxonId'));
    if (initialTaxon) revealNode(initialTaxon, true);
    else {
        refreshTree();
        loadSpecies();
    }
});
</script>
</body>
</html>
