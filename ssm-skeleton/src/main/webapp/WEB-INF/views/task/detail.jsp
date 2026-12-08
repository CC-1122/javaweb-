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
    var ctx=window.APP_CONTEXT||'',taskId=new URLSearchParams(location.search).get('taskId'),task=null,sites=[],observations=[],area=null,siteMap=null,draftMarker=null;
    var currentUser=Number('${sessionScope.LOGIN_USER.userId}'||0),canManage=${_szOrgManager or _szAdmin ? 'true':'false'},canWork=${_szWorker or _szAdmin ? 'true':'false'},isAdmin=${_szAdmin ? 'true':'false'};
    var statusNames={DRAFT:'草稿',TO_ACCEPT:'待接收',TO_START:'待开始',IN_PROGRESS:'进行中',TO_ACCEPTANCE:'待验收',NEED_FIX:'需补正',COMPLETED:'已完成',CANCELLED:'已取消'};
    var fixNames={0:'',1:'补位待审批',2:'补位已通过',3:'补位被驳回'};
    var ACCURACY_LIMIT=50;
    var draftKey='senzhiObsDraft:'+taskId+':'+currentUser;
    if(!taskId||!/^\d+$/.test(taskId)){showError('缺少有效的任务编号');return;}load();
    function load(){Senzhi.api('/api/task/'+taskId).then(function(t){task=t;return Promise.all([Senzhi.api('/api/task/'+taskId+'/sites'),Senzhi.api('/api/task/'+taskId+'/observations'),Senzhi.api('/api/area/'+task.areaId).catch(function(){return null;})]);}).then(function(values){sites=values[0]||[];observations=values[1]||[];area=values[2];render();}).catch(function(e){showError(e.message);});}
    function showError(message){var box=document.getElementById('taskDetail');box.innerHTML='<div class="empty-state"><i data-lucide="circle-alert"></i><h3>无法查看任务</h3><p></p></div>';box.querySelector('p').textContent=message;if(window.lucide)window.lucide.createIcons();}
    function render(){
        var box=document.getElementById('taskDetail');box.innerHTML='';
        var heading=document.createElement('div');heading.className='page-heading';var titleBox=document.createElement('div'),title=document.createElement('h1');title.textContent=task.name||task.taskNo;var sub=document.createElement('p');sub.textContent=task.taskNo+' · '+(task.execMethod==='DRONE'?'无人机巡查':'地面走查')+' · 计划版本 v'+(task.planVersion||1);titleBox.appendChild(title);titleBox.appendChild(sub);var status=document.createElement('span');status.className='status-pill '+(task.status==='COMPLETED'?'':'pending');status.textContent=statusNames[task.status]||task.status;heading.appendChild(titleBox);heading.appendChild(status);box.appendChild(heading);
        var actions=document.createElement('div');actions.className='heading-actions';actions.style.marginBottom='18px';
        if(canManage&&task.status==='DRAFT')actions.appendChild(action('发布任务','publish',''));
        if(task.status==='TO_ACCEPT'&&(canManage||canWork))actions.appendChild(action('接收任务','accept',''));
        if(task.status==='TO_START'&&(isAdmin||task.executorId===currentUser))actions.appendChild(action('开始执行','start',''));
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&(isAdmin||task.executorId===currentUser))actions.appendChild(action('提交验收','submit',''));
        if(canManage&&task.status==='TO_ACCEPTANCE'){actions.appendChild(action('验收通过','accept-result',''));actions.appendChild(action('退回补正','reject-result','',true));}
        if(canManage&&['COMPLETED','CANCELLED'].indexOf(task.status)<0)actions.appendChild(action('取消任务','cancel','secondary',true));
        if(canManage){var exportBtn=document.createElement('button');exportBtn.className='btn-app secondary';exportBtn.type='button';exportBtn.innerHTML='<i data-lucide="download"></i>导出观察 CSV';exportBtn.addEventListener('click',exportObservations);actions.appendChild(exportBtn);}
        box.appendChild(actions);
        var info=document.createElement('section');info.className='identify-form';var facts=document.createElement('div');facts.className='detail-facts';addFact(facts,'调查目标',task.surveyGoal);addFact(facts,'作业区',area?area.name:'作业区 #'+task.areaId);addFact(facts,'执行人 ID',task.executorId||'待分配');addFact(facts,'计划时间',Senzhi.dateText(task.startTime)+' 至 '+Senzhi.dateText(task.endTime));addFact(facts,'材料要求',task.materialReq);addFact(facts,'退回 / 取消原因',task.cancelReason);info.appendChild(facts);box.appendChild(info);
        var plan=document.createElement('section');plan.className='detail-section';var planTitle=document.createElement('h2');planTitle.textContent='计划点位（'+sites.length+'）';plan.appendChild(planTitle);
        var map=document.createElement('div');map.id='siteMap';map.style.height='340px';map.style.borderRadius='8px';map.style.marginBottom='16px';plan.appendChild(map);
        var siteList=document.createElement('div');siteList.className='detail-facts';sites.forEach(function(site){var item=document.createElement('div');item.className='notice-box info';item.textContent=(site.surveyOrder||site.siteId)+'. '+site.name+(site.lat==null||site.lng==null?' · 样线资料（无单点坐标）':' · '+Number(site.lng).toFixed(6)+', '+Number(site.lat).toFixed(6)+' · 半径 '+site.radiusM+'m · 最少照片 '+site.minPhoto+' 张'+(site.required===1?' · 必到':' · 选到'));siteList.appendChild(item);});if(!sites.length)siteList.innerHTML='<div class="empty-state">尚未设计计划点位</div>';plan.appendChild(siteList);
        if(canManage&&task.status==='DRAFT')plan.appendChild(siteForm());box.appendChild(plan);
        var result=document.createElement('section');result.className='detail-section';var resultTitle=document.createElement('h2');resultTitle.textContent='现场观察（'+observations.length+'）';result.appendChild(resultTitle);
        observations.forEach(function(o){result.appendChild(observationItem(o));});if(!observations.length)result.innerHTML+='<div class="empty-state">暂无现场观察</div>';box.appendChild(result);
        if(['IN_PROGRESS','NEED_FIX'].indexOf(task.status)>=0&&(isAdmin||task.executorId===currentUser))box.appendChild(observationForm());
        if(canManage)box.appendChild(pendingFixPanel());
        if(window.lucide)window.lucide.createIcons();setTimeout(initMap,0);
    }
    function addFact(grid,label,value){var fact=document.createElement('div');fact.className='fact';var l=document.createElement('label');l.textContent=label;var v=document.createElement('div');v.textContent=value||'未填写';fact.appendChild(l);fact.appendChild(v);grid.appendChild(fact);}
    function observationItem(o){
        var item=document.createElement('article');item.className='candidate';
        var strong=document.createElement('strong');strong.textContent=o.speciesName||o.tentativeName||'待鉴定';
        var meta=document.createElement('div');meta.className='text-muted';
        var parts=[Senzhi.dateText(o.obsDate||o.createdAt)];
        if(o.quantity)parts.push('数量 '+o.quantity);
        if(o.habitat)parts.push('生境 '+o.habitat);
        if(o.behavior)parts.push('行为 '+o.behavior);
        parts.push('坐标 '+o.lng+', '+o.lat);
        parts.push('来源 '+(o.locSource||'MANUAL'));
        if(o.locPrecision)parts.push('精度 '+o.locPrecision+'m');
        if(o.fixStatus===1||o.fixStatus===2||o.fixStatus===3)parts.push(fixNames[o.fixStatus]);
        meta.textContent=parts.join(' · ');
        item.appendChild(strong);item.appendChild(meta);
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
        var section=document.createElement('section');section.className='detail-section';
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
    function siteForm(){
        var form=document.createElement('form');form.className='identify-form';form.style.marginTop='16px';form.innerHTML='<h2>新增计划点位</h2><div class="row g-3"><div class="col-md-4"><div class="field"><label>点位名称</label><input id="siteName" required maxlength="80" placeholder="例如 A01 西入口"/></div></div><div class="col-md-4"><div class="field"><label>经度</label><input id="siteLng" required type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>纬度</label><input id="siteLat" required type="number" min="-90" max="90" step="0.000001"/></div></div><div class="col-md-4"><div class="field"><label>到达半径（米）</label><input id="siteRadius" required type="number" min="30" max="300" value="30"/></div></div><div class="col-md-4"><div class="field"><label>最低照片数</label><input id="sitePhoto" required type="number" min="0" max="20" value="1"/></div></div><div class="col-md-4"><div class="form-check" style="margin-top:38px"><input class="form-check-input" id="siteRequired" type="checkbox" checked/><label class="form-check-label" for="siteRequired">必到点</label></div></div></div><div class="field"><label>现场说明</label><textarea id="siteNote" maxlength="1000" placeholder="路线、标记物、采集要求"></textarea></div><div class="notice-box info">可在上方地图点击取点，或拖动“新点位”标记；输入坐标也会同步地图。</div><div class="field-error" id="siteError"></div><button class="btn-app" type="submit"><i data-lucide="map-pin-plus"></i>保存点位</button>';
        form.addEventListener('submit',function(e){e.preventDefault();var data={name:document.getElementById('siteName').value.trim(),lng:Number(document.getElementById('siteLng').value),lat:Number(document.getElementById('siteLat').value),radiusM:Number(document.getElementById('siteRadius').value),minPhoto:Number(document.getElementById('sitePhoto').value),required:document.getElementById('siteRequired').checked?1:0,note:document.getElementById('siteNote').value.trim(),siteType:'POINT'};
            Senzhi.api('/api/task/'+taskId+'/site',{method:'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('点位已保存');load();}).catch(function(e2){document.getElementById('siteError').textContent=e2.message;});});return form;
    }

    /* ==================== 现场采集表单 ==================== */
    function observationForm(){
        var form=document.createElement('form');form.className='identify-form';form.id='obsForm';form.style.marginTop='20px';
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
            +'<div class="notice-box info" style="margin-top:15px"><strong>定位</strong> <span id="gpsStatus">点“获取当前 GPS”，或直接填写坐标后手动取点。</span></div>'
            +'<div class="row g-3" style="margin-top:6px">'
            +'<div class="col-md-6"><div class="field"><label>经度</label><input id="obsLng" required type="number" min="-180" max="180" step="0.000001"/></div></div>'
            +'<div class="col-md-6"><div class="field"><label>纬度</label><input id="obsLat" required type="number" min="-90" max="90" step="0.000001"/></div></div>'
            +'</div>'
            +'<div class="heading-actions" style="margin-top:8px"><button class="btn-app secondary" id="obsGps" type="button"><i data-lucide="locate-fixed"></i>获取当前 GPS</button>'
            +'<button class="btn-app secondary" id="obsCheck" type="button"><i data-lucide="route"></i>核验到点距离</button></div>'
            +'<div class="field-hint" id="gpsDetail"></div>'
            +'<div class="field" style="margin-top:12px"><label>手工补位原因</label><textarea id="obsManualReason" maxlength="500" placeholder="定位被拒、超时、精度不足或手机无信号时，说明补位依据，例如：按教学楼台阶参照物取点"></textarea><div class="field-hint">定位失败或精度超过 50 米时须填写，提交后进入补位待审批</div></div>'
            +'<div class="field"><label>现场附件（图片 / 音频）</label><input id="obsFiles" type="file" multiple accept="image/*,audio/*"/><div class="field-hint" id="obsFileStatus">可多选，提交后自动登记为物种样本并关联本条观察</div></div>'
            +'<div class="field" style="margin-top:15px"><label>观察说明</label><textarea id="obsDescription" maxlength="2000" placeholder="形态特征、数量分布与补充说明"></textarea></div>'
            +'<input type="hidden" id="obsLocSource" value="MANUAL"/><input type="hidden" id="obsPrecision"/><input type="hidden" id="obsRawLng"/><input type="hidden" id="obsRawLat"/>'
            +'<div class="field-error" id="obsError"></div>'
            +'<button class="btn-app" type="submit"><i data-lucide="save"></i>保存观察</button>'
            +'<button class="btn-app secondary" id="obsDraftClear" type="button"><i data-lucide="eraser"></i>清空草稿</button>';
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
