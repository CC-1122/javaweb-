<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>500 - 服务器错误</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body {
            min-height:100vh;
            display:flex; justify-content:center; align-items:center;
            background:linear-gradient(135deg,#1e3a5f 0%,#2e7d32 100%);
            font-family:'Microsoft YaHei',sans-serif;
        }
        .err-box {
            background:#fff; padding:50px 60px; border-radius:12px;
            box-shadow:0 20px 60px rgba(0,0,0,.3); width:460px; text-align:center;
        }
        .err-icon { font-size:72px; margin-bottom:10px; }
        .err-code { font-size:56px; font-weight:700; color:#ef6c00; line-height:1; margin-bottom:6px; }
        .err-title { font-size:18px; color:#333; margin-bottom:8px; font-weight:600; }
        .err-desc { font-size:14px; color:#666; line-height:1.6; margin-bottom:28px; }
        .btn {
            display:inline-block; padding:12px 36px; border:none; border-radius:6px;
            background:#2e7d32; color:#fff; font-size:15px; font-weight:600;
            cursor:pointer; text-decoration:none; transition:background .2s;
        }
        .btn:hover { background:#1b5e20; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/site.css"/>
</head>
<body>
    <div class="err-box">
        <div class="err-icon">💥</div>
        <div class="err-code">500</div>
        <div class="err-title">服务器错误</div>
        <div class="err-desc">服务器内部发生错误，请稍后重试<br/>如持续出现此问题，请联系系统管理员</div>
        <a class="btn" href="${pageContext.request.contextPath}/index.jsp">🏠 返回首页</a>
    </div>
</body>
</html>
