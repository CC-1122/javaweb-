<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：专家工作台
    路由：GET /page/expert/workbench（PageController.expertWorkbench，服务端校验 EXPERT/SUPER_ADMIN，否则 error/403）
    数据：无服务端属性；分派问题与待复核记录由接口异步加载
    交互：接收问题、答复、要求补充材料；对识别结果/观察记录提交复核结论
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>专家工作台 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 问题面板 + 待复核面板 --%>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading"><div><span class="eyebrow">EXPERT WORKBENCH</span><h1>专家工作台</h1><p>只显示分派给当前专家的问题；识别与观察复核单独保存结论、处理人和时间。</p></div><div class="heading-actions"><button class="btn-app" id="questionTab" type="button"><i data-lucide="messages-square"></i>专家问题 <span id="questionCount">0</span></button><button class="btn-app secondary" id="verificationTab" type="button"><i data-lucide="badge-check"></i>待复核 <span id="verificationCount">0</span></button></div></div>
    <%-- 面板一：分派给我的专家问题（表格，脚本渲染行） --%>
    <section id="questionsPanel" class="data-panel"><div class="filter-bar" style="padding:10px 12px 0"><input id="questionKeyword" class="form-control" style="width:220px" placeholder="标题 / 背景 / 编号" aria-label="问题关键词"/><button class="btn-app secondary" id="questionSearch" type="button">查询</button></div><div class="table-responsive"><table class="table align-middle mobile-cards"><thead><tr><th>问题编号</th><th>标题</th><th>状态</th><th>提问时间</th><th>操作</th></tr></thead><tbody id="questionBody"><tr><td colspan="5" class="loading-state">正在读取分派问题...</td></tr></tbody></table></div></section>
    <%-- 面板二：待复核的识别结果 / 观察记录（默认隐藏） --%>
    <section id="verificationPanel" class="data-panel" hidden><div class="table-responsive"><table class="table align-middle mobile-cards"><thead><tr><th>对象</th><th>物种</th><th>机器分值 / 观察说明</th><th>申请时间</th><th>操作</th></tr></thead><tbody id="verificationBody"><tr><td colspan="5" class="loading-state">正在读取复核申请...</td></tr></tbody></table></div></section>
</main>
<%-- 弹窗：答复问题 / 要求补充材料 --%>
<div class="modal fade" id="replyModal" tabindex="-1"><div class="modal-dialog modal-lg"><form class="modal-content" id="replyForm"><div class="modal-header"><h2 class="modal-title fs-5" id="replyTitle">答复问题</h2><button class="btn-close" type="button" data-bs-dismiss="modal" aria-label="关闭"></button></div><div class="modal-body"><div class="notice-box info" style="white-space:pre-wrap;max-height:260px;overflow:auto" id="replyBackground"></div><div class="field" style="margin-top:16px"><label for="replyContent">答复或补充材料要求</label><textarea id="replyContent" required maxlength="5000" placeholder="提交答复时填写判断依据；要求补充时明确列出所需材料"></textarea></div><div class="field-error" id="replyError"></div></div><div class="modal-footer"><button class="btn btn-outline-warning" id="needSupplyButton" type="button">要求补充材料</button><button class="btn btn-primary" type="submit">提交专业答复</button></div></form></div></div>
<%-- 弹窗：提交复核结论（确认 / 需补充 / 不能确定） --%>
<div class="modal fade" id="verificationModal" tabindex="-1"><div class="modal-dialog"><form class="modal-content" id="verificationForm"><div class="modal-header"><h2 class="modal-title fs-5">提交复核结论</h2><button class="btn-close" type="button" data-bs-dismiss="modal" aria-label="关闭"></button></div><div class="modal-body"><div id="verificationContext"></div><input type="hidden" id="verifyType"/><input type="hidden" id="verifyId"/><div class="field"><label for="verifyConclusion">结论</label><select id="verifyConclusion" class="form-select"><option value="CONFIRM">确认机器候选 / 观察通过</option><option value="NEED_MORE">需要补充材料</option><option value="UNCERTAIN">暂不能确定</option></select></div><div class="field"><label for="verifyOpinion">判断依据与意见</label><textarea id="verifyOpinion" required maxlength="1000" placeholder="说明依据、需补充的材料或不能确定的原因"></textarea></div><div class="field-error" id="verifyError"></div></div><div class="modal-footer"><button class="btn btn-secondary" type="button" data-bs-dismiss="modal">取消</button><button class="btn btn-primary" type="submit">保存复核结论</button></div></form></div></div>
<%-- 公共识别结果渲染脚本（复核弹窗里展示识别媒体与候选） --%>
<script src="${pageContext.request.contextPath}/static/js/identify-view.js?v=mock3"></script>
<%-- 内联脚本：加载分派问题与待复核列表、答复与复核提交 --%>
<script>
document.addEventListener('DOMContentLoaded',function(){
    var questions=[],pending=[],replyId=null,replyModal=null,verifyModal=null;
    var statusNames={PENDING_ASSIGN:'待分配',TO_ACCEPT:'待接收',PROCESSING:'处理中',NEED_SUPPLY:'待补充',ANSWERED:'已答复',CLOSED:'已关闭'};
    replyModal=new bootstrap.Modal(document.getElementById('replyModal'));verifyModal=new bootstrap.Modal(document.getElementById('verificationModal'));
    function loadQuestions(){var box=document.getElementById('questionKeyword');var kw=box?box.value.trim():'';Senzhi.api('/api/expert/questions?pageNum=1&pageSize=100'+(kw?'&keyword='+encodeURIComponent(kw):'')).then(function(data){questions=data.list||[];document.getElementById('questionCount').textContent=questions.length;renderQuestions();}).catch(function(e){errorRow('questionBody',5,e.message);});}
    var qsBtn=document.getElementById('questionSearch');if(qsBtn)qsBtn.addEventListener('click',loadQuestions);
    function renderQuestions(){var body=document.getElementById('questionBody');body.innerHTML='';if(!questions.length){errorRow('questionBody',5,'暂无分派给你的问题');return;}questions.forEach(function(q){var tr=document.createElement('tr');addCell(tr,q.questionNo);var link=document.createElement('a');link.href=(window.APP_CONTEXT||'')+'/page/expert/question/detail?questionId='+q.qId;link.textContent=q.title;var td=document.createElement('td');td.appendChild(link);tr.appendChild(td);addCell(tr,statusNames[q.status]||q.status);addCell(tr,Senzhi.dateText(q.createdAt));var actions=document.createElement('td');
            if(q.status==='TO_ACCEPT')actions.appendChild(button('接收','btn-outline-success',function(){acceptQuestion(q.qId);}));
            if(['PROCESSING','ANSWERED'].indexOf(q.status)>=0)actions.appendChild(button('处理 / 答复','btn-outline-primary',function(){openReply(q.qId);}));
            if(!actions.children.length)actions.textContent='查看';tr.appendChild(actions);labelCells(tr,['编号','标题','状态','提问时间','操作']);body.appendChild(tr);});}
    function acceptQuestion(id){Senzhi.api('/api/expert/question/'+id+'/accept',{method:'POST'}).then(function(){Senzhi.toast('已接收问题');loadQuestions();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    function openReply(id){Senzhi.api('/api/expert/question/'+id).then(function(data){var q=data.question;replyId=id;document.getElementById('replyTitle').textContent=q.title;document.getElementById('replyBackground').textContent=q.background||'无详细背景';document.getElementById('replyContent').value='';document.getElementById('replyError').textContent='';document.getElementById('needSupplyButton').disabled=q.status!=='PROCESSING';replyModal.show();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    document.getElementById('replyForm').addEventListener('submit',function(e){e.preventDefault();var content=document.getElementById('replyContent').value.trim();if(!content){document.getElementById('replyError').textContent='答复内容不能为空';return;}Senzhi.api('/api/expert/question/'+replyId+'/reply',{method:'POST',data:{content:content}}).then(function(){replyModal.hide();Senzhi.toast('答复已保存并通知提问人');loadQuestions();}).catch(function(e2){document.getElementById('replyError').textContent=e2.message;});});
    document.getElementById('needSupplyButton').addEventListener('click',function(){var content=document.getElementById('replyContent').value.trim();if(!content){document.getElementById('replyError').textContent='请明确需要补充的材料';return;}Senzhi.api('/api/expert/question/'+replyId+'/need-supply',{method:'POST',data:{content:content}}).then(function(){replyModal.hide();Senzhi.toast('已通知提问人补充材料');loadQuestions();}).catch(function(e){document.getElementById('replyError').textContent=e.message;});});
    function loadPending(){Senzhi.api('/api/expert/verification/pending').then(function(data){pending=data||[];document.getElementById('verificationCount').textContent=pending.length;renderPending();}).catch(function(e){errorRow('verificationBody',5,e.message);});}
    function renderPending(){var body=document.getElementById('verificationBody');body.innerHTML='';if(!pending.length){errorRow('verificationBody',5,'暂无待复核记录');return;}pending.forEach(function(v){var tr=document.createElement('tr');addCell(tr,(v.type==='IDENTIFY'?'识别结果':'观察记录')+' #'+v.id);addCell(tr,v.speciesId?'物种 #'+v.speciesId:'待鉴定');addCell(tr,v.type==='IDENTIFY'?(v.score!=null?(Number(v.score)*100).toFixed(1)+'%':'-'):(v.description||'-'));addCell(tr,Senzhi.dateText(v.requestedAt||v.createdAt));var td=document.createElement('td');td.appendChild(button('复核','btn-outline-primary',function(){openVerification(v);}));tr.appendChild(td);labelCells(tr,['对象','物种','分值 / 说明','申请时间','操作']);body.appendChild(tr);});}
    function openVerification(v){
        var panel = document.getElementById('verificationContext');
        panel.replaceChildren();
        document.getElementById('verifyConclusion').selectedIndex = 0;
        if (v.type === 'IDENTIFY') {
            var info = document.createElement('p');
            info.textContent = '识别任务 #' + v.taskId + ' · ' + v.candidate.source +
                (v.speciesId ? ' · 物种 #' + v.speciesId : '');
            var background = document.createElement('p');
            background.textContent = '申请背景：' + (v.background || '未填写');
            panel.append(info, background);
            IdentifyView.appendMedia(panel, v);
            IdentifyView.appendResult(panel, v, v.candidate);
        } else {
            panel.textContent = v.description || '未填写观察说明';
        }
        document.getElementById('verifyType').value=v.type;document.getElementById('verifyId').value=v.id;document.getElementById('verifyOpinion').value='';document.getElementById('verifyError').textContent='';verifyModal.show();}
    document.getElementById('verificationForm').addEventListener('submit',function(e){e.preventDefault();var opinion=document.getElementById('verifyOpinion').value.trim();if(!opinion){document.getElementById('verifyError').textContent='请填写判断依据或具体原因';return;}Senzhi.api('/api/expert/verification',{method:'POST',data:{targetType:document.getElementById('verifyType').value,targetId:document.getElementById('verifyId').value,conclusion:document.getElementById('verifyConclusion').value,opinion:opinion}}).then(function(){verifyModal.hide();Senzhi.toast('复核结论已保存');loadPending();}).catch(function(e2){document.getElementById('verifyError').textContent=e2.message;});});
    function switchPanel(showVerification){document.getElementById('questionsPanel').hidden=showVerification;document.getElementById('verificationPanel').hidden=!showVerification;document.getElementById('questionTab').classList.toggle('secondary',showVerification);document.getElementById('verificationTab').classList.toggle('secondary',!showVerification);if(showVerification)loadPending();else loadQuestions();}
    document.getElementById('questionTab').addEventListener('click',function(){switchPanel(false);});document.getElementById('verificationTab').addEventListener('click',function(){switchPanel(true);});
    function addCell(row,text){var td=document.createElement('td');td.textContent=text==null?'-':text;row.appendChild(td);}
    function labelCells(row,labels){Array.prototype.forEach.call(row.children,function(td,i){if(labels[i])td.setAttribute('data-label',labels[i]);});}
    function button(text,cls,handler){var b=document.createElement('button');b.type='button';b.className='btn btn-sm '+cls;b.textContent=text;b.addEventListener('click',handler);return b;}
    function errorRow(id,columns,text){document.getElementById(id).innerHTML='<tr><td colspan="'+columns+'" class="empty-state"></td></tr>';document.querySelector('#'+id+' td').textContent=text;}
    loadQuestions();loadPending();
});
</script>
</body>
</html>
