<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>识图 - 上传识别</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header { background:#1e3a5f; color:#fff; padding:14px 28px; display:flex; justify-content:space-between; align-items:center; }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:900px; margin:30px auto; padding:0 20px; }

        .panel { background:#fff; border-radius:10px; padding:26px; box-shadow:0 2px 12px rgba(0,0,0,.06); margin-bottom:20px; }
        .panel h2 { font-size:17px; color:#1e3a5f; margin-bottom:18px; padding-bottom:10px; border-bottom:1px solid #eee; }

        .tabs { display:flex; gap:6px; margin-bottom:18px; }
        .tabs button { padding:8px 16px; border:1px solid #ddd; background:#fff; border-radius:5px; cursor:pointer; font-size:13px; }
        .tabs button.active { background:#2e7d32; color:#fff; border-color:#2e7d32; }

        .upload-area {
            border:2px dashed #bbb; border-radius:8px; padding:50px; text-align:center;
            cursor:pointer; transition:border .2s, background .2s;
        }
        .upload-area:hover { border-color:#2e7d32; background:#f1f8e9; }
        .upload-area.has-file { border-style:solid; border-color:#2e7d32; background:#f1f8e9; }
        .upload-area input { display:none; }
        .upload-area .icon { font-size:42px; margin-bottom:10px; }
        .upload-area p { color:#666; font-size:14px; }

        .btn-submit { width:100%; padding:12px; background:#2e7d32; color:#fff; border:none; border-radius:5px; font-size:15px; cursor:pointer; margin-top:16px; }
        .btn-submit:disabled { background:#bbb; cursor:not-allowed; }

        .result-list { margin-top:20px; }
        .result-item { display:flex; align-items:center; padding:12px; border:1px solid #eee; border-radius:6px; margin-bottom:8px; }
        .result-item .rank { width:40px; font-weight:700; color:#2e7d32; }
        .result-item .info { flex:1; }
        .result-item .sp-name { font-weight:600; }
        .result-item .score { color:#666; font-size:12px; }
        .result-item .actions button { margin-left:6px; padding:5px 10px; font-size:12px; border:1px solid #ddd; border-radius:4px; cursor:pointer; background:#fff; }
        .result-item .actions button.primary { background:#2e7d32; color:#fff; border-color:#2e7d32; }

        .note { color:#888; font-size:12px; margin-top:10px; }
        .loading { text-align:center; color:#2e7d32; padding:20px; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a style="font-weight:700;color:#a5d6a7">📷 识图</a>
            <a href="#">🎵 知音</a>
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
            <div class="panel"><div style="text-align:center;color:#d32f2f;padding:20px">请先 <a href="${pageContext.request.contextPath}/page/login">登录</a></div></div>
        <% } else { %>

        <div class="panel">
            <h2>选择识别任务类型</h2>
            <div class="tabs">
                <button data-type="PLANT" class="active">🌿 植物识别</button>
                <button data-type="ANIMAL">🐾 动物识别</button>
                <button data-type="INDIVIDUAL">👤 个体比对</button>
                <button data-type="DRONE_COUNT">🛩️ 无人机计数</button>
                <button data-type="BIRD_VOICE" style="display:none">🎵 鸟类知音</button>
            </div>

            <div class="upload-area" id="drop">
                <input type="file" id="fileInput" accept="image/*,audio/*"/>
                <div class="icon">📷</div>
                <p>点击或拖拽文件到此处上传</p>
                <p style="font-size:12px;color:#aaa">支持 JPG/PNG/WAV/MP3，最大 50MB</p>
            </div>

            <button class="btn-submit" id="submitBtn" disabled>开始识别</button>
            <p class="note">📌 本平台识别结果为<b>模拟结果（MOCK）</b>，用于演示完整流程。</p>
        </div>

        <div class="panel" id="resultPanel" style="display:none">
            <h2>识别结果</h2>
            <div id="loadingArea" class="loading" style="display:none">🔄 识别中...</div>
            <div id="resultList" class="result-list"></div>
        </div>

        <% } %>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var subType = 'PLANT';
var fileId = null;

document.querySelectorAll('.tabs button').forEach(function(b){
    b.onclick = function(){
        document.querySelectorAll('.tabs button').forEach(x=>x.classList.remove('active'));
        b.classList.add('active');
        subType = b.dataset.type;
    };
});

// 拖放 + 点击
var drop = document.getElementById('drop');
drop.onclick = function(){ document.getElementById('fileInput').click(); };
document.getElementById('fileInput').onchange = function(e){
    if (e.target.files.length) handleFile(e.target.files[0]);
};
drop.ondragover = function(e){ e.preventDefault(); drop.classList.add('has-file'); };
drop.ondragleave = function(){ drop.classList.remove('has-file'); };
drop.ondrop = function(e){ e.preventDefault(); drop.classList.remove('has-file'); if (e.dataTransfer.files.length) handleFile(e.dataTransfer.files[0]); };

function handleFile(file) {
    var isAudio = subType === 'BIRD_VOICE' || file.type.startsWith('audio/');
    var mediaType = isAudio ? 'AUDIO' : 'IMAGE';
    // 1) 先上传文件
    var fd = new FormData();
    fd.append('file', file);
    drop.innerHTML = '<div class="loading">上传中...</div>';
    fetch(ctx + '/api/file/upload', { method:'POST', body:fd })
        .then(r => r.json())
        .then(d => {
            if (d.code === 0) {
                fileId = d.data;
                drop.innerHTML = '<div class="icon">✅</div><p>已选择: ' + file.name + '</p>';
                drop.classList.add('has-file');
                document.getElementById('submitBtn').disabled = false;
            } else {
                drop.innerHTML = '<div class="icon">❌</div><p>上传失败: ' + d.msg + '</p>';
            }
        })
        .catch(e => {
            // file/upload 接口可能未实现，使用 mock：直接用 1 作为 fileId
            fileId = 1;
            drop.innerHTML = '<div class="icon">✅</div><p>已选择(Mock): ' + file.name + '</p>';
            drop.classList.add('has-file');
            document.getElementById('submitBtn').disabled = false;
        });
}

document.getElementById('submitBtn').onclick = function(){
    if (!fileId) return;
    document.getElementById('resultPanel').style.display = 'block';
    document.getElementById('loadingArea').style.display = 'block';
    document.getElementById('resultList').innerHTML = '';
    fetch(ctx + '/api/identify/submit', {
        method: 'POST',
        headers: { 'Content-Type':'application/x-www-form-urlencoded' },
        body: 'mediaType=' + (subType==='BIRD_VOICE'?'AUDIO':'IMAGE')
            + '&subType=' + subType
            + '&fileId=' + fileId
    })
    .then(r => r.json())
    .then(d => {
        document.getElementById('loadingArea').style.display = 'none';
        if (d.code !== 0) { document.getElementById('resultList').innerHTML = '<div class="loading" style="color:#d32f2f">❌ ' + d.msg + '</div>'; return; }
        renderResults(d.data.results);
    })
    .catch(e => {
        document.getElementById('loadingArea').style.display = 'none';
        document.getElementById('resultList').innerHTML = '<div class="loading" style="color:#d32f2f">❌ 请求失败: ' + e.message + '</div>';
    });
};

function renderResults(results) {
    var box = document.getElementById('resultList');
    box.innerHTML = (results||[]).map(function(r){
        return '<div class="result-item">' +
            '<div class="rank">#' + r.rankNum + '</div>' +
            '<div class="info">' +
                '<div class="sp-name">物种ID: ' + (r.speciesId||'-') + '</div>' +
                '<div class="score">置信度: ' + (r.score*100).toFixed(1) + '% | ' + (r.source||'') + '</div>' +
            '</div>' +
            '<div class="actions">' +
                '<button class="primary" onclick="convertToObs(' + r.resultId + ')">转为观察记录</button>' +
                '<button onclick="alert(\'申请专家复核\')">请专家复核</button>' +
            '</div>' +
        '</div>';
    }).join('');
}

function convertToObs(resultId) {
    var lng = prompt('经度 (如 116.3456)', '116.3456');
    if (!lng) return;
    var lat = prompt('纬度 (如 40.0123)', '40.0123');
    if (!lat) return;
    fetch(ctx + '/api/identify/convert-observation', {
        method:'POST',
        headers:{'Content-Type':'application/x-www-form-urlencoded'},
        body:'resultId='+resultId+'&obsDate='+new Date().toISOString().slice(0,10)+'&lng='+lng+'&lat='+lat
    }).then(r=>r.json()).then(d=>{
        if (d.code===0) alert('✅ 观察记录已创建 (ID='+d.data+')');
        else alert('❌ ' + d.msg);
    });
}
</script>
</body>
</html>
