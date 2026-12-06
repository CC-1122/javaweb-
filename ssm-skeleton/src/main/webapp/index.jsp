<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>森知平台 - 野生动植物识别与知识服务</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main">
    <section class="home-hero">
        <div class="hero-media" aria-hidden="true"></div>
        <div class="hero-content">
            <div class="hero-kicker"><i data-lucide="leaf"></i> 识别、记录、复核、共建</div>
            <h1>森知野生动植物<br/>识别与知识服务平台</h1>
            <p class="hero-subtitle">让每一次自然观察都有迹可循。连接公众图鉴、可溯源知识与规范野外调查，支持个人探索和团队协作。</p>
            <div class="hero-actions">
                <a class="btn-app" href="${pageContext.request.contextPath}/page/identify/upload"><i data-lucide="scan-search"></i>开始识别</a>
                <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/species/list"><i data-lucide="book-open"></i>浏览物种图鉴</a>
            </div>
        </div>
    </section>

    <section class="section-band">
        <div class="home-wrap">
            <div class="section-heading">
                <div><span class="eyebrow">CORE SERVICES</span><h2>从一次观察开始</h2></div>
            </div>
            <div class="core-entries">
                <a class="core-entry" href="${pageContext.request.contextPath}/page/identify/upload?type=ANIMAL">
                    <span class="entry-icon"><i data-lucide="image"></i></span><i class="entry-arrow" data-lucide="arrow-up-right"></i>
                    <h3>识图</h3><p>动植物识别、个体比对与无人机目标计数</p>
                </a>
                <a class="core-entry" href="${pageContext.request.contextPath}/page/identify/upload?type=BIRD_VOICE">
                    <span class="entry-icon"><i data-lucide="audio-lines"></i></span><i class="entry-arrow" data-lucide="arrow-up-right"></i>
                    <h3>知音</h3><p>上传并试听声音，保存候选动物与辨识记录</p>
                </a>
                <a class="core-entry" href="${pageContext.request.contextPath}/page/species/list">
                    <span class="entry-icon"><i data-lucide="library-big"></i></span><i class="entry-arrow" data-lucide="arrow-up-right"></i>
                    <h3>知识</h3><p>分类目录、物种档案、媒体样本与知识关系</p>
                </a>
                <a class="core-entry" href="${pageContext.request.contextPath}/page/chat">
                    <span class="entry-icon"><i data-lucide="messages-square"></i></span><i class="entry-arrow" data-lucide="arrow-up-right"></i>
                    <h3>知道</h3><p>基于真实档案的可溯源问答，并可转交专家</p>
                </a>
            </div>
        </div>
    </section>

    <c:if test="${not empty sessionScope.LOGIN_USER}">
        <section class="section-band" style="padding-top:0">
            <div class="home-wrap">
                <div class="notice-box info">
                    <i data-lucide="layout-dashboard"></i>
                    <div><strong><c:out value="${sessionScope.LOGIN_USER.realName}"/>，欢迎回来。</strong>
                        你可以继续查看<a href="${pageContext.request.contextPath}/page/observation/list">我的观察</a>、
                        <a href="${pageContext.request.contextPath}/page/favorite/list">我的收藏</a>或进入
                        <a href="${pageContext.request.contextPath}/page/task/list">野外任务工作区</a>。
                    </div>
                </div>
            </div>
        </section>
    </c:if>

    <section class="section-band">
        <div class="home-wrap">
            <div class="section-heading">
                <div><span class="eyebrow">FIELD GUIDE</span><h2>推荐物种</h2><p>资料与样本均来自平台数据库</p></div>
                <a href="${pageContext.request.contextPath}/page/species/list">查看完整图鉴 <i data-lucide="arrow-right"></i></a>
            </div>
            <div class="species-strip" id="homeSpecies" aria-busy="true">
                <div class="species-skeleton" aria-hidden="true"><span class="sk-media"></span><span class="sk-body"><span class="sk-line"></span><span class="sk-line short"></span></span></div>
                <div class="species-skeleton" aria-hidden="true"><span class="sk-media"></span><span class="sk-body"><span class="sk-line"></span><span class="sk-line short"></span></span></div>
                <div class="species-skeleton" aria-hidden="true"><span class="sk-media"></span><span class="sk-body"><span class="sk-line"></span><span class="sk-line short"></span></span></div>
            </div>
        </div>
    </section>

    <section class="section-band">
        <div class="home-wrap home-grid">
            <section>
                <div class="section-heading"><div><span class="eyebrow">COMMUNITY</span><h2>社区新观察</h2></div><a href="${pageContext.request.contextPath}/page/community/list">进入社区</a></div>
                <ul class="activity-list" id="homePosts"><li class="loading-state">正在读取公开分享...</li></ul>
            </section>
            <section>
                <div class="section-heading"><div><span class="eyebrow">EXPERT ANSWERS</span><h2>公开专家问答</h2></div><a href="${pageContext.request.contextPath}/page/expert/question">更多问答</a></div>
                <ul class="activity-list" id="homeQuestions"><li class="loading-state">正在读取公开问答...</li></ul>
            </section>
        </div>
    </section>
</main>
<footer class="home-footer">
    <div class="footer-inner">
        <span>© 2026 森知平台 · Java Web 课程设计 · 数据服务于生态观察与知识共建</span>
        <span><a href="${pageContext.request.contextPath}/page/knowledge/graph">知识图谱</a> · <a href="${pageContext.request.contextPath}/page/expert/question">专家求证</a></span>
    </div>
</footer>
<script>
(function () {
    var ctx = window.APP_CONTEXT || '';
    function imageForSpecies(species) {
        if (species.coverUrl) {
            if (/^https?:\/\//.test(species.coverUrl)) return species.coverUrl;
            return ctx + (species.coverUrl.charAt(0) === '/' ? '' : '/') + species.coverUrl;
        }
        return null;
    }
    function empty(container, text) {
        container.innerHTML = '';
        var div = document.createElement('div');
        div.className = 'empty-state';
        div.textContent = text;
        container.appendChild(div);
    }
    function loadSpecies() {
        Senzhi.api('/api/species/list?pageNum=1&pageSize=3').then(function (data) {
            var box = document.getElementById('homeSpecies');
            box.setAttribute('aria-busy', 'false');
            box.innerHTML = '';
            if (!data.list || !data.list.length) { empty(box, '物种档案正在整理中'); return; }
            data.list.forEach(function (species) {
                var link = document.createElement('a');
                link.className = 'home-species';
                link.href = ctx + '/page/species/detail?speciesId=' + encodeURIComponent(species.speciesId);
                var visual = document.createElement('div'); visual.className = 'species-visual';
                var imageUrl = imageForSpecies(species);
                if (imageUrl) {
                    var img = document.createElement('img'); img.src = imageUrl; img.alt = species.cnName + '样本图像'; img.loading = 'lazy'; visual.appendChild(img);
                } else {
                    visual.innerHTML = '<div class="species-fallback"><i data-lucide="' + (species.category === 'PLANT' ? 'leaf' : 'paw-print') + '"></i><span>样本加载中</span></div>';
                    Senzhi.api('/api/sample/by-species/' + species.speciesId).then(function (samples) {
                        var sample = (samples || []).find(function (s) { return s.mediaType === 'IMAGE' && s.fileUrl; });
                        if (sample) {
                            visual.innerHTML = '';
                            var sampleImage = document.createElement('img'); sampleImage.src = ctx + sample.fileUrl; sampleImage.alt = species.cnName + '数据库样本图像'; visual.appendChild(sampleImage);
                        } else visual.querySelector('span').textContent = '暂无图像样本';
                        if (window.lucide) window.lucide.createIcons();
                    }).catch(function () { var label = visual.querySelector('span'); if(label)label.textContent = '暂无可用图像'; });
                }
                var copy = document.createElement('div'); copy.className = 'species-copy';
                var title = document.createElement('h3'); title.textContent = species.cnName;
                var latin = document.createElement('span'); latin.className = 'latin'; latin.textContent = species.latinName || '学名待补充';
                var habitat = document.createElement('small'); habitat.className = 'text-muted'; habitat.textContent = species.habitat || '生境资料待补充';
                copy.appendChild(title); copy.appendChild(latin); copy.appendChild(habitat);
                link.appendChild(visual); link.appendChild(copy); box.appendChild(link);
            });
        }).catch(function (error) {
            var box = document.getElementById('homeSpecies');
            if (box) box.setAttribute('aria-busy', 'false');
            empty(box, error.message);
        });
    }
    function activity(url, containerId, detailPrefix, dateField) {
        Senzhi.api(url).then(function (data) {
            var box = document.getElementById(containerId); box.innerHTML = '';
            var list = data.list || [];
            if (!list.length) { empty(box, '暂无公开内容'); return; }
            list.slice(0, 4).forEach(function (item) {
                var li = document.createElement('li');
                var a = document.createElement('a');
                a.href = ctx + detailPrefix + encodeURIComponent(item.postId || item.qId);
                a.textContent = item.title;
                var small = document.createElement('small');
                small.textContent = Senzhi.dateText(item[dateField] || item.createdAt) + (item.status === 'ANSWERED' ? ' · 已答复' : '');
                li.appendChild(a); li.appendChild(small); box.appendChild(li);
            });
        }).catch(function (error) { empty(document.getElementById(containerId), error.message); });
    }
    function init() {
        loadSpecies();
        activity('/api/community/post/list?pageNum=1&pageSize=4', 'homePosts', '/page/community/detail?postId=', 'publishedAt');
        activity('/api/expert/question/list?pageNum=1&pageSize=4', 'homeQuestions', '/page/expert/question/detail?questionId=', 'createdAt');
    }
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
</script>
</body>
</html>
