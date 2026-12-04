<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%-- 5号交付的表单模板。业务页复制后替换字段，按钮使用 .btn / .btn-primary。 --%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <title>表单模板</title>
    <style>
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; margin:0; }
        .form-card { max-width:720px; margin:24px auto; background:#fff; border-radius:10px; padding:24px; }
        .form-row { margin-bottom:14px; }
        .form-row label { display:block; margin-bottom:6px; font-weight:600; }
        .form-row input, .form-row select, .form-row textarea { width:100%; padding:10px; border:1px solid #ddd; border-radius:5px; }
        .btn { padding:8px 16px; border:1px solid #ddd; background:#fff; border-radius:5px; cursor:pointer; }
        .btn-primary { background:#2e7d32; color:#fff; border-color:#2e7d32; }
        .status { display:inline-block; padding:2px 8px; border-radius:10px; background:#fff3cd; color:#856404; font-size:12px; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<div class="form-card">
    <h2>表单模板 <span class="status">待提交</span></h2>
    <div class="form-row"><label>标题</label><input type="text" placeholder="请输入标题"/></div>
    <div class="form-row"><label>说明</label><textarea rows="5" placeholder="请输入内容"></textarea></div>
    <button class="btn">保存草稿</button>
    <button class="btn btn-primary">提交</button>
</div>
</body>
</html>
