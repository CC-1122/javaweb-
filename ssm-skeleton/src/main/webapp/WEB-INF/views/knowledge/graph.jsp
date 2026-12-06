<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>知识图谱 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <script src="${pageContext.request.contextPath}/static/vendor/echarts/echarts.min.js"></script>
    <style>
        #chart { width:100%; height:clamp(340px, 65vh, 620px); }
        .graph-node-picker { width: min(100%, 360px); }
        #graphStatus { min-height: 1.5em; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">KNOWLEDGE GRAPH</span>
            <h1>物种知识图谱</h1>
            <p>查看物种、生境、食物和公开观察之间的关系。选择节点查看详情，选择连线查看来源。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <div class="panel">
        <form id="graphSearch" class="filter-bar">
            <input id="speciesId" class="form-control" type="number" min="1" step="1"
                   style="width:180px;" placeholder="物种 ID" aria-label="物种 ID"/>
            <input id="entityId" class="form-control" type="number" min="1" step="1"
                   style="width:180px;" placeholder="实体 ID" aria-label="实体 ID"/>
            <button class="btn-app" type="submit">查询</button>
            <button class="btn-app secondary" id="clearGraph" type="button">显示全部</button>
        </form>
        <p id="graphStatus" class="text-muted mb-0" role="status"></p>
        <div id="chart"></div>
        <label class="form-label" for="graphNode">查看节点详情</label>
        <select id="graphNode" class="form-select graph-node-picker" disabled>
            <option value="">请选择节点</option>
        </select>
        <section id="info" aria-live="polite" class="mt-3"></section>
    </div>
</main>

<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = Senzhi.ctx;
    var chart = echarts.init(document.getElementById('chart'));
    var categories = ['物种', '生境', '行为', '食物', '实体', '观察记录'];
    var nodePicker = document.getElementById('graphNode');
    var info = document.getElementById('info');
    var statusText = document.getElementById('graphStatus');
    var speciesField = document.getElementById('speciesId');
    var entityField = document.getElementById('entityId');
    var nodesById = new Map();
    var graphRequest = 0;
    var detailRequest = 0;

    function graphQuery(speciesId, entityId) {
        var params = new URLSearchParams();
        if (entityId) params.set('entityId', entityId);
        else if (speciesId) params.set('speciesId', speciesId);
        var query = params.toString();
        return query ? '?' + query : '';
    }

    function fetchGraph(query) {
        var request = ++graphRequest;
        var focus = entityField.value ? 'E' + Number(entityField.value)
            : speciesField.value ? 'S' + Number(speciesField.value) : '';
        detailRequest++;
        chart.clear();
        nodesById.clear();
        nodePicker.length = 1;
        nodePicker.disabled = true;
        info.textContent = '';
        statusText.textContent = '正在读取图谱…';
        Senzhi.api('/api/knowledge/graph' + query).then(function (data) {
            if (request !== graphRequest) return;
            render(data);
            if (nodesById.has(focus)) {
                nodePicker.value = focus;
                showNode(focus);
            }
        }).catch(function (error) {
            if (request === graphRequest) statusText.textContent = error.message || '图谱加载失败';
        });
    }

    function render(data) {
        var nodes = (data.nodes || []).map(function (node) {
            nodesById.set(node.id, node);
            nodePicker.add(new Option(node.name + '（' + node.category + '）', node.id));
            var category = categories.indexOf(node.category);
            return {
                id: node.id,
                name: node.name,
                category: category >= 0 ? category : categories.indexOf('实体'),
                symbolSize: node.type === 'SPECIES' ? 46 : 34,
                description: node.description || ''
            };
        });
        var links = (data.edges || []).map(function (edge) {
            return {
                source: edge.source, target: edge.target,
                relationLabel: edge.label, provenance: edge.provenance,
                label: { show: true, formatter: function () { return edge.label; } }
            };
        });
        nodePicker.disabled = nodes.length === 0;
        statusText.textContent = !nodes.length ? '暂无可公开展示的图谱数据。'
            : !links.length ? '当前节点暂无公开关系或观察。' : '';

        chart.setOption({
            tooltip: { formatter: function (p) {
                if (p.dataType === 'edge') {
                    return Senzhi.esc(p.data.relationLabel) + '<br/>来源：' + Senzhi.esc(p.data.provenance || '未注明');
                }
                return Senzhi.esc(p.data.name) + (p.data.description ? '<br/>' + Senzhi.esc(p.data.description) : '');
            }},
            legend: [{ data: categories }],
            series: [{
                type: 'graph',
                layout: 'force',
                roam: true,
                draggable: true,
                label: { show: true, position: 'right', fontSize: 12 },
                edgeSymbol: ['none', 'arrow'],
                edgeSymbolSize: 8,
                force: { repulsion: 260, edgeLength: 120 },
                categories: categories.map(function (category) { return { name: category }; }),
                data: nodes,
                links: links,
                lineStyle: { color: '#90a4ae', curveness: 0.1 }
            }]
        }, true);

    }

    function appendInfo(tag, content) {
        var element = document.createElement(tag);
        element.textContent = content;
        info.appendChild(element);
        return element;
    }

    function appendLink(text, path) {
        var link = appendInfo('a', text);
        link.className = 'btn-app secondary';
        link.href = ctx + path;
    }

    function showNode(id) {
        var request = ++detailRequest;
        var node = nodesById.get(id);
        info.textContent = '';
        if (!node) return;
        appendInfo('h2', node.name).className = 'h5';
        if (node.description || node.type !== 'OBSERVATION') {
            appendInfo('p', node.description || '暂无描述');
        }
        if (node.provenance) appendInfo('p', '来源：' + node.provenance).className = 'text-muted';
        var ref = encodeURIComponent(node.refId);
        if (node.type === 'SPECIES') {
            appendLink('打开物种详情', '/page/species/detail?speciesId=' + ref);
        } else if (node.type === 'ENTITY') {
            appendLink('查看此实体的关系', '/page/knowledge/graph?entityId=' + ref);
        } else if (node.type === 'OBSERVATION') {
            var summary = appendInfo('p', '正在读取公开观察摘要…');
            Senzhi.api('/api/knowledge/observation/' + ref).then(function (observation) {
                if (request !== detailRequest) return;
                summary.textContent = '观察日期：' + Senzhi.dateText(observation.observationDate)
                    + ' · 数量：' + (observation.quantity == null ? '未记录' : observation.quantity);
                appendLink('打开关联物种详情', '/page/species/detail?speciesId=' + encodeURIComponent(observation.speciesId));
            }).catch(function (error) {
                if (request === detailRequest) summary.textContent = error.message || '公开观察摘要读取失败';
            });
        }
    }

    chart.on('click', function (event) {
        if (event.dataType === 'node') {
            nodePicker.value = event.data.id;
            showNode(event.data.id);
            info.scrollIntoView({ block: 'nearest' });
        } else if (event.dataType === 'edge') {
            detailRequest++;
            info.textContent = '';
            nodePicker.value = '';
            appendInfo('h2', event.data.relationLabel).className = 'h5';
            appendInfo('p', '来源：' + (event.data.provenance || '未注明'));
            info.scrollIntoView({ block: 'nearest' });
        }
    });
    nodePicker.addEventListener('change', function () { showNode(nodePicker.value); });

    function readLocation() {
        var params = new URLSearchParams(window.location.search);
        speciesField.value = params.get('speciesId') || '';
        entityField.value = params.get('entityId') || '';
        fetchGraph(graphQuery(speciesField.value, entityField.value));
    }

    function changeFocus(speciesId, entityId) {
        var query = graphQuery(speciesId, entityId);
        history.pushState(null, '', window.location.pathname + query);
        readLocation();
    }

    document.getElementById('graphSearch').addEventListener('submit', function (event) {
        event.preventDefault();
        changeFocus(speciesField.value, entityField.value);
    });
    document.getElementById('clearGraph').addEventListener('click', function () { changeFocus('', ''); });
    window.addEventListener('popstate', readLocation);
    window.addEventListener('resize', function () { chart.resize(); });
    readLocation();
});
</script>
</body>
</html>
