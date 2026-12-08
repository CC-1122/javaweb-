<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><link rel="stylesheet" href="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.css"/><script src="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.js"></script><%@ include file="/WEB-INF/views/common/map-config.jspf" %><title>任务详情 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell">
    <a class="btn-app secondary" href="${pageContext.request.contextPath}/page/task/list" style="margin-bottom:18px"><i data-lucide="arrow-left"></i>返回任务列表</a>
    <div id="taskDetail"><div class="loading-state">正在读取任务、计划和成果...</div></div>
</main>
<script>
document.addEventListener('DOMContentLoaded',function(){
    var ctx=window.APP_CONTEXT||'',taskId=new URLSearchParams(location.search).get('taskId'),task=null,sites=[],observations=[],exceptions=[],assignments=[],area=null,siteMap=null,draftMarker=null;
    var currentUser=Number('${sessionScope.LOGIN_USER.userId}'||0),canManage=${_szOrgManager or _szAdmin ? 'true':'false'},canWork=${_szWorker or _szAdmin ? 'true':'false'},isAdmin=${_szAdmin ? 'true':'false'};
    var statusNames={DRAFT:'草稿',TO_ACCEPT:'待接收',TO_START:'待开始',IN_PROGRESS:'进行中',TO_ACCEPTANCE:'待验收',NEED_FIX:'需补正',COMPLETED:'已完成',CANCELLED:'已取消'};
    if(!taskId||!/^\d+$/.test(taskId)){showError('缺少有效的任务编号');return;}load();
    function load(){Senzhi.api('/api/task/'+taskId).then(function(t){task=t;return Promise.all([Senzhi.api('/api/task/'+taskId+'/sites'),Senzhi.api('/api/task/'+taskId+'/observations'),Senzhi.api('/api/area/'+task.areaId).catch(function(){return null;}),Senzhi.api('/api/task/'+taskId+'/exceptions').catch(function(){return [];}),Senzhi.api('/api/task/'+taskId+'/assignments').catch(function(){return [];})]);}).then(function(values){sites=values[0]||[];observations=values[1]||[];area=values[2];exceptions=values[3]||[];assignments=values[4]||[];render();}).catch(function(e){showError(e.message);});}
    function showError(message){var box=document.getElementById('taskDetail');box.innerHTML='<div class="empty-state"><i data-lucide="circle-alert"></i><h3>无法查看任务</h3><p></p></div>';box.querySelector('p').textContent=message;if(window.lucide)window.lucide.createIcons();}
    function render(){
        var box=document.getElementById('taskDetail');box.innerHTML='';
        var heading=document.createElement('div');heading.className='page-heading';var titleBox=document.createElement('div'),title=document.createElement('h1');title.textContent=task.name||task.taskNo;var sub=document.createElement('p');sub.textContent=task.taskNo+' · '+(task.execMethod==='DRONE'?'无人机巡查':'地面走查')+' · 计划版本 '+(task.planVersion||1);titleBox.appendChild(title);titleBox.appendChild(sub);var status=document.createElement('span');status.className='status-pill '+(task.status==='COMPLETED'?'':'pending');status.textContent=statusNames[task.status]||task.status;heading.appendChild(titleBox);heading.appendChild(status);box.appendChild(heading);
        var actions=document.createElement('div');actions.className='heading-actions';actions.style.marginBottom='18px';
        if(canManage&&task.status==='DRAFT')actions.appendChild(action('发布任务','publish',''));
        if(canManage&&(task.status==='DRAFT'||task.status==='TO_ACCEPT'))actions.appendChild(assignButton());
        if(canManage&&task.status==='TO_ACCEPTANCE')actions.appendChild(checkButton());
        if(task.status==='TO_ACCEPT'&&(canManage||canWork))actions.appendChild(action('接收任务','accept',''));
        if(task.status==='TO_START'&&(isAdmin||task.executorId===currentUser))actions.appendChild(action('开始执行','start',''));
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&(isAdmin||task.executorId===currentUser))actions.appendChild(action('提交验收','submit',''));
        if(canManage&&task.status==='TO_ACCEPTANCE'){actions.appendChild(action('验收通过','accept-result',''));actions.appendChild(action('退回补正','reject-result','',true));}
        if(canManage&&['COMPLETED','CANCELLED'].indexOf(task.status)<0)actions.appendChild(action('取消任务','cancel','secondary',true));
        if(canManage){var exportBtn=document.createElement('button');exportBtn.className='btn-app secondary';exportBtn.type='button';exportBtn.innerHTML='<i data-lucide="download"></i>导出观察 CSV';exportBtn.addEventListener('click',exportObservations);actions.appendChild(exportBtn);}
        box.appendChild(actions);
        var info=document.createElement('section');info.className='identify-form';var facts=document.createElement('div');facts.className='detail-facts';addFact(facts,'调查目标',task.surveyGoal);addFact(facts,'作业区',area?area.name:'作业区 #'+task.areaId);addFact(facts,'执行人 ID',task.executorId||'待分配');addFact(facts,'计划时间',Senzhi.dateText(task.startTime)+' 至 '+Senzhi.dateText(task.endTime));addFact(facts,'材料要求',task.materialReq);addFact(facts,'退回 / 取消原因',task.cancelReason);info.appendChild(facts);box.appendChild(info);
        if(canManage&&task.status==='DRAFT')box.appendChild(editTaskForm());
        var plan=document.createElement('section');plan.className='detail-section';var planTitle=document.createElement('h2');planTitle.textContent='计划点位（'+sites.length+'）';plan.appendChild(planTitle);
        var map=document.createElement('div');map.id='siteMap';map.style.height='340px';map.style.borderRadius='8px';map.style.marginBottom='16px';plan.appendChild(map);
        var siteList=document.createElement('div');siteList.className='detail-facts';sites.forEach(function(site){var item=document.createElement('div');item.className='notice-box info';var typeNames={TAKEOFF:'起飞点',TRANSECT_LINE:'样线',SAMPLE_POINT:'采样点',POINT:'点位'};item.textContent=(site.surveyOrder||site.siteId)+'. '+site.name+' ['+(typeNames[site.siteType]||site.siteType||'点位')+']'+(site.lat==null||site.lng==null?' · 样线资料（无单点坐标）':' · '+Number(site.lng).toFixed(6)+', '+Number(site.lat).toFixed(6)+' · 半径 '+site.radiusM+'m · 最少照片 '+site.minPhoto+' 张'+(site.required===1?' · 必到':' · 选到'));siteList.appendChild(item);});if(!sites.length)siteList.innerHTML='<div class="empty-state">尚未设计计划点位</div>';plan.appendChild(siteList);
        if(canManage&&task.status==='DRAFT')plan.appendChild(siteForm());box.appendChild(plan);
        box.appendChild(renderExceptions());
        box.appendChild(renderAssignments());
        var result=document.createElement('section');result.className='detail-section';var resultTitle=document.createElement('h2');resultTitle.textContent='现场观察（'+observations.length+'）';result.appendChild(resultTitle);
        observations.forEach(function(o){var item=document.createElement('article');item.className='candidate';var strong=document.createElement('strong');strong.textContent=o.speciesName||o.tentativeName||'待鉴定';var meta=document.createElement('div');meta.className='text-muted';meta.textContent=Senzhi.dateText(o.obsDate||o.createdAt)+' · '+o.lng+', '+o.lat+' · '+(o.locSource||'MANUAL')+(o.locPrecision?' · 精度 '+o.locPrecision+'m':'');var desc=document.createElement('p');desc.textContent=o.description||'无补充说明';item.appendChild(strong);item.appendChild(meta);item.appendChild(desc);result.appendChild(item);});if(!observations.length)result.innerHTML+='<div class="empty-state">暂无现场观察</div>';box.appendChild(result);
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&(isAdmin||task.executorId===currentUser))box.appendChild(observationForm());
        if(window.lucide)window.lucide.createIcons();setTimeout(initMap,0);
    }
    function addFact(grid,label,value){var fact=document.createElement('div');fact.className='fact';var l=document.createElement('label');l.textContent=label;var v=document.createElement('div');v.textContent=value||'未填写';fact.appendChild(l);fact.appendChild(v);grid.appendChild(fact);}
    function action(label,endpoint,style,needReason){var b=document.createElement('button');b.type='button';b.className='btn-app '+style;b.textContent=label;b.addEventListener('click',function(){var reason='';if(needReason){reason=window.prompt('请填写具体原因（将保留在任务记录中）');if(reason===null)return;if(!reason.trim()){Senzhi.toast('必须填写具体原因','error');return;}}Senzhi.api('/api/task/'+taskId+'/'+endpoint,{method:'POST',data:reason?{reason:reason.trim()}:null}).then(function(){Senzhi.toast(label+'成功');load();}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function assignButton(){var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='分派任务';b.addEventListener('click',function(){var executor=window.prompt('执行人用户ID（必须是本单位成员）');if(executor===null)return;if(!/^\d+$/.test(executor.trim())){Senzhi.toast('执行人ID应为数字','error');return;}var leader=window.prompt('负责人用户ID（可留空）');if(leader===null)return;var note=window.prompt('分派说明（可留空）');if(note===null)return;Senzhi.api('/api/task/'+taskId+'/assign',{method:'POST',data:{executorId:executor.trim(),leaderId:leader.trim()||null,note:note.trim()}}).then(function(){Senzhi.toast('分派成功');load();}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function checkButton(){var b=document.createElement('button');b.type='button';b.className='btn-app secondary';b.textContent='验收检查';b.addEventListener('click',function(){Senzhi.api('/api/task/'+taskId+'/acceptance-check').then(function(r){var lines=[];lines.push(r.pass?'检查通过：必到点与照片数量均达标':'检查未通过');lines.push('必到点：'+(r.visitedPoints||0)+'/'+(r.requiredPoints||0)+'，已批准例外：'+(r.approvedExceptions||0));(r.missingRequired||[]).forEach(function(x){lines.push('缺必到点：'+x);});(r.photoShortfalls||[]).forEach(function(x){lines.push('照片不足：'+x);});if(r.message)lines.push(r.message);window.alert(lines.join('\n'));}).catch(function(e){Senzhi.toast(e.message,'error');});});return b;}
    function renderExceptions(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='异常审批（'+exceptions.length+'）';section.appendChild(h);var typeNames={LOCATION_REPAIR:'手工补位',MISSED_POINT:'漏点说明',OTHER:'其他'};exceptions.forEach(function(ex){var item=document.createElement('article');item.className='candidate';var strong=document.createElement('strong');strong.textContent=(typeNames[ex.exceptionType]||ex.exceptionType)+' · '+(ex.status==='APPROVED'?'已批准':ex.status==='REJECTED'?'已驳回':'待审批')+' · '+ex.reason;item.appendChild(strong);var meta=document.createElement('div');meta.className='text-muted';meta.textContent='申请人 '+ex.executorId+' · '+Senzhi.dateText(ex.createdAt)+(ex.siteId?' · 点位 '+ex.siteId:'')+(ex.correctedLng!=null?' · 修正到 '+ex.correctedLng+', '+ex.correctedLat:'');var desc=document.createElement('p');desc.textContent=ex.approveReason||'';item.appendChild(meta);item.appendChild(desc);if(canManage&&ex.status==='PENDING'){var ok=document.createElement('button');ok.type='button';ok.className='btn-app';ok.textContent='批准';ok.addEventListener('click',function(){approveException(ex.exceptionId,true);});item.appendChild(ok);var no=document.createElement('button');no.type='button';no.className='btn-app secondary';no.textContent='驳回';no.style.marginLeft='8px';no.addEventListener('click',function(){approveException(ex.exceptionId,false);});item.appendChild(no);}section.appendChild(item);});if(!exceptions.length)section.innerHTML+='<div class="empty-state">暂无异常申请</div>';if((task.status==='IN_PROGRESS'||task.status==='NEED_FIX')&&(isAdmin||task.executorId===currentUser))section.appendChild(exceptionForm());return section;}
    function exceptionForm(){var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';var siteOptions=sites.filter(function(s){return s.siteType!=='TRANSECT_LINE';}).map(function(s){return '<option value="'+s.siteId+'">'+Senzhi.esc(s.name)+'</option>';}).join('');form.innerHTML='<h2>申请手工补位 / 异常</h2><div class="row g-3"><div class="col-md-4"><div class="field"><label>关联点位</label><select id="exSite"><option value="">不关联</option>'+siteOptions+'</select></div></div><div class="col-md-4"><div class="field"><label>类型</label><select id="exType"><option value="LOCATION_REPAIR">手工补位</option><option value="MISSED_POINT">漏点说明</option><option value="OTHER">其他</option></select></div></div><div class="col-md-4"><div class="field"><label>修正经度（可空）</label><input id="exLng" type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>修正纬度（可空）</label><input id="exLat" type="number" min="-90" max="90" step="0.000001"/></div></div></div><div class="field"><label>补位原因</label><textarea id="exReason" required maxlength="500" placeholder="定位失败、精度不足或漏点的原因"></textarea></div><div class="field-error" id="exError"></div><button class="btn-app" type="submit"><i data-lucide="map-pin"></i>提交异常申请</button>';form.addEventListener('submit',function(e){e.preventDefault();var data={siteId:document.getElementById('exSite').value||null,exceptionType:document.getElementById('exType').value,reason:document.getElementById('exReason').value.trim(),correctedLng:document.getElementById('exLng').value||null,correctedLat:document.getElementById('exLat').value||null};Senzhi.api('/api/task/'+taskId+'/exception',{method:'POST',data:data}).then(function(){Senzhi.toast('异常申请已提交');load();}).catch(function(e2){document.getElementById('exError').textContent=e2.message;});});return form;}
    function approveException(id,approved){var reason=window.prompt(approved?'批准说明（可留空）':'驳回原因（必填）','');if(reason===null)return;if(!approved&&!reason.trim()){Senzhi.toast('驳回必须填写原因','error');return;}Senzhi.api('/api/task/'+taskId+'/exception/'+id+'/approve',{method:'POST',data:{approved:approved,reason:reason.trim()}}).then(function(){Senzhi.toast(approved?'已批准':'已驳回');load();}).catch(function(e){Senzhi.toast(e.message,'error');});}
    function dtLocal(v){if(v==null)return '';if(Array.isArray(v)){function p(n){return (n<10?'0':'')+n;}return v[0]+'-'+p(v[1])+'-'+p(v[2])+'T'+p(v[3])+':'+p(v[4]);}return String(v).substring(0,16);}
    function editTaskForm(){var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';form.innerHTML='<h2>编辑任务（草稿）</h2><div class="row g-3"><div class="col-md-6"><div class="field"><label>任务名称</label><input id="editName" required maxlength="120"/></div></div><div class="col-md-3"><div class="field"><label>优先级</label><select id="editPriority"><option value="1">高</option><option value="2">中</option><option value="3">低</option></select></div></div><div class="col-md-3"><div class="field"><label>执行人 ID（可空）</label><input id="editExecutor" type="number" min="1"/></div></div><div class="col-md-6"><div class="field"><label>开始时间</label><input id="editStart" type="datetime-local"/></div></div><div class="col-md-6"><div class="field"><label>结束时间</label><input id="editEnd" type="datetime-local"/></div></div></div><div class="field"><label>调查目标</label><textarea id="editGoal" maxlength="500"></textarea></div><div class="field"><label>材料要求</label><textarea id="editMaterial" maxlength="500"></textarea></div><div class="field-error" id="editError"></div><button class="btn-app" type="submit">保存修改</button>';var q=function(id){return form.querySelector('#'+id);};q('editName').value=task.name||'';q('editPriority').value=String(task.priority||2);q('editExecutor').value=task.executorId||'';q('editStart').value=dtLocal(task.startTime);q('editEnd').value=dtLocal(task.endTime);q('editGoal').value=task.surveyGoal||'';q('editMaterial').value=task.materialReq||'';form.addEventListener('submit',function(e){e.preventDefault();var data={name:q('editName').value.trim(),priority:Number(q('editPriority').value),executorId:q('editExecutor').value?Number(q('editExecutor').value):null,startTime:q('editStart').value||null,endTime:q('editEnd').value||null,surveyGoal:q('editGoal').value.trim(),materialReq:q('editMaterial').value.trim()};Senzhi.api('/api/task/'+taskId,{method:'PUT',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('任务已更新');load();}).catch(function(e2){q('editError').textContent=e2.message;});});return form;}
    function renderAssignments(){var section=document.createElement('section');section.className='detail-section';var h=document.createElement('h2');h.textContent='分派历史（'+assignments.length+'）';section.appendChild(h);assignments.forEach(function(a){var item=document.createElement('div');item.className='notice-box info';item.textContent='负责人 '+(a.leaderId||'—')+' · 执行人 '+a.executorId+' · 分派人 '+a.assignedBy+' · '+Senzhi.dateText(a.assignedAt)+' · '+a.status+(a.note?' · '+a.note:'');section.appendChild(item);});if(!assignments.length)section.innerHTML+='<div class="empty-state">暂无分派记录</div>';return section;}
    function siteForm(){
        var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';
        var typeField=task.execMethod==='DRONE'?'<div class="col-md-4"><div class="field"><label>点位类型</label><select id="siteType"><option value="SAMPLE_POINT">采样点</option><option value="TAKEOFF">起飞点</option><option value="TRANSECT_LINE">样线（起点）</option></select></div></div>':'';
        form.innerHTML='<h2>新增计划点位</h2>'+(task.execMethod==='DRONE'?'<div class="notice-box info">无人机任务至少需要 1 个起飞点（TAKEOFF）和 1 条样线（TRANSECT_LINE），发布时会校验。</div>':'')+'<div class="row g-3">'+typeField+'<div class="col-md-4"><div class="field"><label>点位名称</label><input id="siteName" required maxlength="80" placeholder="例如 A01 西入口"/></div></div><div class="col-md-4"><div class="field"><label>经度</label><input id="siteLng" required type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>纬度</label><input id="siteLat" required type="number" min="-90" max="90" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>到达半径（米）</label><input id="siteRadius" required type="number" min="30" max="300" value="30"/></div></div><div class="col-md-4"><div class="field"><label>最低照片数</label><input id="sitePhoto" required type="number" min="0" max="20" value="1"/></div></div><div class="col-md-4"><div class="form-check" style="margin-top:38px"><input class="form-check-input" id="siteRequired" type="checkbox" checked/><label class="form-check-label" for="siteRequired">必到点</label></div></div></div><div class="field"><label>现场说明</label><textarea id="siteNote" maxlength="1000" placeholder="路线、标记物、采集要求"></textarea></div><div class="notice-box info">可在上方地图点击取点，或拖动“新点位”标记；输入坐标也会同步地图。</div><div class="field-error" id="siteError"></div><button class="btn-app" type="submit"><i data-lucide="map-pin-plus"></i>保存点位</button>';
        form.addEventListener('submit',function(e){e.preventDefault();var data={name:document.getElementById('siteName').value.trim(),lng:Number(document.getElementById('siteLng').value),lat:Number(document.getElementById('siteLat').value),radiusM:Number(document.getElementById('siteRadius').value),minPhoto:Number(document.getElementById('sitePhoto').value),required:document.getElementById('siteRequired').checked?1:0,note:document.getElementById('siteNote').value.trim(),siteType:(document.getElementById('siteType')?document.getElementById('siteType').value:'POINT')};
            Senzhi.api('/api/task/'+taskId+'/site',{method:'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('点位已保存');load();}).catch(function(e2){document.getElementById('siteError').textContent=e2.message;});});return form;
    }
    function observationForm(){
        var form=document.createElement('form');form.className='identify-form';form.style.marginTop='20px';var options=sites.map(function(s){return '<option value="'+s.siteId+'">'+Senzhi.esc(s.name)+'</option>';}).join('');form.innerHTML='<h2>提交现场观察</h2><div class="row g-3"><div class="col-md-6"><div class="field"><label>关联计划点</label><select id="obsSite" '+(sites.length?'required':'')+'><option value="">不关联具体点位</option>'+options+'</select></div></div><div class="col-md-6"><div class="field"><label>暂定物种</label><input id="obsSpecies" maxlength="100" placeholder="不确定时填写描述，物种保持待鉴定"/></div></div><div class="col-md-6"><div class="field"><label>经度</label><input id="obsLng" required type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-6"><div class="field"><label>纬度</label><input id="obsLat" required type="number" min="-90" max="90" step="0.000001"/></div></div></div><input type="hidden" id="obsLocSource" value="MANUAL"/><input type="hidden" id="obsPrecision"/><button class="btn-app secondary" id="obsGps" type="button"><i data-lucide="locate-fixed"></i>获取当前 GPS</button><span class="field-hint" id="gpsStatus">提交时服务端还会核验作业区及点位到达半径</span><div class="field" style="margin-top:15px"><label>观察说明</label><textarea id="obsDescription" required maxlength="2000" placeholder="数量、生境、行为、形态特征和人工补位原因"></textarea></div><div class="field-error" id="obsError"></div><button class="btn-app" type="submit"><i data-lucide="save"></i>保存观察</button>';
        var siteSelect=form.querySelector('#obsSite');Array.prototype.slice.call(siteSelect.options).forEach(function(option){if(!option.value)return;var site=sites.find(function(s){return String(s.siteId)===option.value;});if(site&&(site.lat==null||site.lng==null||site.siteType==='TRANSECT_LINE'))option.remove();});siteSelect.required=siteSelect.options.length>1;
        form.addEventListener('submit',submitObservation);setTimeout(function(){document.getElementById('obsGps').addEventListener('click',getGps);['obsLng','obsLat'].forEach(function(id){document.getElementById(id).addEventListener('input',function(){document.getElementById('obsLocSource').value='MANUAL';document.getElementById('obsPrecision').value='';});});},0);return form;
    }
    function getGps(){var status=document.getElementById('gpsStatus');if(!navigator.geolocation){status.textContent='当前环境不支持定位，请手工输入并说明原因';return;}status.textContent='正在请求定位...';navigator.geolocation.getCurrentPosition(function(p){document.getElementById('obsLng').value=p.coords.longitude.toFixed(6);document.getElementById('obsLat').value=p.coords.latitude.toFixed(6);document.getElementById('obsLocSource').value='GPS';document.getElementById('obsPrecision').value=p.coords.accuracy||'';status.textContent='定位成功，精度约 '+Math.round(p.coords.accuracy||0)+' 米';},function(e){status.textContent='定位失败：'+e.message+'，可手工输入并说明原因';},{enableHighAccuracy:true,timeout:10000,maximumAge:0});}
    function submitObservation(e){e.preventDefault();var data={siteId:document.getElementById('obsSite').value||null,tentativeName:document.getElementById('obsSpecies').value.trim(),lng:document.getElementById('obsLng').value,lat:document.getElementById('obsLat').value,locSource:document.getElementById('obsLocSource').value,locPrecision:document.getElementById('obsPrecision').value,description:document.getElementById('obsDescription').value.trim()};Senzhi.api('/api/task/'+taskId+'/observe',{method:'POST',data:data}).then(function(){Senzhi.toast('观察已保存');load();}).catch(function(e2){document.getElementById('obsError').textContent=e2.message;});}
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
