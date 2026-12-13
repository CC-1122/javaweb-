<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：物种档案详情
    路由：GET /page/species/detail（PageController.speciesDetail）
    数据：物种 ID 从 URL 参数 speciesId 取（服务端不注入数据）；登录态由 session 的 LOGIN_USER 判断
    交互：/api/species/{id} 取档案、/api/sample/by-species/{id} 取媒体样本；收藏按钮调 /api/favorite
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>物种档案 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：返回链接 + 详情容器（内容由脚本渲染） --%>
<main id="mainContent" class="app-main page-shell narrow" style="width:min(1160px,calc(100% - 40px))">
    <a class="btn-app secondary" id="backLink" href="${pageContext.request.contextPath}/page/species/list" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回图鉴</a>
    <div id="detailContent"><div class="loading-state">正在读取物种档案...</div></div>
</main>
<%-- 内联脚本：并行加载档案与样本，渲染头部、档案资料、媒体画廊、收藏 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', id = new URLSearchParams(location.search).get('speciesId');
    var isLogin = <%= session.getAttribute("LOGIN_USER") != null ? "true" : "false" %>;
    var species = null, favorited = false;
    var back = new URLSearchParams(location.search).get('back');
    if (back && back.charAt(0) === '?') document.getElementById('backLink').href = ctx + '/page/species/list' + back;
    if (!id || !/^\d+$/.test(id)) { showError('缺少有效的物种编号'); return; }
    Promise.all([
        Senzhi.api('/api/species/' + id),
        Senzhi.api('/api/sample/by-species/' + id).catch(function () { return []; })
    ]).then(function (values) {
        species = values[0].species; favorited = !!values[0].favorited;
        render(values[0], values[1] || []);
    }).catch(function (e) { showError(e.message); });

    function showError(message) {
        var box = document.getElementById('detailContent'); box.innerHTML = '<div class="empty-state"><i data-lucide="circle-alert"></i><h3>无法打开物种档案</h3><p></p></div>';
        box.querySelector('p').textContent = message; if (window.lucide) window.lucide.createIcons();
    }
    function mediaUrl(url) { return /^https?:\/\//.test(url) ? url : ctx + (url.charAt(0) === '/' ? '' : '/') + url; }
    function render(data, samples) {
        document.title = species.cnName + ' - 森知物种档案';
        var box = document.getElementById('detailContent'); box.innerHTML = '';
        var path = document.createElement('div'); path.className = 'taxonomy-path'; path.textContent = data.taxonPath || '分类路径待补充'; box.appendChild(path);
        var hero = document.createElement('section'); hero.className = 'detail-hero';
        var media = document.createElement('div'); media.className = 'detail-media';
        var imageSample = samples.find(function (s) { return s.mediaType === 'IMAGE' && s.fileUrl; });
        if (species.coverUrl || imageSample) {
            var img = document.createElement('img'); img.src = mediaUrl(species.coverUrl || imageSample.fileUrl); img.alt = species.cnName + '样本图像';
            img.addEventListener('error', function () { media.innerHTML = '<div class="species-fallback"><i data-lucide="image-off"></i><span>媒体需要相应访问权限</span></div>'; if(window.lucide)window.lucide.createIcons(); }); media.appendChild(img);
        } else {
            media.innerHTML = '<div class="species-fallback"><i data-lucide="' + (species.category === 'PLANT' ? 'leaf' : 'paw-print') + '"></i><span>暂无图像样本</span></div>';
        }
        var summary = document.createElement('div'); summary.className = 'detail-summary';
        var h1 = document.createElement('h1'); h1.textContent = species.cnName;
        var latin = document.createElement('div'); latin.className = 'latin'; latin.textContent = species.latinName || '学名待补充';
        var tags = document.createElement('div'); tags.className = 'detail-tags';
        tags.appendChild(pill(species.category === 'PLANT' ? '植物' : '动物', ''));
        if (species.protection) tags.appendChild(pill('保护等级：' + species.protection, 'pending'));
        var desc = document.createElement('p'); desc.className = 'detail-description'; desc.textContent = species.description || '该物种的简介尚未录入。';
        var actions = document.createElement('div'); actions.className = 'detail-actions';
        if (isLogin) {
            var fav = document.createElement('button'); fav.id = 'favoriteButton'; fav.type = 'button'; fav.className = 'btn-app ' + (favorited ? 'warn' : ''); updateFavButton(fav); fav.addEventListener('click', toggleFavorite); actions.appendChild(fav);
        } else {
            var login = document.createElement('a'); login.className = 'btn-app'; login.href = ctx + '/page/login?returnUrl=' + encodeURIComponent(location.pathname + location.search); login.textContent = '登录后收藏'; actions.appendChild(login);
        }
        var identify = document.createElement('a'); identify.className = 'btn-app secondary'; identify.href = ctx + '/page/identify/upload?type=' + (species.category === 'PLANT' ? 'PLANT' : 'ANIMAL'); identify.innerHTML = '<i data-lucide="scan-search"></i>发起识别'; actions.appendChild(identify);
        var expert = document.createElement('a'); expert.className = 'btn-app secondary'; expert.href = ctx + '/page/expert/question?speciesId=' + species.speciesId; expert.textContent = '专家求证'; actions.appendChild(expert);
        var graph = document.createElement('a'); graph.className = 'btn-app secondary'; graph.href = ctx + '/page/knowledge/graph?speciesId=' + species.speciesId; graph.textContent = '知识关系'; actions.appendChild(graph);
        summary.appendChild(h1); summary.appendChild(latin); summary.appendChild(tags); summary.appendChild(desc); summary.appendChild(actions);
        hero.appendChild(media); hero.appendChild(summary); box.appendChild(hero);

        var sections = document.createElement('div'); sections.className = 'detail-sections';
        var facts = document.createElement('section'); facts.className = 'detail-section';
        var factsTitle = document.createElement('h2'); factsTitle.textContent = '档案资料'; facts.appendChild(factsTitle);
        var factGrid = document.createElement('div'); factGrid.className = 'detail-facts';
        addFact(factGrid, '形态特征', species.morphology); addFact(factGrid, '生境', species.habitat); addFact(factGrid, '资料来源', species.source); addFact(factGrid, '完整分类路径', data.taxonPath);
        facts.appendChild(factGrid); sections.appendChild(facts);

        var sampleSection = document.createElement('section'); sampleSection.className = 'detail-section';
        var sampleTitle = document.createElement('h2'); sampleTitle.textContent = '图像与音频样本（' + samples.length + '）'; sampleSection.appendChild(sampleTitle);
        if (!samples.length) {
            var empty = document.createElement('div'); empty.className = 'empty-state'; empty.textContent = '暂无已关联的媒体样本'; sampleSection.appendChild(empty);
        } else {
            var gallery = document.createElement('div'); gallery.className = 'sample-gallery';
            samples.forEach(function (sample) {
                var item = document.createElement('div'); item.className = 'sample-item';
                if (sample.mediaType === 'IMAGE') {
                    var sampleImg = document.createElement('img'); sampleImg.src = mediaUrl(sample.fileUrl); sampleImg.alt = species.cnName + '图像样本'; sampleImg.loading = 'lazy'; item.appendChild(sampleImg);
                } else if (sample.mediaType === 'AUDIO') {
                    var audio = document.createElement('audio'); audio.controls = true; audio.preload = 'metadata'; audio.src = mediaUrl(sample.fileUrl); item.appendChild(audio);
                }
                var caption = document.createElement('small'); caption.textContent = (sample.originalName || '样本 #' + sample.sampleId) + ' · ' + Senzhi.dateText(sample.collectedAt); item.appendChild(caption); gallery.appendChild(item);
            });
            sampleSection.appendChild(gallery);
        }
        sections.appendChild(sampleSection); box.appendChild(sections);
        if (window.lucide) window.lucide.createIcons();
    }
    function pill(text, cls) { var span = document.createElement('span'); span.className = 'status-pill ' + cls; span.textContent = text; return span; }
    function addFact(grid, label, value) {
        var fact = document.createElement('div'); fact.className = 'fact';
        var l = document.createElement('label'); l.textContent = label;
        var v = document.createElement('div'); v.textContent = value || '暂未录入';
        fact.appendChild(l); fact.appendChild(v); grid.appendChild(fact);
    }
    function updateFavButton(button) { button.innerHTML = '<i data-lucide="' + (favorited ? 'bookmark-check' : 'bookmark') + '"></i>' + (favorited ? '已收藏' : '收藏物种'); if(window.lucide)window.lucide.createIcons(); }
    function toggleFavorite() {
        var button = document.getElementById('favoriteButton'); button.disabled = true;
        Senzhi.api(favorited ? '/api/favorite/' + id : '/api/favorite', { method:favorited ? 'DELETE' : 'POST', data:favorited ? null : { speciesId:id } })
            .then(function () { favorited = !favorited; button.classList.toggle('warn', favorited); updateFavButton(button); Senzhi.toast(favorited ? '已加入收藏' : '已取消收藏'); })
            .catch(function (e) { Senzhi.toast(e.message, 'error'); }).finally(function () { button.disabled = false; });
    }
});
</script>
</body>
</html>
