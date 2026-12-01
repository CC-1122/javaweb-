<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>物种图鉴</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .layout { display:flex; height:calc(100vh - 54px); }

        /* 左侧分类树 */
        .tree-panel {
            width:280px; background:#fff; border-right:1px solid #e4e4e4; overflow-y:auto;
        }
        .tree-panel h3 { padding:14px 18px; font-size:15px; color:#1e3a5f; border-bottom:1px solid #eee; }
        .tree-panel .tabs { display:flex; border-bottom:1px solid #eee; }
        .tree-panel .tabs button {
            flex:1; padding:10px; border:none; background:none; cursor:pointer;
            font-size:13px; color:#666; border-bottom:2px solid transparent;
        }
        .tree-panel .tabs button.active { color:#2e7d32; border-bottom-color:#2e7d32; }
        .tree-panel input {
            width:calc(100% - 20px); margin:10px; padding:7px; border:1px solid #ddd;
            border-radius:4px; font-size:13px;
        }
        .tree { padding:6px 10px 20px; }
        .tree ul { list-style:none; padding-left:18px; }
        .tree > ul { padding-left:0; }
        .tree li { padding:4px 0; font-size:13px; cursor:pointer; display:flex; align-items:center; }
        .tree li:hover .node { background:#f0f7ff; }
        .tree li.active .node { background:#e3f2fd; color:#1e3a5f; font-weight:600; }
        .tree .toggle { width:18px; text-align:center; color:#888; user-select:none; }
        .tree .node { padding:4px 6px; border-radius:3px; flex:1; }
        .tree .count { color:#999; font-size:11px; margin-left:4px; }

        /* 右侧内容 */
        .content-panel { flex:1; overflow-y:auto; padding:20px 26px; }
        .breadcrumb { color:#666; font-size:13px; margin-bottom:14px; }
        .search-bar { display:flex; gap:10px; margin-bottom:18px; }
        .search-bar input { flex:1; padding:9px 12px; border:1px solid #ddd; border-radius:5px; font-size:13px; }
        .search-bar button { padding:9px 20px; background:#2e7d32; color:#fff; border:none; border-radius:5px; cursor:pointer; font-size:13px; }

        .species-grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(220px,1fr)); gap:14px; }
        .sp-card {
            background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,.06);
            cursor:pointer; transition:transform .15s;
        }
        .sp-card:hover { transform:translateY(-3px); }
        .sp-card .cover { height:130px; background:#e0e0e0; display:flex; align-items:center; justify-content:center; color:#aaa; font-size:30px; }
        .sp-card .info { padding:10px 12px; }
        .sp-card .cn { font-size:14px; font-weight:600; color:#333; }
        .sp-card .la { font-size:11px; color:#888; font-style:italic; margin-top:2px; }

        .pager { margin-top:20px; text-align:center; font-size:13px; color:#666; }
        .pager button { padding:5px 12px; margin:0 3px; border:1px solid #ddd; background:#fff; border-radius:3px; cursor:pointer; }
        .pager button:disabled { color:#bbb; cursor:not-allowed; }
        .pager button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .empty { text-align:center; color:#999; padding:60px 20px; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">📚 物种图鉴</a>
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

    <div class="layout">
        <!-- 左：分类树 -->
        <div class="tree-panel">
            <h3>生物分类目录</h3>
            <div class="tabs">
                <button id="tab-plant" class="active" onclick="switchCat('PLANT')">植物界</button>
                <button id="tab-animal" onclick="switchCat('ANIMAL')">动物界</button>
            </div>
            <input type="text" id="treeSearch" placeholder="搜索中文名/学名..." oninput="searchTree(this.value)"/>
            <div class="tree" id="treeBox"><div style="padding:20px;text-align:center;color:#aaa">加载中...</div></div>
        </div>

        <!-- 右：物种列表 -->
        <div class="content-panel">
            <div class="breadcrumb" id="breadcrumb">全部物种</div>
            <div class="search-bar">
                <input type="text" id="keyword" placeholder="搜索物种中文名..." onkeydown="if(event.key==='Enter') loadSpecies()"/>
                <button onclick="loadSpecies()">🔍 搜索</button>
            </div>
            <div class="species-grid" id="grid"><div class="empty">加载中...</div></div>
            <div class="pager" id="pager"></div>
        </div>
    </div>

<script>
var CAT = 'PLANT';
var CURRENT_TAXON = null;
var PAGE = 1, PAGESIZE = 10;

function switchCat(c) {
    CAT = c; CURRENT_TAXON = null; PAGE = 1;
    document.getElementById('tab-plant').classList.toggle('active', c==='PLANT');
    document.getElementById('tab-animal').classList.toggle('active', c==='ANIMAL');
    loadTree(null); loadSpecies();
}

function searchTree(kw) {
    if (!kw.trim()) { loadTree(null); return; }
    fetch(ctx + '/api/taxon/search?keyword=' + encodeURIComponent(kw))
        .then(r=>r.json()).then(d=>renderSearchResults(d.data, kw));
}

function loadTree(parentId) {
    var params = '?category=' + CAT;
    if (parentId) params += '&parentId=' + parentId;
    fetch(ctx + '/api/taxon/children' + params).then(r=>r.json()).then(d=>renderTreeChildren(parentId, d.data));
}

function renderTreeChildren(parentId, children) {
    var box = document.getElementById('treeBox');
    if (!parentId) {
        box.innerHTML = '<ul id="root"></ul>';
        fillTree(document.getElementById('root'), children);
    } else {
        // 找到对应 li 的子 ul
        var li = document.querySelector('[data-id="'+parentId+'"]');
        if (!li) return;
        var existing = li.querySelector('ul');
        if (existing) existing.remove();
        var ul = document.createElement('ul');
        fillTree(ul, children);
        li.appendChild(ul);
        li.querySelector('.toggle').textContent = '▼';
    }
}

function fillTree(ul, nodes) {
    nodes.forEach(function(n) {
        var li = document.createElement('li');
        li.setAttribute('data-id', n.taxonId);
        if (n.hasSpecies === 1) li.title = '物种节点';
        var toggle = document.createElement('span');
        toggle.className = 'toggle';
        toggle.textContent = '▶';
        toggle.onclick = function(e) {
            e.stopPropagation();
            var childUl = li.querySelector('ul');
            if (childUl) { childUl.remove(); toggle.textContent='▶'; }
            else if (n.hasSpecies !== 1) { loadTree(n.taxonId); }
        };
        var node = document.createElement('span');
        node.className = 'node';
        node.textContent = n.cnName + (n.latinName ? ' ('+n.latinName+')':'');
        node.onclick = function() { selectTaxon(n); };
        li.appendChild(toggle);
        li.appendChild(node);
        ul.appendChild(li);
    });
}

function selectTaxon(node) {
    CURRENT_TAXON = node.taxonId;
    document.querySelectorAll('.tree li').forEach(function(l){ l.classList.remove('active'); });
    document.querySelector('[data-id="'+node.taxonId+'"]').classList.add('active');
    // 面包屑
    fetch(ctx + '/api/taxon/'+node.taxonId+'/path').then(r=>r.json())
        .then(d=>document.getElementById('breadcrumb').textContent = d.data);
    PAGE = 1; loadSpecies();
}

function renderSearchResults(nodes, kw) {
    var box = document.getElementById('treeBox');
    box.innerHTML = '<ul id="root"></ul>';
    var ul = document.getElementById('root');
    (nodes||[]).forEach(function(n){
        var li = document.createElement('li');
        li.setAttribute('data-id', n.taxonId);
        li.onclick = function(){ selectTaxon(n); };
        var node = document.createElement('span');
        node.className = 'node';
        var hl = n.cnName.replace(new RegExp(kw,'gi'), m=>'<b style="color:#2e7d32">'+m+'</b>');
        node.innerHTML = hl + ' <span class="count">' + n.rank + '</span>';
        li.appendChild(node);
        ul.appendChild(li);
    });
}

function loadSpecies() {
    var url = ctx + '/api/species/list?pageNum='+PAGE+'&pageSize='+PAGESIZE
        + (CAT ? '&category='+CAT : '')
        + (CURRENT_TAXON ? '&taxonId='+CURRENT_TAXON : '')
        + '&keyword=' + encodeURIComponent(document.getElementById('keyword').value);
    fetch(url).then(r=>r.json()).then(d=>renderSpecies(d.data));
}

function renderSpecies(data) {
    var grid = document.getElementById('grid');
    if (!data.list || data.list.length === 0) { grid.innerHTML='<div class="empty">没有物种数据</div>'; }
    else {
        grid.innerHTML = data.list.map(function(s){
            return '<div class="sp-card" onclick="alert(\'物种详情: '+s.cnName+'\')">' +
                '<div class="cover">🌿</div>' +
                '<div class="info"><div class="cn">'+s.cnName+'</div>' +
                (s.latinName ? '<div class="la">'+s.latinName+'</div>' : '') + '</div></div>';
        }).join('');
    }
    renderPager(data);
}

function renderPager(data) {
    var p = document.getElementById('pager');
    if (!data.total || data.pages <= 1) { p.textContent = '共 '+(data.total||0)+' 条'; return; }
    var h = '共 '+data.total+' 条  ';
    h += '<button '+(data.pageNum<=1?'disabled':'')+' onclick="PAGE='+(data.pageNum-1)+';loadSpecies()">上一页</button>';
    for (var i=1;i<=data.pages;i++)
        h += '<button class="'+(i===data.pageNum?'active':'')+'" onclick="PAGE='+i+';loadSpecies()">'+i+'</button>';
    h += '<button '+(data.pageNum>=data.pages?'disabled':'')+' onclick="PAGE='+(data.pageNum+1)+';loadSpecies()">下一页</button>';
    p.innerHTML = h;
}

var ctx = '${pageContext.request.contextPath}';
loadTree(null); loadSpecies();
</script>
</body>
</html>
