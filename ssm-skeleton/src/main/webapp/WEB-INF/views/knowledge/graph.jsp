<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>知识图谱 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <script src="${pageContext.request.contextPath}/static/vendor/echarts/echarts.min.js"></script>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .panel { background:#fff; border-radius:10px; padding:16px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:18px; }
        #chart { width:100%; height:620px; }
        #info { font-size:13px; color:#555; min-height:40px; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="container-fluid" style="max-width:1400px;padding:16px;">
    <div class="d-flex justify-content-between align-items-center">
        <h4 style="color:#1e3a5f;margin:0;">🕸️ 物种知识图谱</h4>
        <div>
            <span class="text-muted me-3">👤 ${sessionScope.LOGIN_USER.realName}</span>
            <a class="btn btn-sm btn-outline-secondary" href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <div class="panel">
        <div class="d-flex gap-2 mb-2">
            <input id="speciesId" class="form-control" style="width:180px;" placeholder="物种ID（可选）"/>
            <input id="entityId" class="form-control" style="width:180px;" placeholder="实体ID（可选）"/>
            <button class="btn btn-success btn-sm" onclick="loadGraph()">查询</button>
            <button class="btn btn-outline-secondary btn-sm" onclick="resetGraph()">显示全部</button>
        </div>
        <div id="chart"></div>
        <div id="info">点击节点查看描述；拖拽可调整布局。</div>
    </div>
</div>

<script>
    var ctx = '${pageContext.request.contextPath}';
    var chart = echarts.init(document.getElementById('chart'));
    var CATS = ['物种', '生境', '行为', '食物'];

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
                return p.data.name + (p.data.description ? '<br/>' + p.data.description : '');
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
                    '<b>' + p.data.name + '</b>：' + (p.data.description || '暂无描述');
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
    fetchGraph(null, null);
</script>
</body>
</html>
