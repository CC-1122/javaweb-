<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>图鉴维护与修订 - 森知平台</title>
    <style>
        .catalog-tools { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(350px, 100%), 1fr)); gap: 16px; align-items: start; }
        .catalog-tools form, .catalog-tools label { display: grid; gap: 6px; }
        .catalog-tools form { gap: 12px; }
        .catalog-tools label > span { font-weight: 600; }
        .catalog-tools details { margin-top: 10px; }
        .catalog-tools .form-control { min-width: 0; }
        .catalog-tools .actions { display: flex; flex-wrap: wrap; gap: 8px; }
        .catalog-tools .revision-entry { margin-top: 8px; border-top: 1px solid var(--line); padding-top: 10px; }
        .catalog-tools .revision-entry p { margin: 6px 0; overflow-wrap: anywhere; white-space: pre-wrap; }
        .catalog-tools .revision-entry textarea { margin: 6px 0; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main class="app-main page-shell" id="mainContent">
    <div class="page-heading">
        <div><h1>图鉴维护与修订</h1><p>维护分类与物种档案，审查专家提交的资料修订。</p></div>
        <div class="heading-actions"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/species/list">查看公开图鉴</a></div>
    </div>
    <div class="catalog-tools">
        <c:if test="${_szAdmin}">
            <section class="panel" aria-labelledby="taxonomyHeading">
                <h2 id="taxonomyHeading">分类维护</h2>
                <form id="taxonForm">
                    <label><span>分类节点</span><select class="form-control" name="entry"><option value="">新增节点</option></select></label>
                    <label><span>中文名</span><input class="form-control" name="cnName" maxlength="128" required></label>
                    <label><span>学名</span><input class="form-control" name="latinName" maxlength="128"></label>
                    <label><span>分类等级</span><select class="form-control" name="rank">
                        <option value="KINGDOM">界</option><option value="PHYLUM">门</option><option value="CLASS">纲</option>
                        <option value="ORDER">目</option><option value="FAMILY">科</option><option value="GENUS">属</option><option value="SPECIES">种</option>
                    </select></label>
                    <label><span>类别</span><select class="form-control" name="category"><option value="PLANT">植物</option><option value="ANIMAL">动物</option></select></label>
                    <label><span>父分类</span><select class="form-control" name="parentId"><option value="">无父分类（界）</option></select></label>
                    <label><span>分类来源</span><input class="form-control" name="source" maxlength="255" required></label>
                    <label><span>排序</span><input class="form-control" name="sortOrder" type="number" min="0" max="2147483647" value="0"></label>
                    <div class="actions"><button class="btn-app" type="submit" disabled>保存分类</button><button class="btn-app danger" type="button" name="remove" disabled>删除节点</button></div>
                </form>
            </section>
            <section class="panel" aria-labelledby="speciesHeading">
                <h2 id="speciesHeading">物种档案维护</h2>
                <p>中文名和学名从所选种级节点取得。调整归属会保留物种编号。</p>
                <form id="speciesForm">
                    <label><span>物种档案</span><select class="form-control" name="entry"><option value="">新增档案</option></select></label>
                    <label><span>种级节点</span><select class="form-control" name="taxonId" required><option value="">请选择</option></select></label>
                    <label><span>生境</span><input class="form-control" name="habitat" maxlength="500"></label>
                    <label><span>形态特征</span><textarea class="form-control" name="morphology" maxlength="5000" rows="2"></textarea></label>
                    <label><span>简介</span><textarea class="form-control" name="description" maxlength="5000" rows="2"></textarea></label>
                    <label><span>保护等级</span><input class="form-control" name="protection" maxlength="64"></label>
                    <label><span>档案来源</span><input class="form-control" name="source" maxlength="255" required></label>
                    <div class="actions"><button class="btn-app" type="submit" disabled>保存档案</button><button class="btn-app danger" type="button" name="remove" disabled>停用档案</button></div>
                </form>
            </section>
            <section class="panel" aria-labelledby="reviewHeading">
                <h2 id="reviewHeading">专家修订审核</h2>
                <label><span>状态</span><select class="form-control" id="reviewStatus"><option value="PENDING">待审</option><option value="APPROVED">已通过</option><option value="REJECTED">已驳回</option><option value="">全部</option></select></label>
                <div id="reviewList">正在读取修订建议…</div>
            </section>
        </c:if>
        <c:if test="${_szExpert}">
            <section class="panel" aria-labelledby="revisionHeading">
                <h2 id="revisionHeading">提交物种修订</h2>
                <p>填写要修改的项目及依据，留空的项目保持原样。建议审核后才会更新公开档案。</p>
                <form id="revisionForm">
                    <label><span>物种档案</span><select class="form-control" name="entry" required><option value="">请选择</option></select></label>
                    <div id="revisionCurrent" class="text-muted"></div>
                    <label><span>建议生境</span><input class="form-control" name="habitat" maxlength="500"></label>
                    <label><span>建议形态特征</span><textarea class="form-control" name="morphology" maxlength="5000" rows="2"></textarea></label>
                    <label><span>建议简介</span><textarea class="form-control" name="description" maxlength="5000" rows="2"></textarea></label>
                    <label><span>建议保护等级</span><input class="form-control" name="protection" maxlength="64"></label>
                    <label><span>资料来源</span><input class="form-control" name="source" maxlength="255" required></label>
                    <div class="actions"><button class="btn-app" type="submit" disabled>提交审核</button></div>
                </form>
            </section>
            <section class="panel" aria-labelledby="myRevisionHeading">
                <h2 id="myRevisionHeading">我的修订</h2>
                <div id="myRevisionList">正在读取修订建议…</div>
            </section>
        </c:if>
    </div>
</main>
<script defer src="${pageContext.request.contextPath}/static/js/catalog-management.js"></script>
</body>
</html>
