<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：物种知识图谱
    路由：GET /page/knowledge/graph（PageController.knowledgeGraph）
    数据：无服务端属性；URL 参数 speciesId / entityId 用于定位节点
    交互：echarts 力导向图；调 /api/knowledge/graph 取节点与关系，点击节点看描述
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>知识图谱 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <script src="${pageContext.request.contextPath}/static/vendor/echarts/echarts.min.js"></script>
    <style>
        #chart { width:100%; height:620px; }
        #info { font-size:13px; color:var(--muted); min-height:40px; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 图谱面板 --%>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">KNOWLEDGE GRAPH</span>
            <h1>物种知识图谱</h1>
            <p>检索物种关联的生境、行为、食物关系，点击节点查看描述。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 图谱面板：查询条件 + 图表画布 + 说明文字 --%>
    <div class="panel">
        <div class="filter-bar">
            <input id="speciesId" class="form-control" style="width:180px;" placeholder="物种名称或ID"/>
            <input id="entityId" class="form-control" style="width:180px;" placeholder="生境、行为、食物或ID"/>
            <button class="btn-app" onclick="loadGraph()">查询</button>
            <button class="btn-app secondary" onclick="resetGraph()">显示全部</button>
        </div>
        <div id="chart"></div>
        <div id="info">点击节点查看描述；拖拽可调整布局。</div>
    </div>
</main>

<%-- 内联脚本：取数与渲染 echarts 关系图，支持从问答引用直达 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var chart = echarts.init(document.getElementById('chart'));
    var CATS = ['物种', '生境', '行为', '食物', '观察'];

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    var info = document.getElementById('info');
    var currentRequest = 0;
    function fetchGraph(sp, en, key, shared) {
        var q = new URLSearchParams(), request = ++currentRequest;
        if (sp) q.set('speciesId', sp);
        if (en) q.set('entityId', en);
        if (key) q.set('nodeKey', key);
        if (shared) q.set('sharedHabitat', 'true');
        info.textContent = '查询中…';
        fetch(ctx + '/api/knowledge/graph?' + q.toString()).then(r => r.json()).then(d => {
            if (request !== currentRequest) return;
            if (d.code !== 0) throw new Error(d.msg || '查询失败');
            // 只显示图例中的节点及其相互关系，保留可见类型的独立物种。
            var visible = new Set(d.data.nodes.filter(n => CATS.includes(n.category)).map(n => n.id));
            var edges = d.data.edges.filter(e => visible.has(e.source) && visible.has(e.target));
            var connected = new Set();
            edges.forEach(e => { connected.add(e.source); connected.add(e.target); });
            d.data.nodes = d.data.nodes.filter(n => visible.has(n.id) && (!d.data.edges.length || connected.has(n.id)));
            d.data.edges = edges;
            render(d.data);
            var count = d.data.nodes.length;
            info.textContent = count ? count + ' 个节点，' + d.data.edges.length + ' 条关系。点击节点查看详情。'
                : (shared ? '未找到同生境的其他物种' : sp && en ? '未找到两者之间的直接关系' : '未找到匹配的节点');
            if (key && count) showNode(d.data.nodes.find(n => n.id === key));
        }).catch(function (e) {
            if (request !== currentRequest) return;
            chart.clear();
            info.textContent = e.message || '加载失败';
        });
    }

    function showNode(node) {
        if (!node) return;
        info.innerHTML = '<b>' + esc(node.name) + ' (' + esc(node.id) + ')</b>：' + esc(node.description || '暂无描述');
    }

    function render(data) {
        var nodes = (data.nodes || []).map(function (n) {
            var cat = CATS.indexOf(n.category);
            return {
                id: n.id,
                name: n.name,
                category: cat,
                symbolSize: n.type === 'SPECIES' ? 46 : 34,
                description: n.description || ''
            };
        });
        // 同一对节点可能同时存在多条关系，分开画以免关系名重叠。
        var groups = new Map();
        var links = (data.edges || []).map(function (e) {
            var key = [e.source, e.target].sort().join(':');
            if (!groups.has(key)) groups.set(key, []);
            groups.get(key).push(e);
            return { source: e.source, target: e.target, label: { show: true, formatter: e.label } };
        });

        links.forEach(function (link, index) {
            var pair = groups.get([link.source, link.target].sort().join(':'));
            if (pair.length < 2) return;
            var offset = pair.indexOf(data.edges[index]) - (pair.length - 1) / 2;
            link.lineStyle = { curveness: offset * (link.source < link.target ? 0.55 : -0.55) };
        });

        chart.setOption({
            tooltip: { formatter: function (p) {
                if (p.dataType === 'edge') return p.data.label ? esc(p.data.label.formatter) : '';
                return esc(p.data.name) + (p.data.description ? '<br/>' + esc(p.data.description) : '');
            }},
            legend: [{ data: CATS.filter(function (name, i) {
                return nodes.some(function (n) { return n.category === i; });
            }) }],
            series: [{
                type: 'graph',
                layout: 'force',
                roam: true,
                draggable: true,
                label: { show: true, position: 'right', fontSize: 12 },
                edgeSymbol: ['none', 'arrow'],
                edgeSymbolSize: 8,
                force: { repulsion: 260, edgeLength: 120 },
                categories: CATS.map(function (c) { return { name: c }; }),
                data: nodes,
                links: links,
                lineStyle: { color: '#90a4ae', curveness: 0.1 }
            }]
        }, true);

        chart.off('click');
        chart.on('click', function (p) {
            if (p.dataType === 'node') {
                showNode(p.data);
            }
        });
    }

    function loadGraph() {
        var sp = document.getElementById('speciesId').value.trim();
        var en = document.getElementById('entityId').value.trim();
        fetchGraph(sp || null, en || null);
    }

    function resetGraph() {
        document.getElementById('speciesId').value = '';
        document.getElementById('entityId').value = '';
        fetchGraph(null, null);
    }

    ['speciesId','entityId'].forEach(function (id) {
        document.getElementById(id).addEventListener('keydown', function (e) {
            if (e.key === 'Enter' && !e.isComposing) loadGraph();
        });
    });
    window.addEventListener('resize', function () { chart.resize(); });
    // 支持从智能问答的回答引用直接打开某个知识条目：/page/knowledge/graph?entityId=5
    (function initFromQuery() {
        var qs = new URLSearchParams(location.search);
        var sp = qs.get('speciesId'), en = qs.get('entityId');
        if (sp) document.getElementById('speciesId').value = sp;
        if (en) document.getElementById('entityId').value = en;
        fetchGraph(sp, en, qs.get('nodeKey'), qs.get('sharedHabitat') === 'true');
    })();
</script>
</body>
</html>
