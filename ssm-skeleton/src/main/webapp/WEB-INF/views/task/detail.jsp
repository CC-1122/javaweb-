<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：野外任务详情（计划点位、现场观察、验收）
    路由：GET /page/task/detail（PageController.taskDetail）
    数据：URL 参数 taskId；session 用户 ID 与角色标志位注入脚本，决定可执行的操作
    交互：/api/task/{id} 及 sites/observations/acceptances 等子接口加载；发布、接收、开始、提交验收等按状态流转
    说明：head 额外 include common/map-config.jspf 与 Leaflet，用于计划点位地图
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><link rel="stylesheet" href="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.css"/><script src="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.js"></script><%@ include file="/WEB-INF/views/common/map-config.jspf" %><title>任务详情 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：返回链接 + 详情容器（标题、操作按钮、地图、观察列表均由脚本渲染） --%>
<main id="mainContent" class="app-main page-shell">
    <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/task/list" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回任务列表</a>
    <div id="taskDetail"><div class="loading-state">正在读取任务、计划和成果...</div></div>
</main>
<%-- 内联脚本：并行加载任务及其子资源，按角色与状态渲染区块 --%>
<script>
document.addEventListener('DOMContentLoaded',function(){
    var ctx=window.APP_CONTEXT||'',taskId=new URLSearchParams(location.search).get('taskId'),task=null,sites=[],observations=[],exceptions=[],assignments=[],acceptances=[],flights=[],area=null,siteMap=null,draftMarker=null;
    var currentUser=Number('${sessionScope.LOGIN_USER.userId}'||0),canManage=${_szOrgManager or _szAdmin ? 'true':'false'},canWork=${_szWorker and not _szOrgManager and not _szAdmin ? 'true':'false'};
    var statusNames={DRAFT:'草稿',TO_ACCEPT:'待接收',TO_START:'待开始',IN_PROGRESS:'进行中',TO_ACCEPTANCE:'待验收',NEED_FIX:'需补正',COMPLETED:'已完成',CANCELLED:'已取消'};
    var fixNames={0:'',1:'补位待审批',2:'补位已通过',3:'补位被驳回'};
    var ACCURACY_LIMIT=50;
    var draftKey='senzhiObsDraft:'+taskId+':'+currentUser;
    if(!taskId||!/^\d+$/.test(taskId)){showError('缺少有效的任务编号');return;}load();
    window.addEventListener('resize',function(){if(window.__taskBalance)window.__taskBalance();});
    function load(){Senzhi.api('/api/task/'+taskId).then(function(t){task=t;return Promise.all([Senzhi.api('/api/task/'+taskId+'/sites'),Senzhi.api('/api/task/'+taskId+'/observations'),Senzhi.api('/api/area/'+task.areaId).catch(function(){return null;}),Senzhi.api('/api/task/'+taskId+'/exceptions').catch(function(){return [];}),Senzhi.api('/api/task/'+taskId+'/assignments').catch(function(){return [];}),Senzhi.api('/api/task/'+taskId+'/acceptances').catch(function(){return [];}),Senzhi.api('/api/task/'+taskId+'/flights').catch(function(){return [];})]);}).then(function(values){sites=values[0]||[];observations=values[1]||[];area=values[2];exceptions=values[3]||[];assignments=values[4]||[];acceptances=values[5]||[];flights=values[6]||[];render();}).catch(function(e){showError(e.message);});}
    function showError(message){var box=document.getElementById('taskDetail');box.innerHTML='<div class="empty-state"><i data-lucide="circle-alert"></i><h3>无法查看任务</h3><p></p></div>';box.querySelector('p').textContent=message;if(window.lucide)window.lucide.createIcons();}
    function isTaskExecutor(){return canWork&&task&&Number(task.executorId)===currentUser;}
    function render(){
        var box=document.getElementById('taskDetail');box.innerHTML='';
        var heading=document.createElement('div');heading.className='page-heading';var titleBox=document.createElement('div'),title=document.createElement('h1');title.textContent=task.name||task.taskNo;var sub=document.createElement('p');sub.textContent=task.taskNo+' · '+(task.execMethod==='DRONE'?'无人机巡查':'地面走查')+' · 计划版本 v'+(task.planVersion||1);titleBox.appendChild(title);titleBox.appendChild(sub);var status=document.createElement('span');status.className='status-pill '+(task.status==='COMPLETED'?'':'pending');status.textContent=statusNames[task.status]||task.status;var side=document.createElement('div');side.className='task-heading-side';side.appendChild(status);
        var actions=document.createElement('div');actions.className='heading-actions task-action-bar';
        if(canManage&&task.status==='DRAFT')actions.appendChild(action('发布任务','publish',''));
        if(canManage&&task.status==='TO_ACCEPT')actions.appendChild(action('重开计划','reopen','secondary'));
        if(canManage&&(task.status==='DRAFT'||task.status==='TO_ACCEPT'))actions.appendChild(assignButton());
        if(canManage&&task.status==='TO_ACCEPTANCE')actions.appendChild(checkButton());
        if(task.status==='TO_ACCEPT'&&canWork&&(!task.executorId||Number(task.executorId)===currentUser))actions.appendChild(action('接收任务','accept',''));
        if(task.status==='TO_START'&&isTaskExecutor())actions.appendChild(action('开始执行','start',''));
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&isTaskExecutor())actions.appendChild(action('提交验收','submit',''));
        if(canManage&&task.status==='TO_ACCEPTANCE'){actions.appendChild(action('验收通过','accept-result',''));actions.appendChild(action('退回补正','reject-result','',true));}
        if(canManage&&['COMPLETED','CANCELLED'].indexOf(task.status)<0)actions.appendChild(action('取消任务','cancel','secondary',true));
        if(canManage){var exportBtn=document.createElement('button');exportBtn.className='btn-app secondary';exportBtn.type='button';exportBtn.innerHTML='<i data-lucide="download"></i>导出观察 CSV';exportBtn.addEventListener('click',exportObservations);actions.appendChild(exportBtn);}
        if(canWork||canManage){actions.appendChild(requirementsButton());actions.appendChild(collectionStatusButton());}
        if(canManage&&['DRAFT','CANCELLED'].indexOf(task.status)>=0)actions.appendChild(deleteTaskButton());
        if(actions.children.length)side.appendChild(actions);heading.appendChild(titleBox);heading.appendChild(side);box.appendChild(heading);
        var info=document.createElement('section');info.className='task-facts-panel';var facts=document.createElement('div');facts.className='task-facts-grid';addFact(facts,'调查目标',task.surveyGoal);addFact(facts,'作业区',area?area.name:'作业区 #'+task.areaId);addFact(facts,'计划时间',Senzhi.dateText(task.startTime)+' 至 '+Senzhi.dateText(task.endTime));if(task.materialReq)addFact(facts,'材料要求',task.materialReq);if(task.cancelReason)addFact(facts,'退回 / 取消原因',task.cancelReason);info.appendChild(facts);box.appendChild(info);
        var layout=document.createElement('div');layout.className='task-layout';
        var leftCol=document.createElement('div');leftCol.className='task-col task-col-left';
        var rightCol=document.createElement('div');rightCol.className='task-col task-col-right';
        layout.appendChild(leftCol);layout.appendChild(rightCol);box.appendChild(layout);
        var plan=document.createElement('section');plan.className='task-card';var planTitle=document.createElement('h2');planTitle.textContent='计划点位（'+sites.length+'）';plan.appendChild(planTitle);
        var map=document.createElement('div');map.id='siteMap';map.className='task-map';plan.appendChild(map);
        var siteList=document.createElement('div');siteList.className='task-site-list';var typeNames={TAKEOFF:'起飞点',TRANSECT_LINE:'样线',SAMPLE_POINT:'采样点',POINT:'点位'};sites.forEach(function(site){
            var item=document.createElement('div');item.className='task-site-item';
            var main=document.createElement('div');main.className='task-site-main';
            var head=document.createElement('div');head.className='task-site-head';
            var nameEl=document.createElement('strong');nameEl.textContent=(site.surveyOrder||site.siteId)+'. '+(site.name||'点位');head.appendChild(nameEl);
            var badge=document.createElement('span');badge.className='task-site-badge';badge.textContent=typeNames[site.siteType]||site.siteType||'点位';head.appendChild(badge);
            var meta=document.createElement('p');meta.className='task-site-meta';meta.textContent=(site.lat==null||site.lng==null?'样线资料 · 无单点坐标':'坐标 '+Number(site.lng).toFixed(6)+', '+Number(site.lat).toFixed(6))+' · 半径 '+site.radiusM+'m · '+site.minPhoto+' 张照片 · '+(site.required===1?'必到':'选到');
            main.appendChild(head);main.appendChild(meta);item.appendChild(main);
            if(canManage&&task.status==='DRAFT'){var ops=document.createElement('div');ops.className='task-site-ops';var edit=document.createElement('button');edit.type='button';edit.className='btn-app secondary';edit.textContent='编辑';edit.addEventListener('click',function(){editSite(site);});ops.appendChild(edit);var del=document.createElement('button');del.type='button';del.className='btn-app secondary';del.textContent='删除';del.addEventListener('click',function(){deleteSite(site);});ops.appendChild(del);item.appendChild(ops);}
            siteList.appendChild(item);});
        if(!sites.length)siteList.innerHTML='<div class="empty-state">尚未设计计划点位</div>';
        plan.appendChild(siteList);
        if(canManage&&task.status==='DRAFT')plan.appendChild(siteForm());
        leftCol.appendChild(plan);
        if(canManage&&task.status==='DRAFT')leftCol.appendChild(editTaskForm());
        var result=document.createElement('section');result.className='task-card';var resultTitle=document.createElement('h2');resultTitle.textContent='现场观察（'+observations.length+'）';result.appendChild(resultTitle);
        var obsList=document.createElement('div');obsList.className='task-obs-list';
        observations.forEach(function(o){obsList.appendChild(observationItem(o));});if(!observations.length)obsList.innerHTML='<div class="empty-state">暂无现场观察</div>';result.appendChild(obsList);leftCol.appendChild(result);
        if(task.execMethod==='DRONE')leftCol.appendChild(renderFlights());
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&(isAdmin||task.executorId===currentUser))rightCol.appendChild(observationForm());
        if(window.lucide)window.lucide.createIcons();setTimeout(initMap,0);
        var balance=function(){
            var list=leftCol.querySelector('.task-obs-list');if(!list)return;
            list.style.maxHeight='';
            if(window.innerWidth<=1080)return;
            var diff=rightCol.offsetHeight-leftCol.offsetHeight;
            if(diff<=0)return;
            var target=Math.min(list.clientHeight+diff,list.scrollHeight);
            if(target>list.clientHeight)list.style.maxHeight=target+'px';
        };
        window.__taskBalance=balance;setTimeout(balance,220);
    }
    function addFact(grid,label,value){var fact=document.createElement('div');fact.className='fact';var l=document.createElement('label');l.textContent=label;var v=document.createElement('div');v.textContent=value||'未填写';fact.appendChild(l);fact.appendChild(v);grid.appendChild(fact);}
    function observationItem(o){
        var item=document.createElement('article');item.className='candidate';
        var strong=document.createElement('strong');strong.textContent=o.speciesName||o.tentativeName||'待鉴定';
        var meta=document.createElement('div');meta.className='text-muted';
        var parts=[Senzhi.dateText(o.obsDate||o.createdAt)];
        if(o.quantity)parts.push('数量 '+o.quantity);
        if(o.habitat)parts.push(o.habitat);
        if(o.behavior)parts.push(o.behavior);
        meta.textContent=parts.join(' · ');
        var subParts=[];
        if(o.lng!=null&&o.lat!=null)subParts.push('坐标 '+Number(o.lng).toFixed(5)+', '+Number(o.lat).toFixed(5));
        subParts.push((o.locSource==='MAP')?'地图取点':(o.locSource==='GPS'?'GPS':'手工'));
        if(o.locPrecision)subParts.push('精度 '+o.locPrecision+'m');
        if(o.fixStatus===1||o.fixStatus===2||o.fixStatus===3)subParts.push(fixNames[o.fixStatus]);
        var sub=document.createElement('div');sub.className='obs-sub';sub.textContent=subParts.join(' · ');
        item.appendChild(strong);item.appendChild(meta);item.appendChild(sub);
        if(o.manualReason){var reason=document.createElement('p');reason.className='text-muted';reason.textContent='补位原因：'+o.manualReason+(o.rawLng!=null&&o.rawLat!=null?'（原始位置 '+o.rawLng+', '+o.rawLat+'）':'');item.appendChild(reason);}
        if(o.description){var desc=document.createElement('p');desc.textContent=o.description;item.appendChild(desc);}
        if(canWork&&o.observerId===currentUser){
            var bar=document.createElement('div');bar.className='heading-actions';
            var attachBtn=document.createElement('button');attachBtn.type='button';attachBtn.className='btn-app secondary';attachBtn.textContent='补传附件';
            attachBtn.addEventListener('click',function(){attachFiles(o.obsId,attachBtn);});
            bar.appendChild(attachBtn);item.appendChild(bar);
        }
        return item;
    }
    function pendingFixPanel(){
        var section=document.createElement('section');section.className='task-card';
        var title=document.createElement('h2');title.textContent='手工补位待审批';section.appendChild(title);
        var body=document.createElement('div');body.className='detail-facts';body.textContent='正在读取...';section.appendChild(body);
        setTimeout(function(){
            Senzhi.api('/api/observation/fix/pending').then(function(list){
                var mine=(list||[]).filter(function(o){return o.taskId===Number(taskId);});
                body.innerHTML='';
                if(!mine.length){body.textContent='当前没有待审批的补位申请。';return;}
                mine.forEach(function(o){
                    var item=document.createElement('article');item.className='candidate';
                    var strong=document.createElement('strong');strong.textContent=(o.speciesName||o.tentativeName||'待鉴定')+' · 观察 #'+o.obsId;
                    var meta=document.createElement('div');meta.className='text-muted';
                    meta.textContent='修正坐标 '+o.lng+', '+o.lat
                        +(o.rawLng!=null&&o.rawLat!=null?' · 原始坐标 '+o.rawLng+', '+o.rawLat:'')
                        +' · 来源 '+(o.locSource||'MANUAL')+(o.locPrecision?' · 精度 '+o.locPrecision+'m':'');
                    item.appendChild(strong);item.appendChild(meta);
                    if(o.manualReason){var r=document.createElement('p');r.textContent='补位原因：'+o.manualReason;item.appendChild(r);}
                    var bar=document.createElement('div');bar.className='heading-actions';
                    var ok=document.createElement('button');ok.type='button';ok.className='btn-app';ok.textContent='通过补位';
                    ok.addEventListener('click',function(){auditFix(o.obsId,2,'');});
                    var no=document.createElement('button');no.type='button';no.className='btn-app secondary';no.textContent='驳回补位';
                    no.addEventListener('click',function(){var reason=window.prompt('请填写驳回原因');if(reason===null)return;if(!reason.trim()){Senzhi.toast('驳回必须填写原因','error');return;}auditFix(o.obsId,3,reason.trim());});
                    bar.appendChild(ok);bar.appendChild(no);item.appendChild(bar);
                    body.appendChild(item);
                });
                if(window.lucide)window.lucide.createIcons();
            }).catch(function(e){body.textContent=e.message;});
        },0);
        return section;
    }
    function auditFix(obsId,status,reason){
        Senzhi.api('/api/observation/'+obsId+'/fix-audit',{method:'POST',data:{status:status,reason:reason||''}})
            .then(function(m){Senzhi.toast(status===2?'补位已通过':'补位已驳回');load();})
            .catch(function(e){Senzhi.toast(e.message,'error');});
    }

    function attachFiles(obsId,button){
        var picker=document.createElement('input');picker.type='file';picker.multiple=true;picker.accept='image/*,audio/*';
        picker.addEventListener('change',function(){
            var files=Array.prototype.slice.call(picker.files||[]);
            if(!files.length)return;
            button.disabled=true;button.textContent='上传中...';
            uploadAll(files).then(function(res){
                var ids=res.ids;
                if(!ids.length){button.disabled=false;button.textContent='补传附件';Senzhi.toast('没有上传成功的附件','error');return;}
                return Senzhi.api('/api/observation/'+obsId+'/attach',{method:'POST',data:{fileIds:ids.join(',')}}).then(function(r){
                    var failed=(r&&r.failedItems)?r.failedItems.length:0;
                    Senzhi.toast('补传成功 '+((r&&r.successCount)||0)+' 个'+(failed?'，失败 '+failed+' 个':''));
                    button.disabled=false;button.textContent='补传附件';load();
                });
            }).catch(function(e){button.disabled=false;button.textContent='补传附件';Senzhi.toast(e.message,'error');});
        });
        picker.click();
    }
    function action(label,endpoint,style,needReason){var b=document.createElement('button');b.type='button';b.className='btn-app '+style;b.textContent=label;b.addEventListener('click',function(){var reason='';if(needReason){reason=window.prompt('请填写具体原因（将保留在任务记录中）');if(reason===null)return;if(!reason.trim()){Senzhi.toast('必须填写具体原因','error');return;}}Senzhi.api('/api/task/'+taskId+'/'+endpoint,{method:'POST',data:reason?{reason:reason.trim()}:null}).then(function(){Senzhi.toast(label+'成功');load();}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function assignButton(){
        var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='分派任务';
        b.addEventListener('click',function(){
            Senzhi.api('/api/task/'+taskId+'/executors').then(function(list){
                list=list||[];if(!list.length){Senzhi.toast('本单位暂无纯作业人员（WORKER）账号','error');return;}
                var options=list.map(function(m){var name=m.realName||m.username||('用户#'+m.userId);return '<option value="'+m.userId+'">'+Senzhi.esc(name)+'（'+Senzhi.esc(m.username||('#'+m.userId))+'，ID '+m.userId+'）</option>';}).join('');
                var mask=document.createElement('div');mask.className='app-modal-mask show';
                mask.innerHTML='<form class="app-modal"><div class="app-modal-head"><h2>分派任务</h2><button type="button" class="assign-close" aria-label="关闭"><i data-lucide="x"></i></button></div><div class="app-modal-body"><div class="field"><label>执行人（仅纯作业人员）</label><select id="assignExecutor">'+options+'</select></div><div class="field"><label>负责人 ID（可空）</label><input id="assignLeader" type="number" min="1"/></div><div class="field"><label>分派说明（可空）</label><input id="assignNote" maxlength="500"/></div><div class="field-error" id="assignError"></div><button class="btn-app" type="submit">确认分派</button></div></form>';
                document.body.appendChild(mask);if(window.lucide)window.lucide.createIcons();
                function close(){mask.remove();}
                mask.querySelector('.assign-close').addEventListener('click',close);
                mask.addEventListener('click',function(e){if(e.target===mask)close();});
                mask.querySelector('form').addEventListener('submit',function(e){
                    e.preventDefault();
                    var data={executorId:Number(mask.querySelector('#assignExecutor').value),leaderId:mask.querySelector('#assignLeader').value?Number(mask.querySelector('#assignLeader').value):null,note:mask.querySelector('#assignNote').value.trim()};
                    Senzhi.api('/api/task/'+taskId+'/assign',{method:'POST',data:data}).then(function(){Senzhi.toast('分派成功');close();load();}).catch(function(e2){mask.querySelector('#assignError').textContent=e2.message;});
                });
            }).catch(function(e){Senzhi.toast(e.message,'error');});
        });
        return b;
    }
    function checkButton(){var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='验收检查';b.addEventListener('click',function(){Senzhi.api('/api/task/'+taskId+'/acceptance-check').then(function(r){var lines=[];lines.push(r.pass?'检查通过：必到点与照片数量均达标':'检查未通过');lines.push('必到点：'+(r.visitedPoints||0)+'/'+(r.requiredPoints||0)+'，已批准例外：'+(r.approvedExceptions||0));(r.missingRequired||[]).forEach(function(x){lines.push('缺必到点：'+x);});(r.photoShortfalls||[]).forEach(function(x){lines.push('照片不足：'+x);});if(r.message)lines.push(r.message);window.alert(lines.join('\n'));}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function requirementsButton(){var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='执行要求';b.addEventListener('click',function(){Senzhi.api('/api/task/'+taskId+'/requirements').then(function(r){var t=r.task||{},s=r.snapshot,pts=r.points||[],typeNames={TAKEOFF:'起飞点',TRANSECT_LINE:'样线',SAMPLE_POINT:'采样点',POINT:'点位'},lines=[];lines.push('任务：'+(t.name||t.taskNo||'')+'　状态：'+(statusNames[t.status]||t.status||''));lines.push('计划版本：'+(s?'v'+s.planVersion:'尚未发布（无快照）'));if(s){lines.push('执行方式：'+(s.execMethod==='DRONE'?'无人机巡查':'地面走查'));lines.push('调查目标：'+(s.surveyGoal||'无'));lines.push('材料要求：'+(s.materialReq||'无'));}lines.push('计划点位：'+pts.length+' 个');pts.forEach(function(p){lines.push('· '+(p.surveyOrder||'')+' '+p.name+' ['+(typeNames[p.siteType]||p.siteType||'点位')+']'+(p.required===1?' 必到':' 选到')+'，半径 '+(p.radiusM==null?'-':p.radiusM)+' 米，最少照片 '+(p.minPhoto==null?'-':p.minPhoto)+' 张');});window.alert(lines.join('\n'));}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function collectionStatusButton(){var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='采集进度';b.addEventListener('click',function(){Senzhi.api('/api/task/'+taskId+'/collection-status').then(function(r){var lines=[];lines.push('计划版本：'+(r.planVersion?'v'+r.planVersion:'-')+'　必到点：'+(r.visitedPoints||0)+'/'+(r.requiredPoints||0)+' 已到');lines.push('已批准例外：'+(r.approvedExceptions||0)+' 个');(r.points||[]).forEach(function(p){var state=p.approvedException?'异常抵扣':p.observed?'已观察':(p.required?'未到点':'选到点未采');lines.push('· '+p.name+'：'+state+'，照片 '+p.photoCount+'/'+(p.minPhoto==null?'-':p.minPhoto)+(p.materialOk?'，材料齐全':'，材料不足'));});if((r.photoShortfalls||[]).length)lines.push('照片不足：'+r.photoShortfalls.join('、'));window.alert(lines.join('\n'));}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function deleteTaskButton(){var b=document.createElement('button');b.type='button';b.className='btn btn-sm btn-outline-danger';b.textContent='删除任务';b.addEventListener('click',function(){if(!confirm('确认删除任务“'+(task.name||task.taskNo)+'”？仅草稿或已取消且无现场成果的任务可删除。'))return;Senzhi.api('/api/task/'+taskId,{method:'DELETE'}).then(function(){Senzhi.toast('任务已删除');location.href=ctx+'/page/task/list';}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function renderExceptions(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='异常审批（'+exceptions.length+'）';section.appendChild(h);var typeNames={LOCATION_REPAIR:'手工补位',MISSED_POINT:'漏点说明',OTHER:'其他'};exceptions.forEach(function(ex){var item=document.createElement('article');item.className='candidate';var strong=document.createElement('strong');strong.textContent=(typeNames[ex.exceptionType]||ex.exceptionType)+' · '+(ex.status==='APPROVED'?'已批准':ex.status==='REJECTED'?'已驳回':'待审批')+' · '+ex.reason;item.appendChild(strong);var meta=document.createElement('div');meta.className='text-muted';meta.textContent='申请人 '+ex.executorId+' · '+Senzhi.dateText(ex.createdAt)+(ex.siteId?' · 点位 '+ex.siteId:'')+(ex.correctedLng!=null?' · 修正到 '+ex.correctedLng+', '+ex.correctedLat:'');var desc=document.createElement('p');desc.textContent=ex.approveReason||'';item.appendChild(meta);item.appendChild(desc);if(canManage&&ex.status==='PENDING'){var ok=document.createElement('button');ok.type='button';ok.className='btn-app';ok.textContent='批准';ok.addEventListener('click',function(){approveException(ex.exceptionId,true);});item.appendChild(ok);var no=document.createElement('button');no.type='button';no.className='btn-app secondary';no.textContent='驳回';no.style.marginLeft='8px';no.addEventListener('click',function(){approveException(ex.exceptionId,false);});item.appendChild(no);}section.appendChild(item);});if(!exceptions.length)section.innerHTML+='<div class="empty-state">暂无异常申请</div>';if((task.status==='IN_PROGRESS'||task.status==='NEED_FIX')&&isTaskExecutor())section.appendChild(exceptionForm());return section;}
    function exceptionForm(){var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';var siteOptions=sites.filter(function(s){return s.siteType!=='TRANSECT_LINE';}).map(function(s){return '<option value="'+s.siteId+'">'+Senzhi.esc(s.name)+'</option>';}).join('');form.innerHTML='<h2>申请手工补位 / 异常</h2><div class="row g-3"><div class="col-md-4"><div class="field"><label>关联点位</label><select id="exSite"><option value="">不关联</option>'+siteOptions+'</select></div></div><div class="col-md-4"><div class="field"><label>类型</label><select id="exType"><option value="LOCATION_REPAIR">手工补位</option><option value="MISSED_POINT">漏点说明</option><option value="OTHER">其他</option></select></div></div><div class="col-md-4"><div class="field"><label>修正经度（可空）</label><input id="exLng" type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>修正纬度（可空）</label><input id="exLat" type="number" min="-90" max="90" step="0.000001"/></div></div></div><div class="field"><label>补位原因</label><textarea id="exReason" required maxlength="500" placeholder="定位失败、精度不足或漏点的原因"></textarea></div><div class="field-error" id="exError"></div><button class="btn-app" type="submit"><i data-lucide="map-pin"></i>提交异常申请</button>';form.addEventListener('submit',function(e){e.preventDefault();var data={siteId:document.getElementById('exSite').value||null,exceptionType:document.getElementById('exType').value,reason:document.getElementById('exReason').value.trim(),correctedLng:document.getElementById('exLng').value||null,correctedLat:document.getElementById('exLat').value||null};Senzhi.api('/api/task/'+taskId+'/exception',{method:'POST',data:data}).then(function(){Senzhi.toast('异常申请已提交');load();}).catch(function(e2){document.getElementById('exError').textContent=e2.message;});});return form;}
    function approveException(id,approved){var reason=window.prompt(approved?'批准说明（可留空）':'驳回原因（必填）','');if(reason===null)return;if(!approved&&!reason.trim()){Senzhi.toast('驳回必须填写原因','error');return;}Senzhi.api('/api/task/'+taskId+'/exception/'+id+'/approve',{method:'POST',data:{approved:approved,reason:reason.trim()}}).then(function(){Senzhi.toast(approved?'已批准':'已驳回');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    function dtLocal(v){if(v==null)return '';if(Array.isArray(v)){function p(n){return (n<10?'0':'')+n;}return v[0]+'-'+p(v[1])+'-'+p(v[2])+'T'+p(v[3])+':'+p(v[4]);}return String(v).substring(0,16);}
    function editTaskForm(){
        var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';
        form.innerHTML='<h2>编辑任务（草稿）</h2><div class="row g-3"><div class="col-md-6"><div class="field"><label>任务名称</label><input id="editName" required maxlength="120"/></div></div><div class="col-md-3"><div class="field"><label>优先级</label><select id="editPriority"><option value="1">高</option><option value="2">中</option><option value="3">低</option></select></div></div><div class="col-md-3"><div class="field"><label>执行人（仅纯作业人员）</label><select id="editExecutor"><option value="">待分配</option></select></div></div><div class="col-md-4"><div class="field"><label>开始时间</label><input id="editStart" type="datetime-local"/></div></div><div class="col-md-4"><div class="field"><label>结束时间</label><input id="editEnd" type="datetime-local"/></div></div><div class="col-md-4"><div class="field"><label>分区（可空）</label><select id="editSubArea"><option value="">不分区</option></select></div></div></div><div class="field"><label>调查目标</label><textarea id="editGoal" maxlength="500"></textarea></div><div class="field"><label>材料要求</label><textarea id="editMaterial" maxlength="500"></textarea></div><div class="field-error" id="editError"></div><button class="btn-app" type="submit">保存修改</button>';
        var q=function(id){return form.querySelector('#'+id);};
        q('editName').value=task.name||'';q('editPriority').value=String(task.priority||2);
        q('editStart').value=dtLocal(task.startTime);q('editEnd').value=dtLocal(task.endTime);
        var exSel=q('editExecutor');
        Senzhi.api('/api/task/'+taskId+'/executors').then(function(list){
            (list||[]).forEach(function(m){var o=document.createElement('option');o.value=m.userId;o.textContent=(m.realName||m.username||('用户#'+m.userId))+'（'+(m.username||('#'+m.userId))+'）';exSel.appendChild(o);});
            if(task.executorId){var val=String(task.executorId);if(Array.prototype.some.call(exSel.options,function(o){return o.value===val;}))exSel.value=val;}
        }).catch(function(){});
        var subSel=q('editSubArea');Senzhi.api('/api/area/'+task.areaId+'/subareas').then(function(list){(list||[]).forEach(function(s){if(s.status===0)return;var o=document.createElement('option');o.value=s.subAreaId;o.textContent=s.name;subSel.appendChild(o);});subSel.value=task.subAreaId||'';}).catch(function(){});
        q('editGoal').value=task.surveyGoal||'';q('editMaterial').value=task.materialReq||'';
        form.addEventListener('submit',function(e){e.preventDefault();var data={name:q('editName').value.trim(),priority:Number(q('editPriority').value),executorId:q('editExecutor').value?Number(q('editExecutor').value):null,startTime:q('editStart').value||null,endTime:q('editEnd').value||null,subAreaId:q('editSubArea').value?Number(q('editSubArea').value):null,surveyGoal:q('editGoal').value.trim(),materialReq:q('editMaterial').value.trim()};Senzhi.api('/api/task/'+taskId,{method:'PUT',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('任务已更新');load();}).catch(function(e2){q('editError').textContent=e2.message;});});
        return form;
    }
    function renderAssignments(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='分派历史（'+assignments.length+'）';section.appendChild(h);assignments.forEach(function(a){var item=document.createElement('div');item.className='notice-box info';item.textContent='负责人 '+(a.leaderId||'—')+' · 执行人 '+a.executorId+' · 分派人 '+a.assignedBy+' · '+Senzhi.dateText(a.assignedAt)+' · '+a.status+(a.note?' · '+a.note:'');section.appendChild(item);});if(!assignments.length)section.innerHTML+='<div class="empty-state">暂无分派记录</div>';return section;}
    function renderAcceptances(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='验收历史（'+acceptances.length+'）';section.appendChild(h);acceptances.forEach(function(a){var item=document.createElement('div');item.className='notice-box info';item.textContent=(a.result==='PASS'?'通过':'退回')+' · 版本 '+(a.planVersion||'-')+' · 必到 '+(a.visitedPoints||0)+'/'+(a.requiredPoints||0)+' · 已批例外 '+(a.approvedExceptions||0)+' · 操作人 '+a.operatorId+' · '+Senzhi.dateText(a.createdAt)+(a.reason?' · '+a.reason:'');section.appendChild(item);});if(!acceptances.length)section.innerHTML+='<div class="empty-state">暂无验收记录</div>';return section;}
    function renderFlights(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='无人机架次（'+flights.length+'）';section.appendChild(h);flights.forEach(function(f){var item=document.createElement('div');item.className='notice-box info';var span=document.createElement('span');span.textContent=f.flightNo+' · 操作人 '+f.operatorId+' · '+Senzhi.dateText(f.startedAt)+' 至 '+Senzhi.dateText(f.endedAt)+(f.anomaly?' · 异常：'+f.anomaly:'')+(f.note?' · '+f.note:'');item.appendChild(span);if(['DRAFT','TO_ACCEPT','TO_START','IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&isTaskExecutor()){var edit=document.createElement('button');edit.type='button';edit.className='btn-app secondary';edit.textContent='编辑';edit.style.marginLeft='8px';edit.addEventListener('click',function(){editFlight(f);});item.appendChild(edit);var del=document.createElement('button');del.type='button';del.className='btn btn-sm btn-outline-danger';del.textContent='删除';del.style.marginLeft='8px';del.addEventListener('click',function(){deleteFlight(f);});item.appendChild(del);}section.appendChild(item);});if(!flights.length)section.innerHTML+='<div class="empty-state">暂无架次记录</div>';if(['DRAFT','TO_ACCEPT','TO_START','IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&isTaskExecutor())section.appendChild(flightForm());return section;}
    function flightForm(){var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';form.innerHTML='<h2>登记无人机架次</h2><div class="row g-3"><div class="col-md-4"><div class="field"><label>架次编号</label><input id="flightNo" required maxlength="32" placeholder="例如 F-001"/></div></div><div class="col-md-4"><div class="field"><label>操作人 ID（可空=本人）</label><input id="flightOperator" type="number" min="1"/></div></div><div class="col-md-4"><div class="field"><label>开始时间</label><input id="flightStart" type="datetime-local"/></div></div><div class="col-md-4"><div class="field"><label>结束时间</label><input id="flightEnd" type="datetime-local"/></div></div></div><div class="field"><label>备注</label><textarea id="flightNote" maxlength="1000"></textarea></div><div class="field"><label>异常情况</label><input id="flightAnomaly" maxlength="500"/></div><div class="field-error" id="flightError"></div><button class="btn-app" type="submit">保存架次</button>';var q=function(id){return form.querySelector('#'+id);};form.addEventListener('submit',function(e){e.preventDefault();var data={flightNo:q('flightNo').value.trim(),operatorId:q('flightOperator').value?Number(q('flightOperator').value):null,startedAt:q('flightStart').value||null,endedAt:q('flightEnd').value||null,note:q('flightNote').value.trim(),anomaly:q('flightAnomaly').value.trim()};Senzhi.api('/api/task/'+taskId+'/flight',{method:'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('架次已登记');load();}).catch(function(e2){q('flightError').textContent=e2.message;});});return form;}
    function editFlight(f){var flightNo=prompt('架次编号',f.flightNo);if(flightNo===null)return;var operator=prompt('操作人 ID',f.operatorId||'');if(operator===null)return;var start=prompt('开始时间（YYYY-MM-DDTHH:mm）',dtLocal(f.startedAt));if(start===null)return;var end=prompt('结束时间（YYYY-MM-DDTHH:mm）',dtLocal(f.endedAt));if(end===null)return;var note=prompt('备注',f.note||'');if(note===null)return;var anomaly=prompt('异常情况',f.anomaly||'');if(anomaly===null)return;var data={flightNo:flightNo.trim(),operatorId:operator?Number(operator):null,startedAt:start||null,endedAt:end||null,note:note.trim(),anomaly:anomaly.trim()};Senzhi.api('/api/task/'+taskId+'/flight/'+f.flightId,{method:'PUT',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('架次已更新');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    function deleteFlight(f){if(!confirm('确认删除架次“'+f.flightNo+'”？'))return;Senzhi.api('/api/task/'+taskId+'/flight/'+f.flightId,{method:'DELETE'}).then(function(){Senzhi.toast('架次已删除');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    function siteForm(){
        var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';
        var typeField=task.execMethod==='DRONE'?'<div class="col-md-4"><div class="field"><label>点位类型</label><select id="siteType"><option value="SAMPLE_POINT">采样点</option><option value="TAKEOFF">起飞点</option><option value="TRANSECT_LINE">样线（起点）</option></select></div></div>':'';
        form.innerHTML='<h2>新增计划点位</h2>'+(task.execMethod==='DRONE'?'<div class="notice-box info">无人机任务至少需要 1 个起飞点（TAKEOFF）和 1 条样线（TRANSECT_LINE），发布时会校验。</div>':'')+'<div class="row g-3">'+typeField+'<div class="col-md-4"><div class="field"><label>点位顺序</label><input id="siteOrder" required type="number" min="1" max="999" value="'+(sites.length+1)+'"/></div></div><div class="col-md-4"><div class="field"><label>点位名称</label><input id="siteName" required maxlength="80" placeholder="例如 A01 西入口"/></div></div><div class="col-md-4"><div class="field"><label>经度</label><input id="siteLng" required type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>纬度</label><input id="siteLat" required type="number" min="-90" max="90" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>到达半径（米）</label><input id="siteRadius" required type="number" min="30" max="300" value="30"/></div></div><div class="col-md-4"><div class="field"><label>最低照片数</label><input id="sitePhoto" required type="number" min="0" max="20" value="1"/></div></div><div class="col-md-4"><div class="form-check" style="margin-top:38px"><input class="form-check-input" id="siteRequired" type="checkbox" checked/><label class="form-check-label" for="siteRequired">必到点</label></div></div></div><div class="field"><label>现场说明</label><textarea id="siteNote" maxlength="1000" placeholder="路线、标记物、采集要求"></textarea></div><div class="notice-box info">可在上方地图点击取点，或拖动“新点位”标记；输入坐标也会同步地图。</div><div class="field-error" id="siteError"></div><button class="btn-app" type="submit"><i data-lucide="map-pin-plus"></i>保存点位</button>';
        form.addEventListener('submit',function(e){e.preventDefault();var data={name:document.getElementById('siteName').value.trim(),lng:Number(document.getElementById('siteLng').value),lat:Number(document.getElementById('siteLat').value),radiusM:Number(document.getElementById('siteRadius').value),minPhoto:Number(document.getElementById('sitePhoto').value),required:document.getElementById('siteRequired').checked?1:0,surveyOrder:Number(document.getElementById('siteOrder').value),note:document.getElementById('siteNote').value.trim(),siteType:(document.getElementById('siteType')?document.getElementById('siteType').value:'POINT')};
            Senzhi.api('/api/task/'+taskId+'/site',{method:'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('点位已保存');load();}).catch(function(e2){document.getElementById('siteError').textContent=e2.message;});});return form;
    }
    function editSite(site){
        var name=prompt('点位名称',site.name);if(name===null)return;
        var lng=site.lng,lat=site.lat;
        if(lng!=null||lat!=null){lng=prompt('经度',lng);if(lng===null)return;lat=prompt('纬度',lat);if(lat===null)return;}
        var radius=prompt('到达半径（30-300 米）',site.radiusM);if(radius===null)return;
        var minPhoto=prompt('最低照片数（0-20 张）',site.minPhoto);if(minPhoto===null)return;
        var order=prompt('点位顺序（1-999）',site.surveyOrder);if(order===null)return;
        var required=confirm('设为必到点？确定=必到，取消=选到');
        var note=prompt('现场说明',site.note||'');if(note===null)return;
        var siteType=site.siteType||'POINT';
        if(task.execMethod==='DRONE'){var type=prompt('点位类型：SAMPLE_POINT / TAKEOFF / TRANSECT_LINE',siteType);if(type===null)return;siteType=type.trim();}
        var data={name:name.trim(),lng:lng==null?null:Number(lng),lat:lat==null?null:Number(lat),radiusM:Number(radius),minPhoto:Number(minPhoto),required:required?1:0,surveyOrder:Number(order),note:note.trim(),siteType:siteType};
        Senzhi.api('/api/task/'+taskId+'/site/'+site.siteId,{method:'PUT',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('点位已更新');load();}).catch(function(e){Senzhi.toast(e.message,'error');});
    }
    function deleteSite(site){if(!confirm('确认删除点位“'+site.name+'”？'))return;Senzhi.api('/api/task/'+taskId+'/site/'+site.siteId,{method:'DELETE'}).then(function(){Senzhi.toast('点位已删除');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}

    /* ==================== 现场采集表单 ==================== */
    function observationForm(){
        var form=document.createElement('form');form.className='identify-form';form.id='obsForm';form.style.marginTop='0';
        var options=sites.filter(function(s){return s.lat!=null&&s.lng!=null&&s.siteType!=='TRANSECT_LINE';}).map(function(s){return '<option value="'+s.siteId+'">'+Senzhi.esc(s.name)+'（半径 '+s.radiusM+'m）</option>';}).join('');
        var today=new Date();var todayText=today.getFullYear()+'-'+('0'+(today.getMonth()+1)).slice(-2)+'-'+('0'+today.getDate()).slice(-2);
        form.innerHTML='<h2>现场采集</h2>'
            +'<div id="obsDraftBar" class="notice-box info" style="display:none"></div>'
            +'<div class="row g-3">'
            +'<div class="col-md-6"><div class="field"><label>关联计划点</label><select id="obsSite"><option value="">不关联具体点位</option>'+options+'</select></div></div>'
            +'<div class="col-md-6"><div class="field"><label>观察日期</label><input id="obsDate" type="date" value="'+todayText+'"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>数量</label><input id="obsQuantity" type="number" min="0" max="9999" placeholder="个体数量"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>暂定物种</label><input id="obsSpecies" maxlength="100" placeholder="不确定时填写描述，物种保持待鉴定"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>生境</label><input id="obsHabitat" maxlength="255" placeholder="例如 山地针阔混交林"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>行为</label><input id="obsBehavior" maxlength="500" placeholder="例如 觅食、鸣叫、停歇"/></div></div>'
            +'</div>'
            +'<div class="field-hint" style="margin-top:12px"><span id="gpsStatus">点“获取当前 GPS”，或直接填写经度纬度后手动取点。</span></div>'
            +'<div class="row g-3" style="margin-top:6px">'
            +'<div class="col-md-6"><div class="field"><label>经度</label><input id="obsLng" required type="number" min="-180" max="180" step="0.000001"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>纬度</label><input id="obsLat" required type="number" min="-90" max="90" step="0.000001"/></div></div>'
            +'</div>'
            +'<div class="heading-actions" style="margin-top:8px"><button class="btn-app secondary" id="obsGps" type="button"><i data-lucide="locate-fixed"></i>获取当前 GPS</button>'
            +'<button class="btn-app secondary" id="obsCheck" type="button"><i data-lucide="route"></i>核验到点距离</button></div>'
            +'<div class="field-hint" id="gpsDetail"></div>'
            +'<div class="field" id="obsManualBox" style="margin-top:12px"><label>补位说明</label><textarea id="obsManualReason" maxlength="500" placeholder="定位被拒、超时、精度不足或手机无信号时，说明补位依据，例如：按教学楼台阶参照物取点"></textarea><div class="field-hint">定位失败或精度超过 50 米时须填写，提交后进入补位待审批</div></div>'
            +'<div class="field" style="margin-top:15px"><label>现场附件（图片 / 音频）</label><input id="obsFiles" type="file" multiple accept="image/*,audio/*"/><div class="field-hint" id="obsFileStatus">可多选，提交后自动登记为物种样本并关联本条观察</div></div>'
            +'<input type="hidden" id="obsLocSource" value="MANUAL"/><input type="hidden" id="obsPrecision"/><input type="hidden" id="obsRawLng"/><input type="hidden" id="obsRawLat"/>'
            +'<div class="field-error" id="obsError"></div>'
            +'<div class="form-actions"><button class="btn-app" type="submit"><i data-lucide="save"></i>保存观察</button>'
            +'<button class="btn-app secondary" id="obsDraftClear" type="button"><i data-lucide="eraser"></i>清空草稿</button></div>';
        var siteSelect=form.querySelector('#obsSite');siteSelect.required=options.length>0;
        form.addEventListener('submit',submitObservation);
        setTimeout(function(){
            document.getElementById('obsGps').addEventListener('click',getGps);
            document.getElementById('obsCheck').addEventListener('click',checkDistance);
            document.getElementById('obsDraftClear').addEventListener('click',function(){clearDraft();Senzhi.toast('草稿已清空');});
            ['obsLng','obsLat'].forEach(function(id){document.getElementById(id).addEventListener('input',function(){
                document.getElementById('obsLocSource').value='MANUAL';
                document.getElementById('obsPrecision').value='';
                document.getElementById('obsRawLng').value='';
                document.getElementById('obsRawLat').value='';
                saveDraft();
            });});
            ['obsDate','obsQuantity','obsSpecies','obsHabitat','obsBehavior','obsManualReason','obsDescription','obsSite'].forEach(function(id){
                var el=document.getElementById(id);if(el)el.addEventListener('input',saveDraft);
                if(el)el.addEventListener('change',saveDraft);
            });
            document.getElementById('obsFiles').addEventListener('change',onFilesPicked);
            restoreDraft();
        },0);
        return form;
    }

    function obsField(id){var el=document.getElementById(id);return el?el.value:'';}
    function collectDraft(){
        return {siteId:obsField('obsSite'),obsDate:obsField('obsDate'),quantity:obsField('obsQuantity'),species:obsField('obsSpecies'),
            habitat:obsField('obsHabitat'),behavior:obsField('obsBehavior'),lng:obsField('obsLng'),lat:obsField('obsLat'),
            locSource:obsField('obsLocSource'),precision:obsField('obsPrecision'),rawLng:obsField('obsRawLng'),rawLat:obsField('obsRawLat'),
            manualReason:obsField('obsManualReason'),description:obsField('obsDescription'),savedAt:new Date().toISOString()};
    }
    function saveDraft(){
        if(!document.getElementById('obsForm'))return;
        try{sessionStorage.setItem(draftKey,JSON.stringify(collectDraft()));}catch(e){}
        var bar=document.getElementById('obsDraftBar');
        if(bar){bar.style.display='block';bar.textContent='草稿已保存于本机浏览器，刷新后仍可恢复。';}
    }
    function readDraft(){try{var t=sessionStorage.getItem(draftKey);return t?JSON.parse(t):null;}catch(e){return null;}}
    function clearDraft(){try{sessionStorage.removeItem(draftKey);}catch(e){}var bar=document.getElementById('obsDraftBar');if(bar)bar.style.display='none';}
    function restoreDraft(){
        var d=readDraft();if(!d||!document.getElementById('obsForm'))return;
        var bar=document.getElementById('obsDraftBar');bar.style.display='block';bar.textContent='检测到未提交的草稿（'+(d.savedAt||'').slice(0,19).replace('T',' ')+'），已自动恢复。';
        var map={siteId:'obsSite',obsDate:'obsDate',quantity:'obsQuantity',species:'obsSpecies',habitat:'obsHabitat',behavior:'obsBehavior',lng:'obsLng',lat:'obsLat',manualReason:'obsManualReason',description:'obsDescription',precision:'obsPrecision',rawLng:'obsRawLng',rawLat:'obsRawLat'};
        Object.keys(map).forEach(function(k){var el=document.getElementById(map[k]);if(el&&d[k]!=null&&d[k]!=='')el.value=d[k];});
        if(d.locSource)document.getElementById('obsLocSource').value=d.locSource;
        if(d.manualReason){var box=document.getElementById('obsManualBox');if(box)box.open=true;}
    }

    function getGps(){
        var status=document.getElementById('gpsStatus'),detail=document.getElementById('gpsDetail');
        if(!navigator.geolocation){status.textContent='当前环境不支持定位，请手工取点并填写补位原因';markManual('当前环境不支持定位');return;}
        status.textContent='正在请求定位...';
        navigator.geolocation.getCurrentPosition(function(p){
            document.getElementById('obsLng').value=p.coords.longitude.toFixed(6);
            document.getElementById('obsLat').value=p.coords.latitude.toFixed(6);
            document.getElementById('obsLocSource').value='GPS';
            document.getElementById('obsPrecision').value=(p.coords.accuracy==null?'':Number(p.coords.accuracy).toFixed(2));
            var acc=Math.round(p.coords.accuracy||0);
            status.textContent='定位成功，精度约 '+acc+' 米'+(acc>ACCURACY_LIMIT?'（超过 '+ACCURACY_LIMIT+' 米阈值，须补位）':'');
            if(acc>ACCURACY_LIMIT){markManual('GPS 精度 '+acc+' 米超过阈值');}
            checkDistance();saveDraft();
        },function(e){
            status.textContent='定位失败：'+e.message+'，已保留草稿，可手工取点';
            markManual('定位失败：'+e.message);saveDraft();
        },{enableHighAccuracy:true,timeout:10000,maximumAge:0});
    }
    function markManual(reasonText){
        document.getElementById('obsLocSource').value='MANUAL';
        var box=document.getElementById('obsManualBox');if(box)box.open=true;
        var el=document.getElementById('obsManualReason');
        if(el&&!el.value)el.value=reasonText;
        var detail=document.getElementById('gpsDetail');if(detail)detail.textContent='当前为手工补位，提交后进入补位待审批。';
    }
    function checkDistance(){
        var lng=Number(obsField('obsLng')),lat=Number(obsField('obsLat'));
        if(!isFinite(lng)||!isFinite(lat)||lng===0&&lat===0)return;
        Senzhi.api('/api/task/'+taskId+'/check-gps',{method:'POST',data:{lng:lng,lat:lat}}).then(function(r){
            var detail=document.getElementById('gpsDetail');if(!detail)return;
            if(!r.siteCount){detail.textContent='作业区内暂无计划点，服务端按作业区判定范围。';return;}
            detail.textContent='最近计划点：'+r.nearestSiteName+'，距离 '+r.nearestDistance+' 米（允许半径 '+r.nearestRadius+' 米），'
                +(r.inRange?'在范围内':'超出范围，请靠近计划点');
        }).catch(function(){});
    }

    /* 附件：逐个上传，失败项保留在列表里可重试 */
    var pendingFiles=[],uploadedIds=[];
    function onFilesPicked(){
        var input=document.getElementById('obsFiles');
        var files=Array.prototype.slice.call(input.files||[]);
        if(!files.length)return;
        pendingFiles=pendingFiles.concat(files);
        input.value='';
        uploadAll(pendingFiles).then(function(res){
            uploadedIds=uploadedIds.concat(res.ids);pendingFiles=res.failed;
            renderFileStatus();
            saveDraft();
            if(res.failed.length)Senzhi.toast('有 '+res.failed.length+' 个附件上传失败，可再次选择同一文件重试','error');
        });
    }
    function uploadAll(files){
        var ids=[],failed=[],status=document.getElementById('obsFileStatus');
        var i=0;
        function next(){
            if(i>=files.length)return Promise.resolve({ids:ids,failed:failed});
            var f=files[i++];
            if(status)status.textContent='正在上传 '+(i)+'/'+files.length+'：'+f.name;
            var fd=new FormData();fd.append('file',f);fd.append('bizType','OBSERVATION');
            return fetch(ctx+'/api/file/upload',{method:'POST',body:fd,headers:{'X-Requested-With':'XMLHttpRequest'}})
                .then(function(resp){return resp.json();})
                .then(function(r){
                    if(r&&r.code===0&&r.data!=null){ids.push(r.data);}
                    else{failed.push(f);}
                })
                .catch(function(){failed.push(f);})
                .then(next);
        }
        return next();
    }
    function renderFileStatus(){
        var status=document.getElementById('obsFileStatus');if(!status)return;
        status.textContent='已上传 '+(uploadedIds?uploadedIds.length:0)+' 个附件'
            +(pendingFiles.length?'，失败 '+pendingFiles.length+' 个（再次选择同名文件即可重试）':'');
    }

    function submitObservation(e){
        e.preventDefault();
        var err=document.getElementById('obsError');err.textContent='';
        var lng=obsField('obsLng'),lat=obsField('obsLat');
        if(!lng||!lat){err.textContent='请先获取定位或填写经纬度';return;}
        var locSource=obsField('obsLocSource')||'MANUAL';
        var precision=obsField('obsPrecision');
        if(locSource==='GPS'&&precision&&Number(precision)>ACCURACY_LIMIT){
            err.textContent='定位精度 '+precision+' 米超过 '+ACCURACY_LIMIT+' 米阈值，请改用地图取点并填写补位原因';return;
        }
        var manualReason=obsField('obsManualReason').trim();
        if((locSource==='MANUAL'||locSource==='MAP')&&manualReason.length<5){
            err.textContent='手工补位须说明原因（不少于 5 个字），例如参照物或地图取点依据';return;
        }
        var data={siteId:obsField('obsSite')||null,obsDate:obsField('obsDate'),quantity:obsField('obsQuantity')||null,
            tentativeName:obsField('obsSpecies').trim(),habitat:obsField('obsHabitat').trim(),behavior:obsField('obsBehavior').trim(),
            lng:lng,lat:lat,locSource:locSource,locPrecision:precision||null,
            rawLng:obsField('obsRawLng')||null,rawLat:obsField('obsRawLat')||null,manualReason:manualReason||null,
            taskVersion:task.planVersion||1,description:obsField('obsDescription').trim(),
            fileIds:(uploadedIds&&uploadedIds.length)?uploadedIds.join(','):null};
        Senzhi.api('/api/task/'+taskId+'/observe',{method:'POST',data:data}).then(function(){
            clearDraft();uploadedIds=[];pendingFiles=[];Senzhi.toast('观察已保存');load();
        }).catch(function(e2){err.textContent=e2.message;});
    }

    function initMap(){
        if(!window.L||!document.getElementById('siteMap'))return;
        if(siteMap){siteMap.remove();siteMap=null;}

        var validSites=sites.filter(function(s){
            return s.lat!=null&&s.lng!=null&&s.siteType!=='TRANSECT_LINE';
        });
        var wgsCenter=validSites.length
            ?[Number(validSites[0].lng),Number(validSites[0].lat)]
            :(area&&area.centerLng!=null&&area.centerLat!=null
                ?[Number(area.centerLng),Number(area.centerLat)]
                :[105,35]);
        var displayCenter=SENZHI_MAP.toDisplay(wgsCenter[0],wgsCenter[1]);

        siteMap=L.map('siteMap').setView(displayCenter,validSites.length||area?14:4);
        SENZHI_MAP.createTileLayer({
            onTileError:function(){
                if(window.Senzhi)Senzhi.toast('高德底图加载失败，点位仍可编辑','error');
            }
        }).addTo(siteMap);

        var bounds=[];
        validSites.forEach(function(s){
            var display=SENZHI_MAP.toDisplay(s.lng,s.lat);
            L.marker(display).addTo(siteMap)
                .bindPopup(String(s.name)+'<br/>半径 '+s.radiusM+'m');
            L.circle(display,{radius:s.radiusM||30,color:'#2f6f4e',weight:1,fillOpacity:0.15}).addTo(siteMap);
            bounds.push(display);
        });
        if(bounds.length)siteMap.fitBounds(bounds,{padding:[25,25]});

        if(canManage&&task.status==='DRAFT'){
            draftMarker=L.marker(displayCenter,{draggable:true}).addTo(siteMap).bindPopup('新点位');
            draftMarker.on('dragend',function(){
                var p=draftMarker.getLatLng();
                var wgs=SENZHI_MAP.fromDisplay(p.lat,p.lng);
                setSiteInputs(wgs[1],wgs[0]);
            });
            siteMap.on('click',function(e){
                draftMarker.setLatLng(e.latlng);
                var wgs=SENZHI_MAP.fromDisplay(e.latlng.lat,e.latlng.lng);
                setSiteInputs(wgs[1],wgs[0]);
            });
            ['siteLng','siteLat'].forEach(function(id){
                var input=document.getElementById(id);
                if(!input)return;
                input.addEventListener('change',function(){
                    var lat=Number(document.getElementById('siteLat').value);
                    var lng=Number(document.getElementById('siteLng').value);
                    if(isFinite(lat)&&isFinite(lng)){
                        var display=SENZHI_MAP.toDisplay(lng,lat);
                        draftMarker.setLatLng(display);
                        siteMap.setView(display);
                    }
                });
            });
        }

        setTimeout(function(){siteMap.invalidateSize();},50);
    }
    function setSiteInputs(lat,lng){var la=document.getElementById('siteLat'),ln=document.getElementById('siteLng');if(la)la.value=lat.toFixed(6);if(ln)ln.value=lng.toFixed(6);}
    function exportObservations(){fetch(ctx+'/api/task/export/observation',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded','X-Requested-With':'XMLHttpRequest'},body:'taskId='+taskId}).then(function(r){if(!r.ok)throw new Error('导出失败');return r.blob();}).then(function(blob){var url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download='任务-'+taskId+'-观察记录.csv';a.click();URL.revokeObjectURL(url);}).catch(function(e){Senzhi.toast(e.message,'error');});}
});
</script>
</body>
</html>
