<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：专家问答列表（公开问答 + 我的提问）
    路由：GET /page/expert/question（PageController.expertQuestionList）
    数据：JSTL 用 sessionScope.LOGIN_USER 控制提交表单与「我的提问」页签；URL 参数 speciesId 可预填提问
    交互：/api/expert/question/list、/api/expert/question/my 加载列表；POST /api/expert/question 提交问题
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>专家问答 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 提问表单（登录可见） + 筛选栏 + 列表 --%>
<main id="mainContent" class="app-main page-shell narrow">
    <div class="page-heading"><div><span class="eyebrow">EXPERT CONSULTATION</span><h1>专家问答</h1><p>公开问答供游客学习；你的私密问题仅对本人、受理专家和授权管理员可见。</p></div><c:if test="${not empty sessionScope.LOGIN_USER}"><button class="btn-app" id="toggleAsk" type="button"><i data-lucide="plus"></i>提交问题</button></c:if></div>
    <c:if test="${not empty sessionScope.LOGIN_USER}">
        <form class="identify-form" id="askForm" hidden style="margin-bottom:18px">
            <h2>向专家描述问题</h2>
            <div class="field"><label for="questionTitle">问题标题</label><input id="questionTitle" required maxlength="120" placeholder="简明描述需要判断的问题"/></div>
            <div class="field"><label for="questionBackground">观察背景与疑问</label><textarea id="questionBackground" required maxlength="5000" placeholder="请补充时间、生境、已观察到的特征，以及希望专家回答的重点"></textarea></div>
            <div class="form-check mb-3"><input class="form-check-input" id="questionPublic" type="checkbox"/><label class="form-check-label" for="questionPublic">允许在问答完成后公开展示</label></div>
            <div class="field-error" id="askError"></div><button class="btn-app" type="submit"><i data-lucide="send"></i>提交问题</button>
        </form>
    </c:if>
    <%-- 筛选栏：问答范围页签、状态筛选、关键词 --%>
    <div class="filter-bar">
        <div class="btn-group" role="group" aria-label="问答范围"><button class="btn btn-success" id="publicTab" type="button">公开问答</button><c:if test="${not empty sessionScope.LOGIN_USER}"><button class="btn btn-outline-success" id="myTab" type="button">我的提问</button></c:if></div>
        <select id="questionStatus" class="form-select" style="width:160px"><option value="">全部状态</option><option value="PENDING_ASSIGN">待分配</option><option value="TO_ACCEPT">待接收</option><option value="PROCESSING">处理中</option><option value="NEED_SUPPLY">待补充</option><option value="ANSWERED">已答复</option><option value="CLOSED">已关闭</option></select>
        <input id="questionKeyword" class="form-control" style="width:200px" placeholder="标题 / 背景 / 编号" aria-label="问答关键词"/>
        <button class="btn-app secondary" id="filterButton" type="button"><i data-lucide="filter"></i>筛选</button>
    </div>
    <%-- 问答列表容器（脚本渲染卡片） --%>
    <div id="questionList"><div class="loading-state">正在读取问答...</div></div><div id="pagination"></div>
</main>
<%-- 内联脚本：切换公开/我的、加载列表、提交新问题 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', mode = 'public', page = 1, pageSize = 10;
    var statusNames = { PENDING_ASSIGN:'待分配', TO_ACCEPT:'待接收', PROCESSING:'处理中', NEED_SUPPLY:'待补充', ANSWERED:'已答复', CLOSED:'已关闭' };
    function load() {
        var endpoint = mode === 'my' ? '/api/expert/question/my' : '/api/expert/question/list';
        var q = new URLSearchParams({pageNum:page,pageSize:pageSize}); if(document.getElementById('questionStatus').value)q.set('status',document.getElementById('questionStatus').value); if(document.getElementById('questionKeyword').value.trim())q.set('keyword',document.getElementById('questionKeyword').value.trim());
        Senzhi.api(endpoint + '?' + q).then(render).catch(function(e){document.getElementById('questionList').innerHTML='<div class="empty-state"></div>';document.querySelector('#questionList .empty-state').textContent=e.message;});
    }
    function render(data) {
        var box=document.getElementById('questionList');box.innerHTML='';
        if(!data.list||!data.list.length){box.innerHTML='<div class="empty-state"><i data-lucide="message-circle-question"></i><h3>暂无问答</h3><p>可以提交一个新的专家问题</p></div>';}
        (data.list||[]).forEach(function(q){
            var card=document.createElement('a');card.className='species-card';card.style.display='block';card.style.padding='17px';card.style.marginBottom='10px';card.href=ctx+'/page/expert/question/detail?questionId='+q.qId;
            var top=document.createElement('div');top.style.display='flex';top.style.justifyContent='space-between';top.style.gap='12px';
            var title=document.createElement('strong');title.textContent=q.title;
            var status=document.createElement('span');status.className='status-pill '+(q.status==='ANSWERED'?'':'pending');status.textContent=statusNames[q.status]||q.status;
            top.appendChild(title);top.appendChild(status);
            var meta=document.createElement('div');meta.className='text-muted';meta.style.marginTop='8px';meta.textContent='问题编号 '+q.questionNo+' · '+Senzhi.dateText(q.createdAt)+(q.isPublic===1?' · 公开':' · 私密');
            card.appendChild(top);card.appendChild(meta);box.appendChild(card);
        });
        Senzhi.pagination('#pagination',data,function(p){page=p;load();},function(s){pageSize=s;page=1;load();});if(window.lucide)window.lucide.createIcons();
    }
    function switchMode(next){mode=next;page=1;document.getElementById('publicTab').className=next==='public'?'btn btn-success':'btn btn-outline-success';var my=document.getElementById('myTab');if(my)my.className=next==='my'?'btn btn-success':'btn btn-outline-success';load();}
    document.getElementById('publicTab').addEventListener('click',function(){switchMode('public');});var myTab=document.getElementById('myTab');if(myTab)myTab.addEventListener('click',function(){switchMode('my');});
    document.getElementById('filterButton').addEventListener('click',function(){page=1;load();});
    var toggle=document.getElementById('toggleAsk');if(toggle)toggle.addEventListener('click',function(){var form=document.getElementById('askForm');form.hidden=!form.hidden;});
    var ask=document.getElementById('askForm');if(ask)ask.addEventListener('submit',function(e){
        e.preventDefault();var title=document.getElementById('questionTitle').value.trim(),background=document.getElementById('questionBackground').value.trim();if(!title||!background){document.getElementById('askError').textContent='标题和详细描述不能为空';return;}
        Senzhi.api('/api/expert/question',{method:'POST',data:{title:title,background:background,isPublic:document.getElementById('questionPublic').checked}}).then(function(q){Senzhi.toast('问题已提交');location.href=ctx+'/page/expert/question/detail?questionId='+q.qId;}).catch(function(e2){document.getElementById('askError').textContent=e2.message;});
    });
    var speciesId=new URLSearchParams(location.search).get('speciesId');if(speciesId&&ask){Senzhi.api('/api/species/'+speciesId).then(function(data){document.getElementById('questionTitle').value='关于'+data.species.cnName+'的专家求证';document.getElementById('questionBackground').value='关联物种：'+data.species.cnName+'（Species ID: '+speciesId+'）\n请专家协助判断：';ask.hidden=false;}).catch(function(){});}
    load();
});
</script>
</body>
</html>
