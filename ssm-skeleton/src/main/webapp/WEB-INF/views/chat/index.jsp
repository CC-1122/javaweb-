<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"/><%@ include file="/WEB-INF/views/common/head.jspf" %><title>知道问答 - 森知平台</title></head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<main id="mainContent" class="app-main page-shell">
    <div class="page-heading">
        <div><span class="eyebrow">TRACEABLE KNOWLEDGE ASSISTANT</span><h1>知道问答</h1><p>物种回答来自平台档案；操作指南与范围提示均明确标注为模板。</p></div>
        <div class="heading-actions"><a class="btn-app secondary" href="${pageContext.request.contextPath}/page/expert/question"><i data-lucide="badge-help"></i>专家问答</a></div>
    </div>
    <div class="chat-layout" id="chatLayout">
        <aside class="chat-sidebar">
            <div class="chat-sidebar-head" style="display:flex;gap:7px"><button class="btn-app" id="newSession" type="button" style="flex:1"><i data-lucide="plus"></i>新建会话</button><button class="btn-app secondary d-md-none" id="closeSessions" type="button" aria-label="关闭会话列表"><i data-lucide="x"></i></button></div>
            <div class="session-list" id="sessionList"><div class="loading-state">正在读取历史会话...</div></div>
        </aside>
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
<div class="app-modal-mask" id="expertModal">
    <form class="app-modal" id="expertForm">
        <div class="app-modal-head"><h2>转交专家进一步解答</h2><button type="button" id="closeExpert" aria-label="关闭"><i data-lucide="x"></i></button></div>
        <div class="app-modal-body"><input type="hidden" id="expertMessageId"/><p class="text-muted">原问题和对应智能回答会一并带入，原会话保持不变。新专家问题默认私密。</p><div class="field"><label for="expertBackground">补充观察背景</label><textarea id="expertBackground" maxlength="1500" placeholder="可补充时间、生境、媒体材料或希望专家重点判断的内容"></textarea></div><div class="field-error" id="expertError"></div><button class="btn-app" type="submit"><i data-lucide="send"></i>提交给专家</button></div>
    </form>
</div>
<script>
document.addEventListener('DOMContentLoaded', function () {
    var ctx = window.APP_CONTEXT || '', activeSession = null, sessions = [], sending = false;
    var messages = document.getElementById('messages');
    function emptyState() {
        activeSession = null; document.getElementById('chatTitle').textContent = '新的自然知识探索';
        messages.innerHTML = '<div class="chat-empty"><i data-lucide="messages-square"></i><h2>今天想了解什么？</h2><p class="text-muted">可以询问具体物种，或了解观察采集与平台操作。</p><div class="prompt-examples"><button data-question="银杏有哪些形态特征？">银杏有哪些形态特征？</button><button data-question="如何提交有效的野外观察记录？">如何提交有效的野外观察记录？</button><button data-question="如何上传音频进行知音辨识？">如何上传音频进行知音辨识？</button></div></div>';
        bindExamples(); if (window.lucide) window.lucide.createIcons();
    }
    function loadSessions() {
        return Senzhi.api('/api/chat/session/my').then(function (data) { sessions = data || []; renderSessions(); });
    }
    function renderSessions() {
        var box = document.getElementById('sessionList'); box.innerHTML = '';
        if (!sessions.length) { box.innerHTML = '<div class="empty-state" style="padding:25px 10px">暂无历史会话</div>'; return; }
        sessions.forEach(function (session) {
            var row = document.createElement('div'); row.className = 'session-item' + (activeSession && activeSession.sessionId === session.sessionId ? ' active' : '');
            var open = document.createElement('button'); open.type = 'button'; open.className = 'session-open'; open.textContent = session.title || '新会话'; open.title = Senzhi.dateText(session.updatedAt);
            open.addEventListener('click', function () { selectSession(session.sessionId); document.getElementById('chatLayout').classList.remove('chat-sessions-open'); });
            var del = document.createElement('button'); del.type = 'button'; del.className = 'session-delete'; del.title = '删除会话'; del.innerHTML = '<i data-lucide="trash-2"></i>';
            del.addEventListener('click', function () { removeSession(session.sessionId); });
            row.appendChild(open); row.appendChild(del); box.appendChild(row);
        });
        if (window.lucide) window.lucide.createIcons();
    }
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
