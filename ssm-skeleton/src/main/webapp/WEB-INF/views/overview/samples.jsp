<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：概览下钻的样本明细
    路由：GET /page/overview/samples（SamplePageController.overviewSamples，仅管理员）
    数据：request 属性 page（PageInfo<SampleView>）、speciesId、unidentified、mediaType、startDate、endDate、queryString
    交互：纯服务端渲染；上一页/下一页链接带 queryString 保留筛选；返回按钮回概览页
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>样本明细 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        .thumb { width:44px; height:44px; object-fit:cover; border-radius:4px; background:var(--line); }
        .pager { padding:14px; }
        .pager a, .pager span { margin:0 4px; padding:4px 9px; border:1px solid var(--line); border-radius:4px; font-size:13px; text-decoration:none; color:var(--ink); }
        .pager a:hover { border-color:var(--forest-600); color:var(--forest-800); }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 当前筛选提示 + 明细表格 + 分页 --%>
<main id="mainContent" role="main" class="app-main page-shell">
    <div class="page-heading">
        <div>
            <span class="eyebrow">SAMPLE DETAILS</span>
            <h1>样本明细</h1>
            <p>概览页筛选条件下钻的样本清单，可返回概览并保留筛选。</p>
        </div>
        <div class="heading-actions">
            <a class="btn-app secondary"
               href="${pageContext.request.contextPath}/page/overview/report?${queryString}">
                ← 返回概览（保留筛选）
            </a>
        </div>
    </div>

    <%-- 当前筛选条件回显 --%>
    <div class="filter-bar">
        <span class="text-muted" style="font-size:13px;">
            当前筛选：物种=${empty speciesId ? '全部' : speciesId}，
            介质=${empty mediaType ? '全部' : mediaType}，
            日期=${empty startDate ? '不限' : startDate} ~ ${empty endDate ? '不限' : endDate}
        </span>
    </div>

    <%-- 明细表格容器 --%>
    <div class="data-panel">
        <div class="table-responsive">
        <table class="table table-sm table-hover align-middle">
            <thead class="table-light">
            <tr>
                <th style="width:70px;">ID</th>
                <th style="width:70px;">预览</th>
                <th>物种</th>
                <th style="width:80px;">介质</th>
                <th style="width:170px;">采集时间</th>
                <th style="width:100px;">创建人</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${page.list}" var="s">
                <tr>
                    <td>${s.sampleId}</td>
                    <td>
                        <c:choose>
                            <c:when test="${s.mediaType eq 'IMAGE' and not empty s.fileUrl}">
                                <img class="thumb"
                                     src="${pageContext.request.contextPath}${s.fileUrl}" alt="" loading="lazy" decoding="async"/>
                            </c:when>
                            <c:when test="${s.mediaType eq 'AUDIO'}">🎵</c:when>
                            <c:otherwise>—</c:otherwise>
                        </c:choose>
                    </td>
                    <td>${empty s.speciesName ? '待鉴定' : s.speciesName}</td>
                    <td>${s.mediaType}</td>
                    <td>${s.collectedAtText}</td>
                    <td>${s.creatorName}</td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="6" class="text-center text-muted py-4">暂无数据</td></tr>
            </c:if>
            </tbody>
        </table>
        </div>

        <%-- 分页：链接携带 queryString --%>
        <div class="text-center pager" style="font-size:13px;">
            共 ${page.total} 条，第 ${page.pageNum}/${page.pages} 页
            <c:if test="${page.pageNum > 1}">
                <a href="?pageNum=${page.pageNum - 1}${queryString}">上一页</a>
            </c:if>
            <c:if test="${page.pageNum < page.pages}">
                <a href="?pageNum=${page.pageNum + 1}${queryString}">下一页</a>
            </c:if>
        </div>
    </div>
</main>
</body>
</html>
