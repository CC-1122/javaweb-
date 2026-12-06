<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>野外任务 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading"><div><span class="eyebrow">FIELDWORK WORKSPACE</span><h1>野外调查任务</h1><p>任务按执行人或所属单位隔离，计划、采集和验收使用同一状态流转。</p></div><c:if test="${_szOrgManager or _szAdmin}"><button class="btn-app" id="newTaskButton" type="button"><i data-lucide="plus"></i>创建任务</button></c:if></div>
    <div class="filter-bar"><select id="taskStatus" class="form-select" style="width:180px"><option value="">全部状态</option><option value="DRAFT">草稿</option><option value="TO_ACCEPT">待接收</option><option value="TO_START">待开始</option><option value="IN_PROGRESS">进行中</option><option value="TO_ACCEPTANCE">待验收</option><option value="NEED_FIX">需补正</option><option value="COMPLETED">已完成</option><option value="CANCELLED">已取消</option></select><button class="btn-app" id="filterButton" type="button"><i data-lucide="filter"></i>筛选</button><button class="btn-app secondary" id="myButton" type="button">只看我的任务</button></div>
    <div class="filter-bar"><strong>已选 <span id="selectedCount">0</span> 项</strong><button class="btn btn-sm btn-outline-danger" id="batchDelete" disabled type="button"><i data-lucide="trash-2"></i>批量删除</button><span class="text-muted">仅草稿或已取消任务可删除，有成果的保留归档</span></div>
    <div id="taskList"><div class="loading-state">正在读取任务...</div></div><div id="pagination"></div>
</main>
<c:if test="${_szOrgManager or _szAdmin}">
<div class="app-modal-mask" id="createModal"><form class="app-modal" id="createForm"><div class="app-modal-head"><h2>创建调查任务草稿</h2><button type="button" id="closeCreate" aria-label="关闭"><i data-lucide="x"></i></button></div><div class="app-modal-body">
    <div class="row g-3"><div class="col-md-6"><div class="field"><label for="taskNo">任务编号</label><input id="taskNo" required maxlength="40" placeholder="例如 T-2026-001"/></div></div><div class="col-md-6"><div class="field"><label for="taskName">任务名称</label><input id="taskName" required maxlength="120" placeholder="例如 林地 A 秋季走查"/></div></div>
    <div class="col-md-6"><div class="field"><label for="projectId">调查项目</label><select id="projectId" required></select></div></div><div class="col-md-6"><div class="field"><label for="areaId">作业区</label><select id="areaId" required></select></div></div>
    <div class="col-md-6"><div class="field"><label for="execMethod">执行方式</label><select id="execMethod"><option value="GROUND">地面走查</option><option value="DRONE">无人机巡查</option></select></div></div><div class="col-md-6"><div class="field"><label for="priority">优先级</label><select id="priority"><option value="1">高</option><option value="2" selected>中</option><option value="3">低</option></select></div></div>
    <div class="col-md-6"><div class="field"><label for="startTime">计划开始</label><input id="startTime" type="datetime-local"/></div></div><div class="col-md-6"><div class="field"><label for="endTime">计划结束</label><input id="endTime" type="datetime-local"/></div></div></div>
    <div class="field"><label for="surveyGoal">调查目标与材料要求</label><textarea id="surveyGoal" maxlength="2000" placeholder="调查对象、目标物种、工作内容和成果要求"></textarea></div><div class="notice-box info"><i data-lucide="info"></i><span>先创建草稿，再在任务详情中设计点位并发布。地面任务至少需要一个计划点。</span></div><div class="field-error" id="createError"></div><button class="btn-app" type="submit"><i data-lucide="save"></i>保存草稿</button>
</div></form></div>
</c:if>
<script>
document.addEventListener('DOMContentLoaded',function(){
    var ctx=window.APP_CONTEXT||'',page=1,pageSize=9,onlyMine=false,selected={},tasks=[],projects=[],areas=[];
    var canManage=${_szOrgManager or _szAdmin ? 'true':'false'};
    var names={DRAFT:'草稿',TO_ACCEPT:'待接收',TO_START:'待开始',IN_PROGRESS:'进行中',TO_ACCEPTANCE:'待验收',NEED_FIX:'需补正',COMPLETED:'已完成',CANCELLED:'已取消'};
    function load(){selected={};updateSelected();var q=new URLSearchParams({pageNum:page,pageSize:pageSize});if(document.getElementById('taskStatus').value)q.set('status',document.getElementById('taskStatus').value);Senzhi.api((onlyMine?'/api/task/my':'/api/task/list')+'?'+q).then(render).catch(function(e){document.getElementById('taskList').innerHTML='<div class="empty-state"></div>';document.querySelector('#taskList .empty-state').textContent=e.message;});}
    function render(data){tasks=data.list||[];var box=document.getElementById('taskList');box.innerHTML='';if(!tasks.length){box.innerHTML='<div class="empty-state"><i data-lucide="clipboard-x"></i><h3>暂无任务</h3><p>调整筛选条件，或由单位管理者创建任务</p></div>';}var grid=document.createElement('div');grid.className='species-grid';
        tasks.forEach(function(t){var card=document.createElement('article');card.className='species-card';card.style.padding='17px';var top=document.createElement('div');top.style.display='flex';top.style.gap='8px';
            var check=document.createElement('input');check.type='checkbox';check.disabled=!canManage||['DRAFT','CANCELLED'].indexOf(t.status)<0;check.setAttribute('aria-label','选择任务 '+t.taskNo);check.addEventListener('change',function(){if(check.checked)selected[t.taskId]=true;else delete selected[t.taskId];updateSelected();});
            var title=document.createElement('a');title.href=ctx+'/page/task/detail?taskId='+t.taskId;title.style.flex='1';title.innerHTML='<strong></strong>';title.querySelector('strong').textContent=t.name||t.taskNo;
            var status=document.createElement('span');status.className='status-pill '+(t.status==='COMPLETED'?'':t.status==='CANCELLED'?'error':'pending');status.textContent=names[t.status]||t.status;top.appendChild(check);top.appendChild(title);top.appendChild(status);
            var meta=document.createElement('p');meta.className='text-muted';meta.textContent=t.taskNo+' · '+(t.execMethod==='DRONE'?'无人机巡查':'地面走查')+' · 作业区 #'+t.areaId+' · 项目 #'+t.projectId;
            var goal=document.createElement('p');goal.textContent=t.surveyGoal||'未填写调查目标';goal.style.minHeight='44px';
            var time=document.createElement('small');time.className='text-muted';time.textContent=Senzhi.dateText(t.startTime)+' 至 '+Senzhi.dateText(t.endTime);
            var actions=document.createElement('div');actions.className='heading-actions';actions.style.marginTop='12px';var detail=document.createElement('a');detail.className='btn btn-sm btn-outline-secondary';detail.href=ctx+'/page/task/detail?taskId='+t.taskId;detail.textContent='查看详情';actions.appendChild(detail);
            if(canManage&&['DRAFT','CANCELLED'].indexOf(t.status)>=0){var del=document.createElement('button');del.className='btn btn-sm btn-outline-danger';del.type='button';del.textContent='删除';del.addEventListener('click',function(){removeTasks([t.taskId]);});actions.appendChild(del);}
            card.appendChild(top);card.appendChild(meta);card.appendChild(goal);card.appendChild(time);card.appendChild(actions);grid.appendChild(card);
        });box.appendChild(grid);Senzhi.pagination('#pagination',data,function(p){page=p;load();},function(s){pageSize=s;page=1;load();});if(window.lucide)window.lucide.createIcons();}
    function updateSelected(){var count=Object.keys(selected).length;document.getElementById('selectedCount').textContent=count;document.getElementById('batchDelete').disabled=count===0;}
    function removeTasks(ids){if(!confirm('确认删除 '+ids.length+' 项任务？仅草稿或已取消任务可删除。'))return;var q=new URLSearchParams();ids.forEach(function(id){q.append('ids',id);});Senzhi.api('/api/task/batch-delete',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:q.toString()}).then(function(r){var msg='成功 '+r.successCount+' 项';if(r.failedItems.length)msg+='，失败 '+r.failedItems.length+' 项：'+r.failedItems.map(function(x){return '#'+x.id+' '+x.reason;}).join('；');Senzhi.toast(msg,r.failedItems.length?'info':'success');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    document.getElementById('filterButton').addEventListener('click',function(){page=1;load();});document.getElementById('myButton').addEventListener('click',function(){onlyMine=!onlyMine;this.classList.toggle('secondary',!onlyMine);page=1;load();});document.getElementById('batchDelete').addEventListener('click',function(){removeTasks(Object.keys(selected));});
    var createButton=document.getElementById('newTaskButton');if(createButton){createButton.addEventListener('click',function(){loadOptions();document.getElementById('createModal').classList.add('show');});document.getElementById('closeCreate').addEventListener('click',function(){document.getElementById('createModal').classList.remove('show');});document.getElementById('projectId').addEventListener('change',filterAreas);document.getElementById('createForm').addEventListener('submit',createTask);}
    function loadOptions(){Senzhi.api('/api/org/project/list?pageNum=1&pageSize=100').then(function(data){projects=data.list||[];fillSelect('projectId',projects,'projectId','name');filterAreas();});Senzhi.api('/api/area/list?pageNum=1&pageSize=100').then(function(data){areas=data.list||[];filterAreas();});}
    function fillSelect(id,list,key,label){var select=document.getElementById(id);select.innerHTML='';list.forEach(function(item){var option=document.createElement('option');option.value=item[key];option.textContent=item[label]||('#'+item[key]);select.appendChild(option);});}
    function filterAreas(){var project=projects.find(function(p){return String(p.projectId)===document.getElementById('projectId').value;});var allowed=project?areas.filter(function(a){return a.orgId===project.orgId;}):areas;fillSelect('areaId',allowed,'areaId','name');}
    function createTask(e){e.preventDefault();var data={taskNo:document.getElementById('taskNo').value.trim(),name:document.getElementById('taskName').value.trim(),projectId:Number(document.getElementById('projectId').value),areaId:Number(document.getElementById('areaId').value),execMethod:document.getElementById('execMethod').value,priority:Number(document.getElementById('priority').value),startTime:document.getElementById('startTime').value||null,endTime:document.getElementById('endTime').value||null,surveyGoal:document.getElementById('surveyGoal').value.trim(),scopeType:'FULL_AREA',planVersion:1};
        if(!data.projectId||!data.areaId){document.getElementById('createError').textContent='请选择同一单位的项目和作业区';return;}
        Senzhi.api('/api/task',{method:'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(task){Senzhi.toast('草稿已创建，请继续设计计划');location.href=ctx+'/page/task/detail?taskId='+task.taskId;}).catch(function(e2){document.getElementById('createError').textContent=e2.message;});}
    load();
});
</script>
</body>
</html>
