<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>样本明细 - ${applicationScope.PLATFORM_NAME}</title>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <style>
        body { background:#f5f7fa; font-family:'Microsoft YaHei',sans-serif; }
        .panel { background:#fff; border-radius:10px; padding:20px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-top:16px; }
        .thumb { width:44px; height:44px; object-fit:cover; border-radius:4px; background:#eee; }
        .pager a, .pager span { margin:0 4px; padding:4px 9px; border:1px solid #ddd; border-radius:4px; font-size:13px; text-decoration:none; color:#333; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="container" style="max-width:1200px;padding:16px;">
    <div class="d-flex justify-content-between align-items-center">
        <h5 style="color:#1e3a5f;margin:0;">📋 样本明细</h5>
        <a class="btn btn-sm btn-outline-secondary"
           href="${pageContext.request.contextPath}/page/overview/report?${queryString}">
            ← 返回概览（保留筛选）
        </a>
    </div>

    <div class="panel">
        <div class="mb-2 text-muted" style="font-size:13px;">
            当前筛选：物种=${empty speciesId ? '全部' : speciesId}，
            介质=${empty mediaType ? '全部' : mediaType}，
            日期=${empty startDate ? '不限' : startDate} ~ ${empty endDate ? '不限' : endDate}
        </div>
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
                                     src="${pageContext.request.contextPath}${s.fileUrl}"/>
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
</div>
</body>
</html>
