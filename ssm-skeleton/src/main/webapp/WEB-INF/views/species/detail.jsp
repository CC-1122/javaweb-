<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <title>物种详情</title>
    <style>
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:'Microsoft YaHei',sans-serif; background:#f5f7fa; }
        header {
            background:#1e3a5f; color:#fff; padding:14px 28px;
            display:flex; justify-content:space-between; align-items:center;
        }
        header a { color:#fff; text-decoration:none; margin-right:18px; font-size:14px; }
        .wrap { max-width:1000px; margin:24px auto; padding:0 20px; }

        .breadcrumb { color:#666; font-size:13px; margin-bottom:14px; }
        .breadcrumb a { color:#1976d2; text-decoration:none; margin-right:6px; }
        .breadcrumb a:hover { text-decoration:underline; }

        .back-btn {
            display:inline-block; padding:7px 16px; background:#fff; border:1px solid #ddd;
            border-radius:5px; cursor:pointer; font-size:13px; color:#333; text-decoration:none;
            margin-bottom:16px;
        }
        .back-btn:hover { background:#f0f0f0; }

        .detail-card {
            background:#fff; border-radius:10px; box-shadow:0 2px 12px rgba(0,0,0,.06);
            display:flex; overflow:hidden;
        }
        .cover-panel {
            width:340px; background:#e8f5e9; display:flex; align-items:center; justify-content:center;
            padding:20px; min-height:340px; flex-shrink:0;
        }
        .cover-panel .cover-placeholder {
            text-align:center; color:#2e7d32;
        }
        .cover-panel .emoji { font-size:100px; line-height:1; margin-bottom:10px; }
        .cover-panel .cover-label { font-size:14px; color:#666; }

        .info-panel { flex:1; padding:28px; }
        .info-panel h1 { font-size:24px; color:#1e3a5f; margin-bottom:8px; }
        .info-panel .latin { font-size:15px; color:#888; font-style:italic; margin-bottom:18px; }
        .info-panel .badge {
            display:inline-block; padding:3px 10px; background:#e3f2fd; color:#1565c0;
            border-radius:12px; font-size:12px; margin-right:6px;
        }
        .info-panel .badge.ucn { background:#ffebee; color:#c62828; }
        .info-panel .badge.lc { background:#e8f5e9; color:#2e7d32; }
        .info-panel .badge.nt { background:#fff8e1; color:#f57f17; }

        .info-grid { margin-top:18px; }
        .info-row {
            display:flex; padding:10px 0; border-bottom:1px dashed #eee; font-size:14px;
        }
        .info-row:last-child { border-bottom:none; }
        .info-row .label { width:100px; color:#888; flex-shrink:0; }
        .info-row .value { color:#333; flex:1; line-height:1.7; }

        .actions { margin-top:22px; display:flex; gap:12px; }
        .btn {
            padding:9px 22px; border:none; border-radius:5px; cursor:pointer;
            font-size:14px; text-decoration:none; display:inline-block; text-align:center;
        }
        .btn-primary { background:#2e7d32; color:#fff; }
        .btn-primary:hover { background:#256228; }
        .btn-outline { background:#fff; color:#666; border:1px solid #ddd; }
        .btn-outline:hover { background:#f5f5f5; }
        .btn.favorited { background:#ff9800; }

        .empty-tip {
            text-align:center; padding:40px; color:#999; font-size:14px;
        }
        .empty-tip a { color:#1976d2; text-decoration:none; }

        .loading { text-align:center; padding:60px; color:#aaa; }
    </style>
</head>
<body>
    <header>
        <div>
            <a href="${pageContext.request.contextPath}/index.jsp">🏠 首页</a>
            <a href="${pageContext.request.contextPath}/page/species/list" style="font-weight:700;color:#a5d6a7">📚 物种图鉴</a>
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
        <a class="back-btn" href="${pageContext.request.contextPath}/page/species/list">← 返回列表</a>

        <div class="breadcrumb" id="breadcrumb">加载中...</div>

        <div id="detailArea"><div class="loading">🔄 加载物种信息...</div></div>
    </div>

<script>
var ctx = '${pageContext.request.contextPath}';
var SPECIES_ID = null;
var IS_LOGIN = <%= (u != null) ? "true" : "false" %>;

function getQuery(name) {
    var m = new RegExp('[?&]' + name + '=([^&]*)').exec(location.search);
    return m ? decodeURIComponent(m[1]) : null;
}

function pickEmoji(cat) {
    if (!cat) return '🌿';
    cat = cat.toUpperCase();
    if (cat.indexOf('ANIMAL') >= 0) return '🐾';
    if (cat.indexOf('PLANT') >= 0) return '🌿';
    return '🌱';
}

function renderDetail(data) {
    var area = document.getElementById('detailArea');
    if (!data || !data.species) { area.innerHTML = '<div class="empty-tip">未找到该物种 <a href="${pageContext.request.contextPath}/page/species/list">返回</a></div>'; return; }

    var sp = data.species;
    var path = data.taxonPath || '';
    var favorited = !!data.favorited;
    var emoji = pickEmoji(sp.category);

    // 面包屑
    var crumb = '<a href="${pageContext.request.contextPath}/page/species/list">全部物种</a>';
    if (path) {
        path.split('>').forEach(function(p){
            p = p.trim();
            if (p) crumb += ' › <span>' + p + '</span>';
        });
    }
    crumb += ' › <b>' + sp.cnName + '</b>';
    document.getElementById('breadcrumb').innerHTML = crumb;

    var ucns = ['LC','NT','VU','EN','CR','EW'];
    var ucnText = sp.ucn || '';
    var ucnClass = 'badge ucn';
    if (ucnText === 'LC') ucnClass = 'badge lc';
    else if (ucnText === 'NT') ucnClass = 'badge nt';
    else if (!ucnText) ucnClass = '';
    var ucnBadge = ucnText ? '<span class="'+ucnClass+'">IUCN: '+ucnText+'</span>' : '';

    area.innerHTML =
        '<div class="detail-card">' +
            '<div class="cover-panel">' +
                '<div class="cover-placeholder">' +
                    '<div class="emoji">' + emoji + '</div>' +
                    '<div class="cover-label">📷 封面图片占位</div>' +
                    '<div class="cover-label">真实项目调 /api/file 接口</div>' +
                '</div>' +
            '</div>' +
            '<div class="info-panel">' +
                '<h1>' + sp.cnName + '</h1>' +
                (sp.enName ? '<div class="latin">' + sp.enName + '</div>' : '') +
                (sp.latinName ? '<div class="latin" style="color:#444">' + sp.latinName + '</div>' : '') +
                '<div>' +
                    (sp.category ? '<span class="badge">' + sp.category + '</span>' : '') +
                    ucnBadge +
                '</div>' +
                '<div class="info-grid">' +
                    infoRow('中文名', sp.cnName) +
                    (sp.latinName ? infoRow('学名', sp.latinName) : '') +
                    (sp.enName ? infoRow('英文名', sp.enName) : '') +
                    (data.taxonNode ? infoRow('分类', (data.taxonNode.cnName||'') + (data.taxonNode.rank ? ' ('+data.taxonNode.rank+')':'')) : '') +
                    (sp.ucn ? infoRow('保护等级', sp.ucn) : '') +
                    (sp.distribution ? infoRow('分布', sp.distribution) : '') +
                    (sp.habitat ? infoRow('生境', sp.habitat) : '') +
                    (sp.description ? infoRow('描述', sp.description) : '') +
                '</div>' +
                '<div class="actions">' +
                    (IS_LOGIN
                        ? '<button class="btn '+(favorited?'favorited':'btn-primary')+'" id="favBtn" onclick="toggleFav()">' +
                            (favorited ? '★ 已收藏' : '☆ 收藏') +
                          '</button>'
                        : '<span class="empty-tip" style="padding:0">请先 <a href="${pageContext.request.contextPath}/page/login">登录</a> 后收藏</span>'
                    ) +
                    '<a class="btn btn-outline" href="${pageContext.request.contextPath}/page/species/list">返回列表</a>' +
                '</div>' +
            '</div>' +
        '</div>';
}

function infoRow(label, val) {
    return '<div class="info-row"><div class="label">' + label + '</div><div class="value">' + (val || '-') + '</div></div>';
}

function toggleFav() {
    var btn = document.getElementById('favBtn');
    if (!btn) return;
    var isFav = btn.classList.contains('favorited');
    if (isFav) {
        // 取消收藏
        fetch(ctx + '/api/favorite/' + SPECIES_ID, { method:'DELETE' })
            .then(r=>r.json()).then(d=>{
                if (d.code === 0) {
                    btn.classList.remove('favorited'); btn.classList.add('btn-primary');
                    btn.textContent = '☆ 收藏';
                } else alert('操作失败');
            }).catch(()=>alert('操作失败'));
    } else {
        fetch(ctx + '/api/favorite?speciesId=' + SPECIES_ID, { method:'POST' })
            .then(r=>r.json()).then(d=>{
                if (d.code === 0) {
                    btn.classList.add('favorited'); btn.classList.remove('btn-primary');
                    btn.textContent = '★ 已收藏';
                } else alert('操作失败');
            }).catch(()=>alert('操作失败'));
    }
}

// 入口
SPECIES_ID = getQuery('speciesId');
if (!SPECIES_ID) {
    document.getElementById('detailArea').innerHTML = '<div class="empty-tip">缺少 speciesId 参数</div>';
} else {
    fetch(ctx + '/api/species/' + SPECIES_ID)
        .then(r => r.json())
        .then(d => {
            if (d.code === 0) renderDetail(d.data);
            else document.getElementById('detailArea').innerHTML = '<div class="empty-tip">' + (d.msg || '加载失败') + '</div>';
        })
        .catch(()=>{ alert('操作失败'); document.getElementById('detailArea').innerHTML = '<div class="empty-tip">网络错误</div>'; });
}
</script>
</body>
</html>
