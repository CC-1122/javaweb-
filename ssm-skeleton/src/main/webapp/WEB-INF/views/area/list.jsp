<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
    页面：作业区管理（含边界绘制与分区）
    路由：GET /page/area/list（PageController.areaList）
    数据：JSTL 用 session 角色标志位 _szOrgManager / _szAdmin 控制新建与批量停用
    交互：/api/area/list 加载作业区；地图绘制多边形/圆形边界保存；分区管理与批量停用
    说明：head 额外 include common/map-config.jspf 与 Leaflet
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><link rel="stylesheet" href="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.css"/><script src="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.js"></script><%@ include file="/WEB-INF/views/common/map-config.jspf" %><title>作业区 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题栏 + 筛选栏 + 作业区表格 + 分页 --%>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading"><div><span class="eyebrow">SPATIAL MANAGEMENT</span><h1>作业区</h1><p>边界与版本由数据库保存；仅显示当前账号所属单位或全域管理范围。</p></div><c:if test="${_szOrgManager or _szAdmin}"><button class="btn-app" id="newArea" type="button"><i data-lucide="map-pin-plus"></i>新建作业区</button></c:if></div>
    <div class="filter-bar"><input id="keyword" class="form-control" style="width:240px" placeholder="作业区名称"/><button class="btn-app" id="searchButton" type="button"><i data-lucide="search"></i>查询</button><c:if test="${_szOrgManager or _szAdmin}"><button class="btn btn-outline-danger" id="batchDeactivate" type="button" disabled><i data-lucide="archive"></i>批量停用</button><span>已选 <span id="selectedCount">0</span> 项</span></c:if></div>
    <section class="data-panel"><div class="table-responsive"><table class="table align-middle"><thead><tr><c:if test="${_szOrgManager or _szAdmin}"><th>选择</th></c:if><th>名称</th><th>单位</th><th>生境</th><th>中心坐标（WGS84）</th><th>边界 / 版本</th><th>操作</th></tr></thead><tbody id="areaBody"><tr><td colspan="7" class="loading-state">正在读取作业区...</td></tr></tbody></table></div></section><div id="pagination"></div>
</main>
<%-- 弹窗：新建 / 编辑作业区及边界（地图交互，仅管理者可见） --%>
<c:if test="${_szOrgManager or _szAdmin}">
<div class="app-modal-mask" id="areaModal"><form class="app-modal" id="areaForm" style="width:min(900px,100%)"><div class="app-modal-head"><h2 id="areaFormTitle">新建作业区</h2><button type="button" id="closeArea" aria-label="关闭"><i data-lucide="x"></i></button></div><div class="app-modal-body">
    <input type="hidden" id="editAreaId"/><div class="row g-3"><div class="col-md-6"><div class="field"><label>作业区名称</label><input id="areaName" required maxlength="120"/></div></div><div class="col-md-6"><div class="field"><label>所属单位</label><select id="areaOrg" required></select></div></div><div class="col-md-6"><div class="field"><label>生境</label><input id="areaHabitat" maxlength="120" placeholder="例如 山地针阔混交林"/></div></div><div class="col-md-6"><div class="field"><label>行政区划</label><input id="areaAdmin" maxlength="200" placeholder="省 / 市 / 区县，公开页面只展示模糊范围"/></div></div><div class="col-md-6"><div class="field"><label>中心经度</label><input id="centerLng" required type="number" min="-180" max="180" step="0.000001"/></div></div><div class="col-md-6"><div class="field"><label>中心纬度</label><input id="centerLat" required type="number" min="-90" max="90" step="0.000001"/></div></div><div class="col-md-6"><div class="field"><label>边界类型</label><select id="boundaryType"><option value="POLYGON">多边形</option><option value="RECT">闭合矩形</option><option value="CIRCLE">圆形</option></select></div></div><div class="col-md-6"><div class="field" id="radiusField" hidden><label>半径（米）</label><input id="radiusM" type="number" min="1" max="1000000" value="500"/></div></div></div>
    <div class="heading-actions" style="margin-bottom:10px"><button class="btn-app secondary" id="clearBoundary" type="button"><i data-lucide="eraser"></i>清除重绘</button><button class="btn-app secondary" id="centerFromBoundary" type="button"><i data-lucide="locate-fixed"></i>中心取边界均值</button><button class="btn-app secondary" id="gpsCenter" type="button"><i data-lucide="navigation"></i>GPS 定位</button></div>
    <div id="boundaryMap" style="height:390px;border-radius:8px"></div><span class="field-hint">多边形：点击地图依次添加顶点，保存时自动闭合；圆形：拖动中心标记并填写半径。中心坐标也可手工修改。</span>
    <div class="notice-box info" style="margin-top:10px"><i data-lucide="info"></i><span>服务端会校验坐标、闭合、有效面积和自交。保存边界会生成新版本，不覆盖历史任务计划。</span></div><div class="field-error" id="areaError"></div><button class="btn-app" type="submit"><i data-lucide="save"></i>保存作业区与边界</button>
</div></form></div>
</c:if>
<%-- 弹窗：作业区分区管理（列表 + 边界 JSON 编辑） --%>
<div class="app-modal-mask" id="subAreaModal">
    <form class="app-modal" id="subAreaForm" style="width:min(760px,100%)">
        <div class="app-modal-head">
            <h2 id="subAreaTitle">分区管理</h2>
            <button type="button" id="closeSubArea" aria-label="关闭"><i data-lucide="x"></i></button>
        </div>
        <div class="app-modal-body">
            <input type="hidden" id="subAreaAreaId"/>
            <input type="hidden" id="editSubAreaId"/>
            <div id="subAreaList" class="loading-state">正在读取分区...</div>
            <div class="row g-3">
                <div class="col-md-6"><div class="field"><label>分区名称</label><input id="subAreaName" maxlength="120" required/></div></div>
                <div class="col-md-6"><div class="field"><label>当前版本</label><input id="subAreaVersion" disabled/></div></div>
                <div class="col-12"><div class="field"><label>分区边界 JSON（WGS84）</label><textarea id="subAreaBoundary" rows="5" required placeholder='{"coordinates":[[116.3420,40.0100],[116.3460,40.0100],[116.3460,40.0140],[116.3420,40.0100]]}'></textarea></div></div>
            </div>
            <div class="field-error" id="subAreaError"></div>
            <div class="heading-actions">
                <button class="btn-app" type="submit"><i data-lucide="save"></i>保存分区</button>
                <button class="btn-app secondary" id="resetSubArea" type="button"><i data-lucide="rotate-ccw"></i>新建分区</button>
            </div>
        </div>
    </form>
</div>
<%-- 内联脚本：加载作业区、Leaflet 边界绘制、分区增改停用 --%>
<script>
document.addEventListener('DOMContentLoaded',function(){
    var ctx=window.APP_CONTEXT||'',page=1,pageSize=10,selected={},map=null,centerMarker=null,polygon=null,vertices=[],polyline=null,editing=false,currentSubAreaAreaId=null;
    var canManage=${_szOrgManager or _szAdmin ? 'true':'false'};
    function load(){selected={};updateSelected();Senzhi.api('/api/area/list?pageNum='+page+'&pageSize='+pageSize+'&keyword='+encodeURIComponent(document.getElementById('keyword').value.trim())).then(render).catch(function(e){document.getElementById('areaBody').innerHTML='<tr><td colspan="7" class="empty-state"></td></tr>';document.querySelector('#areaBody .empty-state').textContent=e.message;});}
    function render(data){var body=document.getElementById('areaBody');body.innerHTML='';if(!data.list||!data.list.length)body.innerHTML='<tr><td colspan="7"><div class="empty-state"><i data-lucide="map"></i><h3>暂无可访问的作业区</h3><p>单位管理者可新建测区</p></div></td></tr>';
        (data.list||[]).forEach(function(a){var tr=document.createElement('tr');if(canManage){var td=document.createElement('td'),check=document.createElement('input');check.type='checkbox';check.setAttribute('aria-label','选择 '+a.name);check.addEventListener('change',function(){if(check.checked)selected[a.areaId]=true;else delete selected[a.areaId];updateSelected();});td.appendChild(check);tr.appendChild(td);}
            [a.name,'单位 #'+a.orgId,a.habitat||'-',Number(a.centerLng).toFixed(6)+', '+Number(a.centerLat).toFixed(6),(a.boundaryType||'-')+' / v'+(a.versionNo||1)].forEach(function(text){var td=document.createElement('td');td.textContent=text;tr.appendChild(td);});var actions=document.createElement('td');if(canManage){var edit=document.createElement('button');edit.className='btn btn-sm btn-outline-secondary';edit.type='button';edit.textContent='编辑边界';edit.addEventListener('click',function(){openEditor(a.areaId);});actions.appendChild(edit);var sub=document.createElement('button');sub.className='btn btn-sm btn-outline-primary';sub.type='button';sub.textContent='分区管理';sub.addEventListener('click',function(){openSubAreaManager(a.areaId,a.name);});actions.appendChild(sub);}var tasks=document.createElement('a');tasks.className='btn btn-sm btn-outline-secondary';tasks.href=ctx+'/page/task/list';tasks.textContent='相关任务';actions.appendChild(tasks);tr.appendChild(actions);body.appendChild(tr);});
        Senzhi.pagination('#pagination',data,function(p){page=p;load();},function(s){pageSize=s;page=1;load();});if(window.lucide)window.lucide.createIcons();}
    function updateSelected(){var count=Object.keys(selected).length;var el=document.getElementById('selectedCount');if(el)el.textContent=count;var button=document.getElementById('batchDeactivate');if(button)button.disabled=count===0;}
    document.getElementById('searchButton').addEventListener('click',function(){page=1;load();});document.getElementById('keyword').addEventListener('keydown',function(e){if(e.key==='Enter'){page=1;load();}});
    var batch=document.getElementById('batchDeactivate');if(batch)batch.addEventListener('click',function(){var ids=Object.keys(selected);if(!ids.length||!confirm('确认停用 '+ids.length+' 个作业区？历史任务和边界证据会保留。'))return;Promise.all(ids.map(function(id){return Senzhi.api('/api/area/'+id+'/deactivate',{method:'POST'}).then(function(){return true;}).catch(function(){return false;});})).then(function(results){Senzhi.toast('已停用 '+results.filter(Boolean).length+' 项，失败 '+results.filter(function(x){return !x;}).length+' 项');load();});});
    var newButton=document.getElementById('newArea');if(newButton){newButton.addEventListener('click',function(){openEditor(null);});document.getElementById('closeArea').addEventListener('click',closeEditor);document.getElementById('areaForm').addEventListener('submit',saveArea);document.getElementById('clearBoundary').addEventListener('click',function(){vertices=[];redraw();});document.getElementById('boundaryType').addEventListener('change',updateBoundaryMode);document.getElementById('centerFromBoundary').addEventListener('click',centerFromBoundary);document.getElementById('gpsCenter').addEventListener('click',gpsCenter);}
    if(canManage){
        document.getElementById('closeSubArea').addEventListener('click',closeSubAreaManager);
        document.getElementById('resetSubArea').addEventListener('click',resetSubAreaForm);
        document.getElementById('subAreaForm').addEventListener('submit',saveSubArea);
    }
    function loadOrgs(){return Senzhi.api('/api/org/list?pageNum=1&pageSize=100').then(function(data){var select=document.getElementById('areaOrg');select.innerHTML='';(data.list||[]).forEach(function(o){var option=document.createElement('option');option.value=o.orgId;option.textContent=o.name;select.appendChild(option);});});}
    function openEditor(id){editing=!!id;document.getElementById('areaForm').reset();document.getElementById('editAreaId').value=id||'';document.getElementById('areaFormTitle').textContent=editing?'编辑作业区与边界':'新建作业区';vertices=[];document.getElementById('areaError').textContent='';document.getElementById('areaModal').classList.add('show');loadOrgs().then(function(){return editing?Senzhi.api('/api/area/'+id):null;}).then(function(a){if(a){document.getElementById('areaName').value=a.name||'';document.getElementById('areaOrg').value=a.orgId;document.getElementById('areaOrg').disabled=true;document.getElementById('areaHabitat').value=a.habitat||'';document.getElementById('areaAdmin').value=a.adminDiv||'';document.getElementById('centerLng').value=a.centerLng;document.getElementById('centerLat').value=a.centerLat;document.getElementById('boundaryType').value=a.boundaryType||'POLYGON';}else document.getElementById('areaOrg').disabled=false;updateBoundaryMode();initMap(a);});}
    function closeEditor(){document.getElementById('areaModal').classList.remove('show');if(map){map.remove();map=null;}}
    function initMap(a){
        if(map){map.remove();map=null;}

        var wgsCenter=(a&&a.centerLng!=null&&a.centerLat!=null)
            ?[Number(a.centerLng),Number(a.centerLat)]
            :[116.3456,40.0123];
        var displayCenter=SENZHI_MAP.toDisplay(wgsCenter[0],wgsCenter[1]);

        map=L.map('boundaryMap').setView(displayCenter,13);
        SENZHI_MAP.createTileLayer({
            onTileError:function(){
                var el=document.getElementById('areaError');
                if(el)el.textContent='高德底图加载失败，请检查网络；边界仍可编辑';
            }
        }).addTo(map);

        centerMarker=L.marker(displayCenter,{draggable:true}).addTo(map).bindPopup('作业区中心');
        centerMarker.on('dragend',function(){
            var p=centerMarker.getLatLng();
            var wgs=SENZHI_MAP.fromDisplay(p.lat,p.lng);
            setCenter(wgs[1],wgs[0]);
        });

        ['centerLng','centerLat'].forEach(function(id){
            document.getElementById(id).addEventListener('change',syncCenter);
        });

        map.on('click',function(e){
            if(document.getElementById('boundaryType').value==='CIRCLE'){
                centerMarker.setLatLng(e.latlng);
                var wgs=SENZHI_MAP.fromDisplay(e.latlng.lat,e.latlng.lng);
                setCenter(wgs[1],wgs[0]);
            }else{
                var wgs=SENZHI_MAP.fromDisplay(e.latlng.lat,e.latlng.lng);
                vertices.push([wgs[0],wgs[1]]);
                redraw();
            }
        });

        if(a&&a.boundaryJson){
            try{
                var boundary=JSON.parse(a.boundaryJson);
                if(a.boundaryType==='CIRCLE'){
                    var circleWgs=boundary.center||wgsCenter;
                    var circleDisplay=SENZHI_MAP.toDisplay(circleWgs[0],circleWgs[1]);
                    document.getElementById('radiusM').value=boundary.radiusM||500;
                    centerMarker.setLatLng(circleDisplay);
                    L.circle(circleDisplay,{radius:boundary.radiusM||500}).addTo(map);
                }else{
                    vertices=boundary.coordinates||[];
                    if(vertices.length>1&&JSON.stringify(vertices[0])===JSON.stringify(vertices[vertices.length-1]))vertices.pop();
                    redraw();
                    if(vertices.length)map.fitBounds(vertices.map(function(p){
                        return SENZHI_MAP.toDisplay(p[0],p[1]);
                    }));
                }
            }catch(e){
                document.getElementById('areaError').textContent='原边界无法解析，请重新绘制';
            }
        }

        setTimeout(function(){map.invalidateSize();},50);
    }
    function setCenter(lat,lng){document.getElementById('centerLat').value=lat.toFixed(6);document.getElementById('centerLng').value=lng.toFixed(6);}
    function syncCenter(){
        var lat=Number(document.getElementById('centerLat').value),lng=Number(document.getElementById('centerLng').value);
        if(centerMarker&&isFinite(lat)&&isFinite(lng)){
            var display=SENZHI_MAP.toDisplay(lng,lat);
            centerMarker.setLatLng(display);
            map.setView(display);
        }
    }
    function redraw(){
        if(polyline)polyline.remove();
        if(polygon)polygon.remove();
        var latlngs=vertices.map(function(p){return SENZHI_MAP.toDisplay(p[0],p[1]);});
        if(vertices.length>2){
            polygon=L.polygon(latlngs,{color:'#27624b',weight:2,fillOpacity:.15}).addTo(map);
        }else if(vertices.length){
            polyline=L.polyline(latlngs,{color:'#27624b'}).addTo(map);
        }
        latlngs.forEach(function(p,i){
            L.circleMarker(p,{radius:5,color:'#c8932f'}).addTo(map).bindTooltip('顶点 '+(i+1));
        });
    }
    function updateBoundaryMode(){document.getElementById('radiusField').hidden=document.getElementById('boundaryType').value!=='CIRCLE';}
    function centerFromBoundary(){if(!vertices.length){Senzhi.toast('请先添加边界顶点','error');return;}var sum=vertices.reduce(function(acc,p){acc[0]+=p[0];acc[1]+=p[1];return acc;},[0,0]);setCenter(sum[1]/vertices.length,sum[0]/vertices.length);syncCenter();}
    function gpsCenter(){if(!navigator.geolocation){Senzhi.toast('当前环境不支持定位','error');return;}navigator.geolocation.getCurrentPosition(function(p){setCenter(p.coords.latitude,p.coords.longitude);syncCenter();Senzhi.toast('已获取 WGS84 位置');},function(e){Senzhi.toast(e.message,'error');},{enableHighAccuracy:true,timeout:10000});}
    function saveArea(e){e.preventDefault();var type=document.getElementById('boundaryType').value,boundary;if(type==='CIRCLE'){boundary={center:[Number(document.getElementById('centerLng').value),Number(document.getElementById('centerLat').value)],radiusM:Number(document.getElementById('radiusM').value)};}else{var points=vertices.slice();if(points.length<3){document.getElementById('areaError').textContent='多边形至少需要 3 个不同顶点';return;}points.push(points[0]);boundary={coordinates:points};}
        var data={name:document.getElementById('areaName').value.trim(),orgId:Number(document.getElementById('areaOrg').value),type:'调查测区',habitat:document.getElementById('areaHabitat').value.trim(),adminDiv:document.getElementById('areaAdmin').value.trim(),centerLng:Number(document.getElementById('centerLng').value),centerLat:Number(document.getElementById('centerLat').value),boundaryType:type,boundaryJson:JSON.stringify(boundary)};var id=document.getElementById('editAreaId').value;
        Senzhi.api('/api/area'+(id?'/'+id:''),{method:id?'PUT':'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast('作业区与边界已保存');closeEditor();load();}).catch(function(e2){document.getElementById('areaError').textContent=e2.message;});}
    function openSubAreaManager(areaId,areaName){
        currentSubAreaAreaId=areaId;
        document.getElementById('subAreaAreaId').value=areaId;
        document.getElementById('subAreaTitle').textContent='分区管理 · '+areaName;
        resetSubAreaForm();
        document.getElementById('subAreaModal').classList.add('show');
        loadSubAreas();
    }
    function closeSubAreaManager(){document.getElementById('subAreaModal').classList.remove('show');currentSubAreaAreaId=null;}
    function resetSubAreaForm(){
        document.getElementById('subAreaForm').reset();
        document.getElementById('editSubAreaId').value='';
        document.getElementById('subAreaVersion').value='新版本 1';
        document.getElementById('subAreaError').textContent='';
        document.getElementById('subAreaAreaId').value=currentSubAreaAreaId||'';
    }
    function loadSubAreas(){
        var box=document.getElementById('subAreaList');box.textContent='正在读取分区...';
        Senzhi.api('/api/area/'+currentSubAreaAreaId+'/subareas').then(function(data){
            box.innerHTML='';
            if(!data||!data.length){box.textContent='暂无分区，可在下方创建。';return;}
            var table=document.createElement('table');table.className='table align-middle';
            table.innerHTML='<thead><tr><th>分区</th><th>状态</th><th>版本</th><th>操作</th></tr></thead>';
            var body=document.createElement('tbody');
            data.forEach(function(s){
                var tr=document.createElement('tr');
                var name=document.createElement('td');name.textContent=s.name;tr.appendChild(name);
                var status=document.createElement('td');status.textContent=s.status===1?'启用':'停用';tr.appendChild(status);
                var version=document.createElement('td');version.textContent='v'+(s.versionNo||1);tr.appendChild(version);
                var ops=document.createElement('td');
                var edit=document.createElement('button');edit.type='button';edit.className='btn btn-sm btn-outline-secondary';edit.textContent='编辑';edit.addEventListener('click',function(){fillSubAreaForm(s);});ops.appendChild(edit);
                if(s.status===1){var off=document.createElement('button');off.type='button';off.className='btn btn-sm btn-outline-danger';off.textContent='停用';off.addEventListener('click',function(){deactivateSubArea(s.subAreaId);});ops.appendChild(off);}
                tr.appendChild(ops);body.appendChild(tr);
            });
            table.appendChild(body);box.appendChild(table);
        }).catch(function(e){box.textContent=e.message;});
    }
    function fillSubAreaForm(s){
        document.getElementById('editSubAreaId').value=s.subAreaId;
        document.getElementById('subAreaName').value=s.name||'';
        document.getElementById('subAreaBoundary').value=s.boundaryJson||'';
        document.getElementById('subAreaVersion').value='保存后 v'+((s.versionNo||1)+1);
        document.getElementById('subAreaError').textContent='';
    }
    function deactivateSubArea(id){
        if(!confirm('确认停用该分区？历史记录和观察关联会保留。'))return;
        Senzhi.api('/api/area/subarea/'+id+'/deactivate',{method:'POST'}).then(function(){Senzhi.toast('分区已停用');loadSubAreas();}).catch(function(e){Senzhi.toast(e.message,'error');});
    }
    function saveSubArea(e){
        e.preventDefault();
        var id=document.getElementById('editSubAreaId').value;
        var data={name:document.getElementById('subAreaName').value.trim(),boundaryJson:document.getElementById('subAreaBoundary').value.trim()};
        var path=id?'/api/area/subarea/'+id:'/api/area/'+currentSubAreaAreaId+'/subarea';
        Senzhi.api(path,{method:id?'PUT':'POST',headers:{'Content-Type':'application/json;charset=UTF-8'},body:JSON.stringify(data)}).then(function(){Senzhi.toast(id?'分区已更新':'分区已创建');resetSubAreaForm();loadSubAreas();}).catch(function(err){document.getElementById('subAreaError').textContent=err.message;});
    }
    load();
});
</script>

</body>
</html>
