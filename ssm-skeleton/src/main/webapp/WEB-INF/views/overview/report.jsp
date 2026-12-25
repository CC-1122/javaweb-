<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：超级管理员系统概览（统计卡片 + 图表 + 地图 + 明细）
    路由：GET /page/overview/report（SamplePageController.overviewReport，仅 ADMIN/SUPER_ADMIN）
    数据：request 属性 queryString；application 的 PLATFORM_NAME；筛选值来自 URL 参数并在脚本中回填
    交互：/api/overview/stats/** 系列接口取统计；echarts 画图、Leaflet 画点位；导出链接指向 /api/export/**
    说明：页面顶部 c:set 计算 areaQs，用于给导出链接带上作业区筛选
--%>
<c:set var="areaQs" value=""/>
<c:if test="${not empty param.areaId}">
    <c:catch var="_parseErr"><c:set var="_aid" value="${param.areaId + 0}"/></c:catch>
    <c:if test="${empty _parseErr and _aid > 0}"><c:set var="areaQs" value="?workAreaId=${_aid}"/></c:if>
</c:if>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>系统概览 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <link href="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.css" rel="stylesheet"/>
    <style>
        .card-num { font-size:26px; font-weight:700; color:var(--forest-950); font-variant-numeric:tabular-nums; }
        .card-label { font-size:12px; color:var(--muted); }
        #cards .panel { transition:transform .18s ease, box-shadow .18s ease, border-color .18s ease; }
        @media (hover:hover) and (pointer:fine) {
            #cards .panel:hover { transform:translateY(-2px); box-shadow:var(--shadow); border-color:var(--forest-100); }
        }
        #map { height:360px; border-radius:8px; }
        .chart { height:300px; }
        tr.clickable { cursor:pointer; }
        tr.clickable:hover { background:var(--forest-50); }
        @media (max-width:700px) {
            .chart { height:280px; }
            #map { height:320px; }
        }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" role="main" class="app-main page-shell">

    <div class="page-heading">
        <div>
            <span class="eyebrow">SYSTEM OVERVIEW</span>
            <h1>超级管理员概览</h1>
            <p>汇总物种、样本、观察与任务数据，可按单位、作业区、类别和日期筛选。</p>
        </div>
        <div class="heading-actions">
            <span class="text-muted">👤 <c:out value="${sessionScope.LOGIN_USER.realName}"/></span>
            <span class="text-muted" id="scopeInfo"></span>
            <span class="text-muted" id="statsTime"></span>
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/index.jsp">首页</a>
        </div>
    </div>

    <%-- 筛选栏：日期、单位、作业区、类别 --%>
    <!-- 四维筛选 -->
    <div class="filter-bar">
        <input type="date" id="startDate" class="form-control" style="width:150px;"/>
        <span class="text-muted">至</span>
        <input type="date" id="endDate" class="form-control" style="width:150px;"/>
        <select id="orgId" class="form-select" style="width:180px;">
            <option value="">全部单位</option>
        </select>
        <select id="areaId" class="form-select" style="width:200px;">
            <option value="">全部作业区</option>
        </select>
        <select id="category" class="form-select" style="width:140px;">
            <option value="">动物+植物</option>
            <option value="ANIMAL">动物</option>
            <option value="PLANT">植物</option>
        </select>
        <button class="btn-app" onclick="applyFilters()">查询</button>
        <button class="btn-app secondary" onclick="resetFilters()">重置</button>
    </div>

    <%-- 数据导出区：四个 CSV 导出链接（自动带当前作业区筛选） --%>
    <!-- 数据导出：CSV（UTF-8 BOM），按当前账号数据权限过滤，自动携带当前作业区筛选 -->
    <div class="panel" style="margin-top:16px;">
        <div style="font-weight:600;color:var(--forest-950);margin-bottom:10px;">
            数据导出
            <span class="text-muted" style="font-size:12px;">CSV 格式，Excel 可直接打开；已按当前账号数据权限过滤（超级管理员全量 / 单位管理员本单位 / 普通用户仅本人）</span>
        </div>
        <div class="d-flex flex-wrap gap-2">
            <a class="btn-app" href="${pageContext.request.contextPath}/api/export/points${areaQs}">计划/采集点位</a>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/api/export/samples${areaQs}">样本</a>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/api/export/gps${areaQs}">观察定位</a>
            <a class="btn-app secondary" href="${pageContext.request.contextPath}/api/export/acceptance">任务验收结果</a>
        </div>
    </div>

    <%-- 统计卡片容器（脚本渲染） --%>
    <!-- 统计卡片 -->
    <div class="row g-2 mt-1" id="cards"></div>

    <%-- 三类图表：任务状态分布、样本按物种、介质占比 --%>
    <!-- 三类图表：任务状态 / 物种样本 / 介质占比 -->
    <div class="row g-3">
        <div class="col-lg-4">
            <div class="panel">
                <div class="mb-2" style="font-weight:600;color:var(--forest-950);">任务状态分布</div>
                <div id="chartTask" class="chart"></div>
            </div>
        </div>
        <div class="col-lg-4">
            <div class="panel">
                <div class="mb-2" style="font-weight:600;color:var(--forest-950);">
                    样本按物种分布
                    <span class="text-muted" style="font-size:12px;">点击柱子看明细</span>
                </div>
                <div id="chartSpecies" class="chart"></div>
            </div>
        </div>
        <div class="col-lg-4">
            <div class="panel">
                <div class="mb-2" style="font-weight:600;color:var(--forest-950);">
                    样本介质占比
                    <span class="text-muted" style="font-size:12px;">点击扇区看明细</span>
                </div>
                <div id="chartMedia" class="chart"></div>
            </div>
        </div>
    </div>

    <%-- 地理分布地图（Leaflet + 瓦片配置） --%>
    <!-- 地图 -->
    <div class="panel">
        <div class="mb-2" style="font-weight:600;color:var(--forest-950);">
            地理分布（点击标记按作业区联动）
            <span class="text-muted" style="font-size:12px;">点位由数据库聚合生成</span>
        </div>
        <div id="map"></div>
    </div>

    <%-- 物种 × 介质明细表（点击行进入样本明细） --%>
    <!-- 明细：物种 × 介质；点击进入样本明细 -->
    <div class="section-heading" style="margin-top:24px;">
        <div>
            <h2>物种样本明细</h2>
            <p>点击行进入样本列表</p>
        </div>
    </div>
    <div class="data-panel">
        <div class="table-responsive">
            <table class="table table-sm table-hover">
                <thead class="table-light">
                <tr><th>物种</th><th>类别</th><th>图像</th><th>音频</th><th>合计</th></tr>
                </thead>
                <tbody id="speciesBody">
                <tr><td colspan="5" class="text-muted">加载中…</td></tr>
                </tbody>
            </table>
        </div>
    </div>
</main>

<%-- 图表与地图依赖：echarts、Leaflet、地图配置 --%>
<script src="${pageContext.request.contextPath}/static/vendor/echarts/echarts.min.js"></script>
<script src="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.js"></script>
<%@ include file="/WEB-INF/views/common/map-config.jspf" %>
<%-- 内联脚本：筛选、统计加载、卡片滚动数字、图表与地图渲染 --%>
<script>
    var ctx = '${pageContext.request.contextPath}';
    var qs = new URLSearchParams(location.search);

    document.getElementById('startDate').value = qs.get('startDate') || '';
    document.getElementById('endDate').value   = qs.get('endDate') || '';
    document.getElementById('category').value  = qs.get('category') || '';

    function filters() {
        var p = [];
        ['startDate', 'endDate', 'category'].forEach(function (k) {
            var v = document.getElementById(k).value;
            if (v) p.push(k + '=' + encodeURIComponent(v));
        });
        var org = document.getElementById('orgId').value;
        if (org) p.push('orgId=' + org);
        var area = document.getElementById('areaId').value;
        if (area) p.push('areaId=' + area);
        return p.join('&');
    }

    function applyFilters() {
        var p = filters();
        location.href = ctx + '/page/overview/report' + (p ? '?' + p : '');
    }

    function resetFilters() {
        location.href = ctx + '/page/overview/report';
    }

    /** 进入样本明细，带上当前筛选 */
    function goDetail(extra) {
        var q = [];
        if (extra) q.push(extra);
        var f = filters();
        if (f) q.push(f);
        location.href = ctx + '/page/overview/samples?' + q.join('&');
    }

    function get(url) {
        return fetch(ctx + url, { headers: { 'X-Requested-With': 'XMLHttpRequest' } })
            .then(function (r) { return r.json(); })
            .then(function (d) {
                if (d.code !== 0) throw new Error(d.msg || '加载失败');
                return d.data;
            });
    }

    function withSuffix(path, extra) {
        var f = filters();
        var q = [];
        if (f) q.push(f);
        if (extra) q.push(extra);
        return path + (q.length ? '?' + q.join('&') : '');
    }

    // 下拉数据（复用现有接口）；返回 Promise，保证筛选值就绪后再取数
    function loadOptions() {
        var p1 = fetch(ctx + '/api/org/list?pageNum=1&pageSize=100')
            .then(function (r) { return r.json(); })
            .then(function (d) {
                if (d.code !== 0) return;
                var sel = document.getElementById('orgId');
                (d.data.list || []).forEach(function (o) {
                    var op = document.createElement('option');
                    op.value = o.orgId; op.textContent = o.name;
                    sel.appendChild(op);
                });
                sel.value = qs.get('orgId') || '';
            });
        var p2 = fetch(ctx + '/api/area/list?pageNum=1&pageSize=100')
            .then(function (r) { return r.json(); })
            .then(function (d) {
                if (d.code !== 0) return;
                var sel = document.getElementById('areaId');
                (d.data.list || []).forEach(function (a) {
                    var op = document.createElement('option');
                    op.value = a.areaId; op.textContent = a.name;
                    sel.appendChild(op);
                });
                sel.value = qs.get('areaId') || '';
            });
        return Promise.all([p1, p2]);
    }

    var CARD_KEYS = [
        ['speciesTotal', '物种总数'], ['animalCount', '动物'], ['plantCount', '植物'],
        ['sampleTotal', '样本总数'], ['sampleImage', '图像样本'], ['sampleAudio', '音频样本'],
        ['sampleUnidentified', '待鉴定样本'], ['observationTotal', '观察记录'],
        ['areaCount', '作业区'], ['taskTotal', '任务总数'], ['userCount', '活跃用户'],
        ['expertQuestionPending', '待分派问题']
    ];

    function renderCards(m) {
        var html = '';
        CARD_KEYS.forEach(function (kv) {
            html += '<div class="col-6 col-md-3 col-lg-2">'
                 +  '<div class="panel text-center" style="padding:14px;margin-top:8px;">'
                 +  '<div class="card-num">' + (m[kv[0]] == null ? 0 : m[kv[0]]) + '</div>'
                 +  '<div class="card-label">' + kv[1] + '</div></div></div>';
        });
        document.getElementById('cards').innerHTML = html;
        Array.prototype.forEach.call(document.querySelectorAll('#cards .card-num'), function (el) {
            countUp(el, 800);
        });
        document.getElementById('statsTime').textContent = '统计时间：' + (m.statsTime || '');
    }

    var prefersReducedMotion = !!(window.matchMedia
        && window.matchMedia('(prefers-reduced-motion: reduce)').matches);

    /** 按原文本的小数位与千分位格式渲染数字 */
    function formatCount(v, decimals, grouping) {
        var s = decimals > 0 ? v.toFixed(decimals) : String(Math.round(v));
        if (grouping) {
            var seg = s.split('.');
            seg[0] = seg[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',');
            s = seg.join('.');
        }
        return s;
    }

    /** 从 0 缓动到元素内的目标数字，保留前后缀（单位/百分比）与非数字文本 */
    function countUp(el, duration) {
        var text = el.textContent;
        var hit = /-?\d[\d,]*(?:\.\d+)?/.exec(text);
        if (!hit) return;
        var raw = hit[0];
        var target = parseFloat(raw.replace(/,/g, ''));
        if (!isFinite(target)) return;
        var dot = raw.indexOf('.');
        var decimals = dot > -1 ? raw.length - dot - 1 : 0;
        var grouping = raw.indexOf(',') > -1;
        var prefix = text.slice(0, hit.index);
        var suffix = text.slice(hit.index + raw.length);
        function paint(v) {
            el.textContent = prefix + formatCount(v, decimals, grouping) + suffix;
        }
        if (prefersReducedMotion || duration <= 0) {
            paint(target);
            return;
        }
        var start = null;
        function step(ts) {
            if (start === null) start = ts;
            var p = Math.min(1, (ts - start) / duration);
            paint(target * (1 - Math.pow(1 - p, 3)));
            if (p < 1) {
                window.requestAnimationFrame(step);
            } else {
                paint(target);
            }
        }
        paint(0);
        window.requestAnimationFrame(step);
    }

    var chartTask = echarts.init(document.getElementById('chartTask'));
    var chartSpecies = echarts.init(document.getElementById('chartSpecies'));
    var chartMedia = echarts.init(document.getElementById('chartMedia'));

    var STATUS_NAME = {
        DRAFT: '草稿', TO_ACCEPT: '待接收', TO_START: '待开始', IN_PROGRESS: '进行中',
        TO_ACCEPTANCE: '待验收', NEED_FIX: '待补正', COMPLETED: '已完成', CANCELLED: '已取消'
    };

    function renderTaskChart(data) {
        var names = [], values = [];
        Object.keys(data).forEach(function (k) {
            names.push(STATUS_NAME[k] || k);
            values.push(data[k]);
        });
        chartTask.setOption({
            tooltip: { trigger: 'axis' },
            grid: { left: 50, right: 20, top: 20, bottom: 50 },
            xAxis: { type: 'category', data: names, axisLabel: { rotate: 30, fontSize: 11 } },
            yAxis: { type: 'value', minInterval: 1 },
            series: [{ type: 'bar', data: values, barMaxWidth: 36,
                       itemStyle: { color: '#27624b' } }]
        });
    }

    var speciesTop = [];

    function renderSpeciesChart(list) {
        speciesTop = (list || []).slice(0, 10).reverse();
        chartSpecies.setOption({
            tooltip: { trigger: 'axis' },
            grid: { left: 110, right: 30, top: 30, bottom: 30 },
            xAxis: { type: 'value', minInterval: 1 },
            yAxis: { type: 'category', data: speciesTop.map(function (x) { return x.name; }),
                     axisLabel: { fontSize: 11 } },
            legend: { top: 0 },
            series: [
                { name: '图像', type: 'bar', stack: 'total',
                  data: speciesTop.map(function (x) { return x.imageCount; }),
                  itemStyle: { color: '#1565c0' } },
                { name: '音频', type: 'bar', stack: 'total',
                  data: speciesTop.map(function (x) { return x.audioCount; }),
                  itemStyle: { color: '#6a1b9a' } }
            ]
        }, true);
    }

    // 点击物种柱子 → 明细
    chartSpecies.on('click', function (p) {
        var item = speciesTop[p.dataIndex];
        if (!item) return;
        if (item.speciesId) goDetail('speciesId=' + item.speciesId);
        else goDetail('unidentified=true');
    });

    function renderMediaChart(list) {
        var data = (list || []).map(function (x) {
            return { name: x.mediaType, value: x.cnt };
        });
        chartMedia.setOption({
            tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
            legend: { bottom: 0 },
            series: [{
                type: 'pie',
                radius: ['40%', '65%'],
                center: ['50%', '45%'],
                data: data,
                label: { formatter: '{b}\n{c}' }
            }]
        }, true);
    }

    // 点击介质扇区 → 明细
    chartMedia.on('click', function (p) {
        if (p && p.name) goDetail('mediaType=' + p.name);
    });

    var initialCenter = SENZHI_MAP.toDisplay(105, 35);
    var map = L.map('map').setView(initialCenter, 4);

    SENZHI_MAP.createTileLayer({
        onTileError: function () {
            if (window.Senzhi) Senzhi.toast('高德底图加载失败，仅显示点位', 'error');
        }
    }).addTo(map);

    var markerLayer = L.layerGroup().addTo(map);

    function renderMap(points) {
        markerLayer.clearLayers();
        if (!points || !points.length) return;
        var bounds = [];
        points.forEach(function (p) {
            if (p.lng == null || p.lat == null) return;
            var display = SENZHI_MAP.toDisplay(p.lng, p.lat);
            var mk = L.marker(display).addTo(markerLayer);
            mk.bindPopup((p.label || '') + '<br/>'
                + (p.count != null ? ('记录数：' + p.count) : ''));
            mk.on('click', function () {
                if (p.id && confirm('按作业区 #' + p.id + ' 联动筛选？')) {
                    document.getElementById('areaId').value = p.id;
                    applyFilters();
                }
            });
            bounds.push(display);
        });
        if (bounds.length) map.fitBounds(bounds, { padding: [20, 20] });
    }

    function renderSpeciesTable(list) {
        var tb = document.getElementById('speciesBody');
        if (!list || !list.length) {
            tb.innerHTML = '<tr><td colspan="5" class="text-muted text-center">暂无数据</td></tr>';
            return;
        }
        tb.innerHTML = list.map(function (x, idx) {
            return '<tr class="clickable" data-idx="' + idx + '">'
                 + '<td>' + x.cnName + '</td><td>' + x.category + '</td>'
                 + '<td>' + x.imageCount + '</td><td>' + x.audioCount + '</td>'
                 + '<td>' + x.total + '</td></tr>';
        }).join('');
        Array.prototype.forEach.call(tb.querySelectorAll('tr'), function (tr) {
            tr.addEventListener('click', function () {
                var x = list[parseInt(tr.getAttribute('data-idx'), 10)];
                if (!x) return;
                if (x.speciesId) goDetail('speciesId=' + x.speciesId);
                else goDetail('unidentified=true');
            });
        });
    }

    /** 当前统计范围描述，避免误读数字含义 */
    function scopeText() {
        function selText(id, fallback) {
            var el = document.getElementById(id);
            if (!el || el.selectedIndex < 0) return fallback;
            var t = el.options[el.selectedIndex].text;
            return t || fallback;
        }
        var start = document.getElementById('startDate').value || '不限';
        var end = document.getElementById('endDate').value || '不限';
        return '范围：' + selText('orgId', '全部单位')
             + ' / ' + selText('areaId', '全部作业区')
             + ' / ' + selText('category', '动物+植物')
             + ' / ' + start + '~' + end;
    }

    function loadAll() {
        document.getElementById('scopeInfo').textContent = scopeText();
        get(withSuffix('/api/overview/stats/summary'))
            .then(renderCards)
            .catch(function (e) { alert(e.message); });
        get(withSuffix('/api/overview/stats/task-status')).then(renderTaskChart);
        get(withSuffix('/api/overview/stats/sample-by-species', 'limit=10')).then(renderSpeciesChart);
        get(withSuffix('/api/overview/stats/sample-by-media')).then(renderMediaChart);
        get(withSuffix('/api/overview/stats/geo', 'type=area')).then(renderMap);
        get(withSuffix('/api/overview/stats/species-media')).then(renderSpeciesTable);
    }

    loadOptions().then(loadAll);

    window.addEventListener('resize', function () {
        chartTask.resize();
        chartSpecies.resize();
        chartMedia.resize();
        map.invalidateSize();
    });
</script>
</body>
</html>
