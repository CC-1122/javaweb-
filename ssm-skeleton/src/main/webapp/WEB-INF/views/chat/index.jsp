<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%--
    页面：知道问答（可溯源智能问答会话）
    路由：GET /page/chat（PageController.chat）
    数据：无服务端属性；URL 参数 sessionId 可直达历史会话
    交互：/api/chat/session/** 管理会话与消息；回答可「继续请教专家」转交专家问答
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>知道问答 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<%-- 页面主体：会话侧栏 + 对话主区 --%>
<main id="mainContent" class="app-main page-shell page-chat">
    <div class="page-heading">
        <div><span class="eyebrow">TRACEABLE KNOWLEDGE ASSISTANT</span><h1>知道问答</h1><p>物种回答来自平台档案；操作指南与范围提示均明确标注为模板。</p></div>
        <div class="heading-actions"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/expert/question"><i data-lucide="badge-help"></i>专家问答</a></div>
    </div>
    <div class="chat-layout" id="chatLayout">
        <%-- 左侧会话列表：新建、搜索、多选批量删除、分页 --%>
        <aside class="chat-sidebar">
            <div class="chat-sidebar-head" style="display:flex;gap:7px"><button class="btn-app" id="newSession" type="button" style="flex:1"><i data-lucide="plus"></i>新建会话</button><button class="btn-app secondary d-md-none" id="closeSessions" type="button" aria-label="关闭会话列表"><i data-lucide="x"></i></button></div>
            <div class="chat-sidebar-filter" style="padding:0 10px 8px;display:flex;gap:6px">
                <input id="sessionKeyword" class="form-control form-control-sm" placeholder="搜索会话标题" style="flex:1;min-width:0" aria-label="会话关键词">
                <button id="sessionSearch" class="btn btn-sm btn-outline-secondary" type="button">查询</button>
            </div>
            <div class="chat-sidebar-tools" style="padding:0 10px 6px;display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                <label style="font-size:12px;display:flex;align-items:center;gap:4px;margin:0"><input type="checkbox" id="sessionSelectAll" aria-label="全选本页"/>全选本页</label>
                <span class="text-muted" style="font-size:12px">已选 <span id="sessionSelectedCount">0</span></span>
                <button id="sessionBatchDelete" class="btn btn-sm btn-outline-danger" type="button" disabled>批量删除</button>
            </div>
            <div class="session-list" id="sessionList"><div class="loading-state">正在读取历史会话...</div></div>
            <div class="session-pager" id="sessionPager" style="padding:8px 10px;display:flex;align-items:center;justify-content:space-between;gap:6px;font-size:12px">
                <span class="text-muted" id="sessionTotal">共 0 条</span>
                <span><button id="sessionPrev" class="btn btn-sm btn-outline-secondary" type="button">上一页</button>
                <button id="sessionNext" class="btn btn-sm btn-outline-secondary" type="button">下一页</button></span>
            </div>
        </aside>
        <%-- 右侧对话区：标题、消息流、输入框 --%>
        <section class="chat-main">
            <header class="chat-header"><button class="btn btn-sm btn-outline-secondary d-md-none" id="sessionToggle" type="button"><i data-lucide="panel-left"></i>会话</button><h1 id="chatTitle">新的自然知识探索</h1><small id="chatSubtitle">回答方式与引用来源会随消息保存</small></header>
            <div class="chat-messages" id="messages">
                <div class="chat-empty"><i data-lucide="messages-square"></i><h2>今天想了解什么？</h2><p class="text-muted">可以询问具体物种，或了解观察采集与平台操作。</p>
                    <div class="prompt-examples"><button data-question="银杏有哪些形态特征？">银杏有哪些形态特征？</button><button data-question="如何提交有效的野外观察记录？">如何提交有效的野外观察记录？</button><button data-question="如何上传音频进行知音辨识？">如何上传音频进行知音辨识？</button><button data-question="喜鹊一般生活在什么环境？">喜鹊一般生活在什么环境？</button></div>
                </div>
            </div>
            <form class="chat-composer" id="composer">
                <div class="composer-row"><textarea id="questionInput" maxlength="2000" rows="1" placeholder="输入自然知识或平台操作问题..." aria-label="问题内容"></textarea><button class="btn-app" id="sendButton" type="submit"><i data-lucide="send"></i><span class="d-none d-sm-inline">发送</span></button></div>
                <div class="composer-note">Enter 发送，Shift + Enter 换行。智能回答不能替代专家结论。</div>
            </form>
        </section>
    </div>
</main>
<%-- 弹层：把问题转交专家进一步解答 --%>
<div class="app-modal-mask" id="expertModal">
    <form class="app-modal" id="expertForm">
        <div class="app-modal-head"><h2>转交专家进一步解答</h2><button type="button" id="closeExpert" aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body"><input type="hidden" id="expertMessageId"/><p class="text-muted">原问题和对应智能回答会一并带入，原会话保持不变。新专家问题默认私密。</p><div class="field"><label for="expertBackground">补充观察背景</label><textarea id="expertBackground" maxlength="1500" placeholder="可补充时间、生境、媒体材料或希望专家重点判断的内容"></textarea></div><div class="field-error" id="expertError"></div><button class="btn-app" type="submit"><i data-lucide="send"></i>提交给专家</button></div>
    </form>
</div>
<%-- 内联脚本：会话增删查、发送消息、渲染回答与引用来源 --%>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', activeSession = null, sessions = [], sending = false;
    var messages = document.getElementById('messages');
    function emptyState() {
        activeSession = null; document.getElementById('chatTitle').textContent = '新的自然知识探索';
        messages.innerHTML = '<div class="chat-empty"><i data-lucide="messages-square"></i><h2>今天想了解什么？</h2><p class="text-muted">可以询问具体物种，或了解观察采集与平台操作。</p><div class="prompt-examples"><button data-question="银杏有哪些形态特征？">银杏有哪些形态特征？</button><button data-question="如何提交有效的野外观察记录？">如何提交有效的野外观察记录？</button><button data-question="如何上传音频进行知音辨识？">如何上传音频进行知音辨识？</button></div></div>';
        bindExamples(); if (window.lucide) window.lucide.createIcons();
    }
    var sessionPage = 1, sessionSize = 8, sessionTotal = 0, sessionPages = 0;
    var sessionKeyword = '', selectedSessions = {};
    function updateSessionTools() {
        var count = Object.keys(selectedSessions).length;
        document.getElementById('sessionSelectedCount').textContent = count;
        document.getElementById('sessionBatchDelete').disabled = count === 0;
        var boxes = document.querySelectorAll('#sessionList input.session-check');
        var checked = 0;
        boxes.forEach(function (b) { if (b.checked) checked++; });
        document.getElementById('sessionSelectAll').checked = boxes.length > 0 && checked === boxes.length;
    }
    function clearSelection(reason) {
        selectedSessions = {};
        document.getElementById('sessionSelectAll').checked = false;
        updateSessionTools();
        if (reason) Senzhi.toast(reason);
    }
    function loadSessions() {
        var q = new URLSearchParams({ pageNum: sessionPage, pageSize: sessionSize });
        if (sessionKeyword) q.set('keyword', sessionKeyword);
        return Senzhi.api('/api/chat/session/page?' + q.toString()).then(function (data) {
            sessions = (data && data.list) || [];
            sessionTotal = data ? data.total : 0;
            sessionPages = data ? data.pages : 0;
            renderSessions();
        });
    }
    function renderSessions() {
        var box = document.getElementById('sessionList'); box.innerHTML = '';
        document.getElementById('sessionTotal').textContent = '共 ' + sessionTotal + ' 条';
        document.getElementById('sessionPrev').disabled = sessionPage <= 1;
        document.getElementById('sessionNext').disabled = sessionPage >= sessionPages;
        if (!sessions.length) {
            box.innerHTML = '<div class="empty-state" style="padding:25px 10px">' + (sessionKeyword ? '没有匹配的会话' : '暂无历史会话') + '</div>';
            updateSessionTools();
            return;
        }
        sessions.forEach(function (session) {
            var row = document.createElement('div'); row.className = 'session-item' + (activeSession && activeSession.sessionId === session.sessionId ? ' active' : '');
            var check = document.createElement('input'); check.type = 'checkbox'; check.className = 'session-check';
            check.checked = !!selectedSessions[session.sessionId];
            check.setAttribute('aria-label', '选择会话 ' + (session.title || session.sessionId));
            check.addEventListener('change', function () {
                if (check.checked) selectedSessions[session.sessionId] = true; else delete selectedSessions[session.sessionId];
                updateSessionTools();
            });
            var open = document.createElement('button'); open.type = 'button'; open.className = 'session-open'; open.textContent = session.title || '新会话'; open.title = Senzhi.dateText(session.updatedAt);
            open.addEventListener('click', function () { selectSession(session.sessionId); document.getElementById('chatLayout').classList.remove('chat-sessions-open'); });
            var del = document.createElement('button'); del.type = 'button'; del.className = 'session-delete'; del.title = '删除会话'; del.innerHTML = '<i data-lucide="trash-2"></i>';
            del.addEventListener('click', function () { removeSession(session.sessionId); });
            row.appendChild(check); row.appendChild(open); row.appendChild(del); box.appendChild(row);
        });
        updateSessionTools();
        if (window.lucide) window.lucide.createIcons();
    }
    document.getElementById('sessionSearch').addEventListener('click', function () {
        sessionKeyword = document.getElementById('sessionKeyword').value.trim();
        sessionPage = 1; clearSelection('已按关键词重新查询，已清空选择'); loadSessions();
    });
    document.getElementById('sessionKeyword').addEventListener('keydown', function (e) {
        if (e.key === 'Enter') { e.preventDefault(); document.getElementById('sessionSearch').click(); }
    });
    document.getElementById('sessionSelectAll').addEventListener('change', function () {
        var checked = this.checked;
        document.querySelectorAll('#sessionList input.session-check').forEach(function (b) { b.checked = checked; });
        selectedSessions = {};
        if (checked) sessions.forEach(function (s) { selectedSessions[s.sessionId] = true; });
        updateSessionTools();
    });
    document.getElementById('sessionPrev').addEventListener('click', function () {
        if (sessionPage <= 1) return; sessionPage--; clearSelection('已切换页码，已清空选择'); loadSessions();
    });
    document.getElementById('sessionNext').addEventListener('click', function () {
        if (sessionPage >= sessionPages) return; sessionPage++; clearSelection('已切换页码，已清空选择'); loadSessions();
    });
    document.getElementById('sessionBatchDelete').addEventListener('click', function () {
        var ids = Object.keys(selectedSessions).map(Number);
        if (!ids.length) return;
        if (!confirm('将删除 ' + ids.length + ' 个会话及其全部消息（不影响已转交的专家问题）。确认继续？')) return;
        Senzhi.api('/api/chat/session/batch-delete', { method: 'POST', data: { ids: ids } }).then(function (res) {
            var failed = (res && res.failedItems) ? res.failedItems.length : 0;
            var activeRemoved = !!(activeSession && selectedSessions[activeSession.sessionId]);
            Senzhi.toast('成功删除 ' + (res ? res.successCount : 0) + ' 条' + (failed ? '，失败 ' + failed + ' 条' : ''));
            clearSelection(); sessionPage = 1; loadSessions();
            if (activeRemoved) emptyState();
        }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    });
    function newSession(question) {
        return Senzhi.api('/api/chat/session', { method:'POST', data:{ title:'新会话' } }).then(function (session) {
            activeSession = session; return loadSessions().then(function () {
                if (question) { messages.innerHTML = ''; return send(question); } else { messages.innerHTML = ''; document.getElementById('chatTitle').textContent = session.title; document.getElementById('questionInput').focus(); }
            });
        });
    }
    function selectSession(id) {
        Senzhi.api('/api/chat/session/' + id).then(function (data) {
            activeSession = data.session; document.getElementById('chatTitle').textContent = data.session.title;
            renderMessages(data.messages || []); renderSessions();
        }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function renderMessages(list) {
        messages.innerHTML = '';
        if (!list.length) { messages.innerHTML = '<div class="empty-state"><i data-lucide="message-circle"></i><h3>开始提问</h3><p>问题和回答会保存在当前会话</p></div>'; }
        list.forEach(addMessage); scrollBottom(); if (window.lucide) window.lucide.createIcons();
    }
    function addMessage(message) {
        var article = document.createElement('article'); article.className = 'message ' + (message.msgType === 'USER' ? 'user' : 'assistant');
        var role = document.createElement('div'); role.className = 'message-role'; role.textContent = message.msgType === 'USER' ? '我' : '森知知道';
        var bubble = document.createElement('div'); bubble.className = 'message-bubble'; bubble.textContent = message.content;
        article.appendChild(role); article.appendChild(bubble);
        if (message.msgType !== 'USER') {
            var modeText = message.answerMode === 'KB' ? '知识库匹配 · 模板组织回答'
                : message.answerMode === 'FALLBACK' ? '范围提示 · 非检索结论'
                : 'MOCK 模板回答 · 非模型检索结论';
            var source = document.createElement('div'); source.className = 'message-source'; source.textContent = modeText; article.appendChild(source);
            if (message.references && message.references.length) {
                var refs = document.createElement('div'); refs.className = 'message-references';
                message.references.forEach(function (ref) {
                    var href = null;
                    if (ref.refType === 'SPECIES') href = ctx + '/page/species/detail?speciesId=' + ref.refIdValue;
                    else if (ref.refType === 'KNOWLEDGE') href = ctx + '/page/knowledge/graph?entityId=' + ref.refIdValue;
                    if (!href) return;
                    var a = document.createElement('a'); a.href = href; a.innerHTML = '<i data-lucide="book-open"></i>'; a.appendChild(document.createTextNode(ref.note || '查看引用条目')); refs.appendChild(a);
                });
                if (refs.childElementCount) article.appendChild(refs);
            }
            var tools = document.createElement('div'); tools.className = 'message-tools';
            if (message.answerMode === 'FALLBACK') {
                var browse = document.createElement('a'); browse.className = 'btn-app secondary'; browse.href = ctx + '/page/species/list'; browse.textContent = '去图鉴检索';
                tools.appendChild(browse);
            }
            var expert = document.createElement('button'); expert.type = 'button'; expert.textContent = '继续请教专家';
            expert.addEventListener('click', function () { document.getElementById('expertMessageId').value = message.msgId; document.getElementById('expertError').textContent = ''; document.getElementById('expertModal').classList.add('show'); });
            tools.appendChild(expert); article.appendChild(tools);
        }
        messages.appendChild(article);
    }
    function send(content) {
        var question = (content == null ? document.getElementById('questionInput').value : content).trim();
        if (!question || sending) return;
        if (!activeSession) return newSession(question);
        sending = true; document.getElementById('sendButton').disabled = true;
        addMessage({ msgType:'USER', content:question });
        var waiting = document.createElement('div'); waiting.className = 'loading-state'; waiting.id = 'answerWaiting'; waiting.textContent = '正在查询平台知识库...'; messages.appendChild(waiting); scrollBottom();
        document.getElementById('questionInput').value = '';
        return Senzhi.api('/api/chat/session/' + activeSession.sessionId + '/message', { method:'POST', data:{ content:question } })
            .then(function () { return Senzhi.api('/api/chat/session/' + activeSession.sessionId); })
            .then(function (data) { activeSession = data.session; renderMessages(data.messages || []); renderSessions(); loadSessions(); })
            .catch(function (e) { Senzhi.toast(e.message, 'error'); var w = document.getElementById('answerWaiting'); if(w)w.textContent = e.message; })
            .finally(function () { sending = false; document.getElementById('sendButton').disabled = false; });
    }
    function removeSession(id) {
        if (!confirm('删除该会话及其全部消息？此操作不影响已经转交的专家问题。')) return;
        Senzhi.api('/api/chat/session/' + id, { method:'DELETE' }).then(function () {
            Senzhi.toast('会话已删除'); if (activeSession && activeSession.sessionId === id) emptyState(); return loadSessions();
        }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
    }
    function scrollBottom() { messages.scrollTop = messages.scrollHeight; }
    function bindExamples() { document.querySelectorAll('[data-question]').forEach(function (b) { b.addEventListener('click', function () { send(b.dataset.question); }); }); }
    document.getElementById('composer').addEventListener('submit', function (e) { e.preventDefault(); send(); });
    document.getElementById('questionInput').addEventListener('keydown', function (e) { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(); } });
    document.getElementById('newSession').addEventListener('click', function () { newSession(); });
    document.getElementById('sessionToggle').addEventListener('click', function () { document.getElementById('chatLayout').classList.toggle('chat-sessions-open'); });
    document.getElementById('closeSessions').addEventListener('click', function () { document.getElementById('chatLayout').classList.remove('chat-sessions-open'); });
    document.getElementById('closeExpert').addEventListener('click', function () { document.getElementById('expertModal').classList.remove('show'); });
    document.getElementById('expertForm').addEventListener('submit', function (e) {
        e.preventDefault();
        Senzhi.api('/api/chat/message/' + document.getElementById('expertMessageId').value + '/to-expert', { method:'POST', data:{ background:document.getElementById('expertBackground').value } })
            .then(function (q) { document.getElementById('expertModal').classList.remove('show'); Senzhi.toast('已转交专家'); location.href = ctx + '/page/expert/question/detail?questionId=' + q.qId; })
            .catch(function (e2) { document.getElementById('expertError').textContent = e2.message; });
    });
    bindExamples(); loadSessions().then(function () {
        var requested = Number(new URLSearchParams(location.search).get('sessionId'));
        if (requested) selectSession(requested);
    }).catch(function (e) { Senzhi.toast(e.message, 'error'); });
});
</script>
</body>
</html>
