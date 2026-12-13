<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：专家申请
    路由：GET /page/expert/apply（PageController.expertApply）
    数据：无服务端属性；申请状态由 /api/expert/my-profile 异步加载
    交互：上传证明材料 → /api/file/upload；提交申请 → POST /api/expert/apply
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>专家申请 - 森知平台</title></head>
<body><%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：标题 + 申请状态提示 + 申请表（同一行内，细节见下方脚本） --%>
<main id="mainContent" class="app-main page-shell narrow"><div class="page-heading"><div><span class="eyebrow">EXPERT CERTIFICATION</span><h1>专家申请</h1><p>申请由管理员审核；通过前不会获得专家权限，不能通过前端参数直接授权。</p></div></div><div id="applicationStatus"></div>
<form class="identify-form" id="applyForm"><div class="field"><label for="fieldDirection">专业方向</label><input id="fieldDirection" required maxlength="100" placeholder="例如 鸟类识别、植物分类、湿地生态"/></div><div class="field"><label for="bio">专业简介</label><textarea id="bio" maxlength="2000" placeholder="说明教育背景、研究或实践经历，以及可处理的问题范围"></textarea></div><div class="field"><label for="certFile">证明材料</label><input id="certFile" type="file" accept=".jpg,.jpeg,.png,.pdf,.doc,.docx"/><span class="field-hint">可上传图片、PDF 或 Word，最大 50MB；文件仅本人、专家和管理员按权限访问。</span></div><div class="field-error" id="applyError"></div><button class="btn-app" id="applyButton" type="submit"><i data-lucide="send"></i>提交审核</button></form></main>
<%-- 内联脚本：读取申请状态并禁用表单、上传证明、提交审核 --%>
<script>
document.addEventListener('DOMContentLoaded',function(){var ctx=window.APP_CONTEXT||'';var form=document.getElementById('applyForm');
function load(){Senzhi.api('/api/expert/my-profile').then(function(p){var box=document.getElementById('applicationStatus');box.innerHTML='';if(!p)return;var pending=p.auditStatus===0,approved=p.auditStatus===1;var note=document.createElement('div');note.className='notice-box '+(approved?'info':'');note.style.marginBottom='16px';note.textContent=(pending?'申请正在审核':approved?'申请已通过':'申请已驳回')+' · '+Senzhi.dateText(p.createdAt)+(p.auditComment?' · '+p.auditComment:'');box.appendChild(note);if(pending||approved){form.querySelectorAll('input,textarea,button').forEach(function(el){el.disabled=true;});}if(approved){var link=document.createElement('a');link.className='btn-app';link.href=ctx+'/page/expert/workbench';link.textContent='进入专家工作台';box.appendChild(link);}}).catch(function(e){Senzhi.toast(e.message,'error');});}
form.addEventListener('submit',function(e){e.preventDefault();var direction=document.getElementById('fieldDirection').value.trim(),bio=document.getElementById('bio').value.trim(),file=document.getElementById('certFile').files[0],error=document.getElementById('applyError'),button=document.getElementById('applyButton');if(!direction){error.textContent='请填写专业方向';return;}button.disabled=true;error.textContent='';var upload=file?uploadCert(file):Promise.resolve(null);upload.then(function(fileId){return Senzhi.api('/api/expert/apply',{method:'POST',data:{fieldDirection:direction,bio:bio,certFileId:fileId}});}).then(function(){Senzhi.toast('申请已提交');location.reload();}).catch(function(e2){error.textContent=e2.message;button.disabled=false;});});
function uploadCert(file){if(file.size<=0||file.size>50*1024*1024)return Promise.reject(new Error('证明文件不能超过 50MB'));var data=new FormData();data.append('file',file);data.append('bizType','EXPERT_CERT');return fetch(ctx+'/api/file/upload',{method:'POST',body:data,headers:{'X-Requested-With':'XMLHttpRequest'}}).then(function(r){return r.json();}).then(function(d){if(d.code!==0)throw new Error(d.msg||'上传失败');return d.data;});}
load();});
</script></body></html>
