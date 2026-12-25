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
            <p>检索物种与实体关联的生境、行为、食物关系，点击节点查看描述。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 图谱面板：查询条件 + 图表画布 + 说明文字 --%>
    <div class="panel">
        <div class="filter-bar">
            <input id="speciesId" class="form-control" style="width:180px;" placeholder="物种ID（可选）"/>
            <input id="entityId" class="form-control" style="width:180px;" placeholder="实体ID（可选）"/>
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
    var CATS = ['物种', '生境', '行为', '食物'];

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;')
            .replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function fetchGraph(spId, enId) {
        var url = ctx + '/api/knowledge/graph';
        var q = [];
        if (spId) q.push('speciesId=' + spId);
        if (enId) q.push('entityId=' + enId);
        if (q.length) url += '?' + q.join('&');

        fetch(url).then(r => r.json()).then(d => {
            if (d.code !== 0) { alert(d.msg || '加载失败'); return; }
            render(d.data);
        }).catch(() => alert('网络错误'));
    }

    function render(data) {
        var nodes = (data.nodes || []).map(function (n) {
            var cat = CATS.indexOf(n.category);
            return {
                id: n.id,
                name: n.name,
                category: cat >= 0 ? cat : 0,
                symbolSize: n.type === 'SPECIES' ? 46 : 34,
                description: n.description || ''
            };
        });
        var links = (data.edges || []).map(function (e) {
            return { source: e.source, target: e.target, label: { show: true, formatter: e.label } };
        });

        chart.setOption({
            tooltip: { formatter: function (p) {
                if (p.dataType === 'edge') return p.data.label ? p.data.label.formatter : '';
                return esc(p.data.name) + (p.data.description ? '<br/>' + esc(p.data.description) : '');
            }},
            legend: [{ data: CATS }],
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
                document.getElementById('info').innerHTML =
                    '<b>' + esc(p.data.name) + '</b>：' + esc(p.data.description || '暂无描述');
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

    window.addEventListener('resize', function () { chart.resize(); });
    // 支持从智能问答的回答引用直接打开某个知识条目：/page/knowledge/graph?entityId=5
    (function initFromQuery() {
        var qs = new URLSearchParams(location.search);
        var sp = qs.get('speciesId'), en = qs.get('entityId');
        if (sp) document.getElementById('speciesId').value = sp;
        if (en) document.getElementById('entityId').value = en;
        fetchGraph(sp || null, en || null);
    })();
</script>
</body>
</html>
