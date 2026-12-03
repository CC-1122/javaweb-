<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>发布帖子</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:760px; margin:30px auto; padding:0 20px; }

        .back-btn {
            display:inline-block; padding:7px 16px; background:#fff; border:1px solid #ddd;
            border-radius:5px; cursor:pointer; font-size:13px; color:#333; text-decoration:none;
            margin-bottom:16px;
        }
        .back-btn:hover { background:#f0f0f0; }

        .panel { background:#fff; border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.06); padding:28px; }
        .panel h2 { font-size:18px; color:#1e3a5f; margin-bottom:22px; padding-bottom:12px; border-bottom:1px solid #eee; }

        .form-row { margin-bottom:18px; }
        .form-row label { display:block; font-size:14px; color:#444; margin-bottom:7px; font-weight:600; }
        .form-row select, .form-row input, .form-row textarea {
            width:100%; padding:10px 12px; border:1px solid #ddd; border-radius:5px; font-size:14px;
            font-family:inherit; background:#fff;
        }
        .form-row textarea { min-height:260px; resize:vertical; line-height:1.6; }
        .form-row select:focus, .form-row input:focus, .form-row textarea:focus {
            border-color:#2e7d32; outline:none; box-shadow:0 0 0 2px rgba(46,125,50,.1);
        }

        .actions { display:flex; gap:12px; margin-top:10px; }
        .btn {
            padding:10px 26px; border:none; border-radius:5px; cursor:pointer; font-size:14px;
            text-decoration:none; display:inline-block; text-align:center; font-family:inherit;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#256228; }
        .btn-primary:disabled { background:#bbb; cursor:not-allowed; }
        .btn-outline { background:#fff; color:#666; border:1px solid #ddd; }
        .btn-outline:hover { background:#f5f5f5; }

        .tip { font-size:12px; color:#888; margin-top:5px; }
        .err { color:#d32f2f; font-size:12px; margin-top:5px; display:none; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a href="${pageContext.request.contextPath}/page/community/list">💬 社区</a>
            <a style="font-weight:700;color:#a5d6a7">✍️ 发帖</a>
        </div>
        <div>
            <% Object u = session.getAttribute("LOGIN_USER"); %>
            <% if (u != null) { %>
                👤 ${sessionScope.LOGIN_USER.realName}
                <a href="${pageContext.request.contextPath}/api/auth/logout" style="margin-left:12px">退出</a>
            <% } else { %>
                <a href="${pageContext.request.contextPath}/page/login">登录</a>
            <% } %>
        </div>
    </header>

    <div class="wrap">
        <% if (u == null) { %>
            <div class="panel" style="text-align:center;color:#d32f2f;padding:40px">请先 <a href="${pageContext.request.contextPath}/page/login">登录</a> 后发帖</div>
        <% } else { %>

        <a class="back-btn" href="${pageContext.request.contextPath}/page/community/list">← 返回列表</a>
        <div class="panel">
            <h2>✍️ 发布新帖</h2>
            <div class="form-row">
                <label>选择分类</label>
                <select id="category">
                    <option value="">-- 请选择 --</option>
                    <option value="NOTE">社区动态</option>
                    <option value="SCIENCE">科普</option>
                    <option value="IDENTIFY_REQUEST">识别求证</option>
                </select>
            </div>
            <div class="form-row">
                <label>标题</label>
                <input type="text" id="title" maxlength="100" placeholder="请输入帖子标题（1-100字）"/>
                <div class="tip"><span id="titleCount">0</span>/100</div>
                <div class="err" id="titleErr">标题不能为空</div>
            </div>
            <div class="form-row">
                <label>正文内容</label>
                <textarea id="content" placeholder="请输入详细内容，支持纯文本..."></textarea>
                <div class="tip">请文明发言，尊重他人</div>
                <div class="err" id="contentErr">正文不能为空</div>
            </div>
            <div class="actions">
                <button class="btn btn-outline" id="draftBtn" onclick="doPost(false)">保存草稿</button>
                <button class="btn btn-primary" id="submitBtn" onclick="doPost(true)">提交审核</button>
                <a class="btn btn-outline" href="${pageContext.request.contextPath}/page/community/list">取消</a>
            </div>
        </div>

        <% } %>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';

var titleInput = document.getElementById('title');
if (titleInput) {
    titleInput.oninput = function(){
        document.getElementById('titleCount').textContent = titleInput.value.length;
        document.getElementById('titleErr').style.display = titleInput.value.trim() ? 'none' : 'block';
    };
}

function doPost(submit) {
    var cat = document.getElementById('category').value || 'NOTE';
    var title = document.getElementById('title').value.trim();
    var content = document.getElementById('content').value.trim();

    var ok = true;
    if (!title) { document.getElementById('titleErr').style.display='block'; ok=false; }
    if (!content) { document.getElementById('contentErr').style.display='block'; ok=false; }
    if (!ok) return;

    var btn = submit ? document.getElementById('submitBtn') : document.getElementById('draftBtn');
    btn.disabled = true;
    fetch(ctx + '/api/community/post', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: 'category=' + encodeURIComponent(cat)
            + '&title=' + encodeURIComponent(title)
            + '&content=' + encodeURIComponent(content)
    })
    .then(function(r){ return r.json(); })
    .then(function(d) {
        if (d.code !== 0) { btn.disabled = false; alert(d.msg || '保存失败'); return; }
        var postId = d.data && d.data.postId;
        if (!submit) {
            alert('草稿已保存');
            location.href = ctx + '/page/community/mine?status=DRAFT';
            return;
        }
        fetch(ctx + '/api/community/post/' + postId + '/submit', { method: 'POST' })
            .then(function(res){ return res.json(); })
            .then(function(s){
                btn.disabled = false;
                if (s.code !== 0) { alert(s.msg || '提交审核失败'); return; }
                alert('已提交审核，通过后才会出现在公开列表');
                location.href = ctx + '/page/community/mine?status=PENDING';
            });
    })
    .catch(function() {
        btn.disabled = false;
        alert('操作失败');
    });
}
</script>
</body>
</html>
