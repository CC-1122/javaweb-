<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：专家问答详情
    路由：GET /page/expert/question/detail（PageController.expertQuestionDetail）
    数据：当前用户 ID 与是否专家由 session 的 LOGIN_USER + nav.jsp 的 _szExpert 注入脚本
    交互：/api/expert/question/{id} 取问题与答复；可改公开状态、接受分派、补充材料、提交答复
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>问题详情 - 森知专家问答</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：返回链接 + 问题详情容器（脚本渲染） --%>
<main id="mainContent" class="app-main page-shell narrow">
    <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/expert/question" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回问答</a>
    <div id="questionDetail"><div class="loading-state">正在读取问题...</div></div>
</main>
<%-- 内联脚本：加载问题、按角色渲染操作按钮与答复列表 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx=window.APP_CONTEXT||'',id=new URLSearchParams(location.search).get('questionId'),question=null;
    var currentUser=Number('${sessionScope.LOGIN_USER.userId}'||0),isExpert=${_szExpert ? 'true' : 'false'};
    var statusNames={PENDING_ASSIGN:'待分配',TO_ACCEPT:'待接收',PROCESSING:'处理中',NEED_SUPPLY:'待补充',ANSWERED:'已答复',CLOSED:'已关闭'};
    if(!id||!/^\d+$/.test(id)){showError('缺少有效的问题编号');return;}load();
    function load(){Senzhi.api('/api/expert/question/'+id).then(render).catch(function(e){showError(e.message);});}
    function showError(message){var box=document.getElementById('questionDetail');box.innerHTML='<div class="empty-state"><i data-lucide="circle-alert"></i><h3>无法查看该问题</h3><p></p></div>';box.querySelector('p').textContent=message;if(window.lucide)window.lucide.createIcons();}
    function render(data){
        question=data.question;var box=document.getElementById('questionDetail');box.innerHTML='';
        var panel=document.createElement('section');panel.className='identify-form';
        var top=document.createElement('div');top.className='page-heading';
        var titleBox=document.createElement('div'),title=document.createElement('h1');title.textContent=question.title;titleBox.appendChild(title);
        var status=document.createElement('span');status.className='status-pill '+(question.status==='ANSWERED'?'':'pending');status.textContent=statusNames[question.status]||question.status;
        top.appendChild(titleBox);top.appendChild(status);panel.appendChild(top);
        var meta=document.createElement('p');meta.className='text-muted';meta.textContent='编号 '+question.questionNo+' · '+Senzhi.dateText(question.createdAt)+' · '+(question.isPublic===1?'公开问答':'私密问答');panel.appendChild(meta);
        var background=document.createElement('div');background.style.whiteSpace='pre-wrap';background.style.overflowWrap='anywhere';background.textContent=question.background||'未填写详细背景';panel.appendChild(background);box.appendChild(panel);
        if(currentUser===question.askerId){
            var visibility=document.createElement('button');visibility.type='button';visibility.className='btn-app secondary';visibility.style.margin='12px 0';visibility.textContent=question.isPublic===1?'设为私密':'公开该问答';
            visibility.addEventListener('click',function(){Senzhi.api('/api/expert/question/'+id+'/visibility',{method:'POST',data:{isPublic:question.isPublic!==1}}).then(function(){Senzhi.toast('公开状态已更新');load();}).catch(function(e){Senzhi.toast(e.message,'error');});});box.appendChild(visibility);
        }
        if(isExpert&&question.status==='TO_ACCEPT'){
            var accept=document.createElement('button');accept.type='button';accept.className='btn-app';accept.style.margin='12px 0 12px 8px';accept.textContent='接受分派';
            accept.addEventListener('click',function(){Senzhi.api('/api/expert/question/'+id+'/accept',{method:'POST'}).then(function(){Senzhi.toast('已接受问题');load();}).catch(function(e){Senzhi.toast(e.message,'error');});});box.appendChild(accept);
        }
        if(currentUser===question.askerId&&question.status==='NEED_SUPPLY'){
            var supplyForm=document.createElement('form');supplyForm.className='identify-form';supplyForm.style.marginTop='16px';
            supplyForm.innerHTML='<h2>补充观察材料</h2><p class="text-muted">请按上文专家要求补充；提交后问题回到处理中，原记录继续保留。</p><div class="field"><textarea id="supplyContent" required maxlength="2000" placeholder="描述补充的媒体、观察特征或其他证据"></textarea></div><div class="field-error" id="supplyError"></div><button class="btn-app" type="submit">提交补充材料</button>';
            supplyForm.addEventListener('submit',function(e){e.preventDefault();var content=document.getElementById('supplyContent').value.trim();if(!content){document.getElementById('supplyError').textContent='补充内容不能为空';return;}Senzhi.api('/api/expert/question/'+id+'/supply',{method:'POST',data:{content:content}}).then(function(){Senzhi.toast('补充材料已提交');load();}).catch(function(e2){document.getElementById('supplyError').textContent=e2.message;});});box.appendChild(supplyForm);
        }
        var replies=document.createElement('section');replies.className='detail-section';
        var h2=document.createElement('h2');h2.textContent='专家答复（'+(data.replies||[]).length+'）';replies.appendChild(h2);
        if(!data.replies||!data.replies.length){var empty=document.createElement('div');empty.className='empty-state';empty.textContent='暂无答复，请等待受理专家处理';replies.appendChild(empty);}
        (data.replies||[]).forEach(function(reply){var item=document.createElement('article');item.className='candidate';var role=document.createElement('strong');role.textContent='专家答复';var time=document.createElement('div');time.className='text-muted';time.textContent=Senzhi.dateText(reply.createdAt);var content=document.createElement('p');content.style.whiteSpace='pre-wrap';content.style.overflowWrap='anywhere';content.textContent=reply.content;item.appendChild(role);item.appendChild(time);item.appendChild(content);replies.appendChild(item);});box.appendChild(replies);
        if(isExpert&&['PROCESSING','ANSWERED'].indexOf(question.status)>=0){
            var form=document.createElement('form');form.className='identify-form';form.style.marginTop='18px';var h=document.createElement('h2');h.textContent='提交专业答复';var field=document.createElement('div');field.className='field';var textarea=document.createElement('textarea');textarea.required=true;textarea.maxLength=5000;textarea.placeholder='请说明判断依据；如需补充材料，请明确提出。';field.appendChild(textarea);var error=document.createElement('div');error.className='field-error';var submit=document.createElement('button');submit.className='btn-app';submit.type='submit';submit.textContent='提交答复';
            form.appendChild(h);form.appendChild(field);form.appendChild(error);form.appendChild(submit);
            form.addEventListener('submit',function(e){e.preventDefault();if(!textarea.value.trim()){error.textContent='答复内容不能为空';return;}Senzhi.api('/api/expert/question/'+id+'/reply',{method:'POST',data:{content:textarea.value.trim()}}).then(function(){Senzhi.toast('答复已提交');load();}).catch(function(e2){error.textContent=e2.message;});});box.appendChild(form);
        }
        if(window.lucide)window.lucide.createIcons();
    }
});
</script>
</body>
</html>
