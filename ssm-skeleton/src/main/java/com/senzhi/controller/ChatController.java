package com.senzhi.controller;

import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.ExpertQuestion;
import com.senzhi.service.ChatService;
import com.senzhi.service.ExpertService;
import com.senzhi.mapper.ChatMessageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 智慧问答控制器 —— 管理 AI 问答会话（ChatSession）与消息（ChatMessage），并支持把问答内容转交专家。
 * <p>调用链：智慧问答页面 → 本类 → ChatService（内部调用大模型/知识库）→ ChatSessionMapper / ChatMessageMapper
 * → chat_session、chat_message 表；转专家时再调 ExpertService → expert_question 表。</p>
 * <p>权限：未加 @RequireRole，但所有接口都要求已登录（SessionUtil.requireUser）；并且每个会话/消息操作都会校验
 * “会话是否属于当前用户”，不属于则返回 403，游客和别人的会话都拿不到数据。</p>
 * <p>作者：森知团队</p>
 */
/** 智慧问答 / AI 问答 Controller */
@RestController
@RequestMapping("/api/chat")
public class ChatController extends BaseController {

    @Autowired private ChatService chatService;
    @Autowired private ChatMessageMapper messageMapper;
    @Autowired private ExpertService expertService;

    /**
     * POST /api/chat/session 新建一个问答会话。
     * @param title 会话标题，可选，不传由系统生成
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为新建的 ChatSession（含 sessionId、标题、创建时间等）
     */
    /** 创建新会话 */
    @PostMapping("/session")
    public Result<ChatSession> createSession(@RequestParam(required = false) String title,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatSession session = chatService.createSession(user.getUserId(), title);
        return Result.ok("会话已创建", session);
    }

    /**
     * GET /api/chat/session/my 取我全部的问答会话（不分页，适合侧边栏一次拉完）。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 List&lt;ChatSession&gt; 我的会话列表
     */
    /** 我的会话列表 */
    @GetMapping("/session/my")
    public Result<List<ChatSession>> mySessions(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(chatService.listByUser(user.getUserId()));
    }

    /**
     * GET /api/chat/session/page 分页查询我的问答会话，可按标题关键字搜索。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 8
     * @param keyword 标题关键字，可选
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageResult，字段 total、pageNum、pageSize、pages 与 list（ChatSession 列表）
     */
    /** 我的会话列表（分页 + 名称关键词） */
    @GetMapping("/session/page")
    public Result<PageResult<ChatSession>> mySessionsPaged(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "8") int pageSize,
            @RequestParam(required = false) String keyword,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        com.github.pagehelper.PageInfo<ChatSession> info =
                chatService.listSessionsByUser(user.getUserId(), keyword, pageNum, pageSize);
        PageResult<ChatSession> page = new PageResult<ChatSession>(
                info.getTotal(), info.getPageNum(), info.getPageSize(), info.getPages(), info.getList());
        return Result.ok(page);
    }

    /**
     * POST /api/chat/session/batch-delete 批量删除我自己的会话（他人的会话会被标记为失败）。
     * @param ids 会话 ID 列表（表单参数 ids）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每条失败原因）
     */
    /** 批量删除本人会话（复选 + 批量删除规范） */
    @PostMapping("/session/batch-delete")
    public Result<BatchResult> batchDeleteSessions(@RequestParam("ids") List<Integer> ids,
                                                    HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(chatService.deleteSessions(user.getUserId(), ids));
    }

    /**
     * GET /api/chat/session/{sessionId} 打开某个会话：返回会话信息 + 全部历史消息。
     * @param sessionId 会话 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 Map：session（ChatSession）、messages（List&lt;ChatMessage&gt;，按时间排列）；
     *         会话不存在返回 404，不属于当前用户返回 403
     */
    /** 会话详情 + 消息列表 */
    @GetMapping("/session/{sessionId}")
    public Result<Map<String, Object>> sessionDetail(@PathVariable Integer sessionId,
                                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatSession s = chatService.getSession(sessionId);
        if (s == null) return Result.notFound();
        // 权限校验：只能看自己的
        if (!s.getUserId().equals(user.getUserId())) {
            return Result.forbidden();
        }
        List<ChatMessage> msgs = chatService.listMessages(sessionId);
        Map<String, Object> m = new HashMap<>();
        m.put("session", s);
        m.put("messages", msgs);
        return Result.ok(m);
    }

    /**
     * POST /api/chat/session/{sessionId}/message 在会话里发一条消息，同步返回 AI 的回答。
     * @param sessionId 会话 ID（路径参数）
     * @param content 用户提问内容，必填
     * @param answerMode 回答模式，可选（例如区分专业/通俗口径），透传给 ChatService
     * @param req 当前请求，用于从 Session 取登录用户（校验会话归属）
     * @return Result.data 为 AI 回复的 ChatMessage（msgType 通常为 ASSISTANT）
     */
    /** 发送消息 */
    @PostMapping("/session/{sessionId}/message")
    public Result<ChatMessage> sendMessage(@PathVariable Integer sessionId,
                                            @RequestParam String content,
                                            @RequestParam(required = false) String answerMode,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatSession s = chatService.getSession(sessionId);
        if (s == null) return Result.notFound();
        if (!s.getUserId().equals(user.getUserId())) {
            return Result.forbidden();
        }
        ChatMessage reply = chatService.sendMessage(sessionId, content, answerMode);
        return Result.ok("消息已发送", reply);
    }

    /**
     * DELETE /api/chat/session/{sessionId} 删除单个会话（连同其消息）。
     * @param sessionId 会话 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验会话归属）
     * @return Result.data 为空；会话不存在返回 404，不属于自己返回 403
     */
    /** 删除会话 */
    @DeleteMapping("/session/{sessionId}")
    public Result<?> deleteSession(@PathVariable Integer sessionId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatSession s = chatService.getSession(sessionId);
        if (s == null) return Result.notFound();
        if (!s.getUserId().equals(user.getUserId())) {
            return Result.forbidden();
        }
        chatService.deleteSession(sessionId);
        return Result.ok();
    }

    /**
     * POST /api/chat/message/{msgId}/to-expert 把一条问答（原问题 + 智能回答）转交专家，原会话保留不动。
     * <p>若选中的是 AI 回答，会自动往上找回对应的用户提问一起带入；问题标题取提问内容前 100 字。</p>
     * @param msgId 选中的消息 ID（路径参数）
     * @param background 补充背景说明，可选，会拼进问题详情里
     * @param req 当前请求，用于从 Session 取登录用户（校验消息所属会话是否属于自己）
     * @return Result.data 为新建的 ExpertQuestion（含 questionId、标题、状态等）；消息不存在返回 404，不属于自己返回 403
     */
    /** 将原问题和对应智能回答一并带入专家问答，原会话保持不变。 */
    @PostMapping("/message/{msgId}/to-expert")
    public Result<ExpertQuestion> toExpert(@PathVariable Integer msgId,
                                            @RequestParam(required = false) String background,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatMessage selected = messageMapper.selectById(msgId);
        if (selected == null) return Result.notFound();
        ChatSession session = chatService.getSession(selected.getSessionId());
        if (!session.getUserId().equals(user.getUserId())) return Result.forbidden();

        List<ChatMessage> messages = chatService.listMessages(session.getSessionId());
        ChatMessage questionMessage = selected;
        ChatMessage assistantMessage = "ASSISTANT".equals(selected.getMsgType()) ? selected : null;
        if (assistantMessage != null) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                ChatMessage candidate = messages.get(i);
                if (candidate.getCreatedAt().isAfter(selected.getCreatedAt())) continue;
                if ("USER".equals(candidate.getMsgType())) {
                    questionMessage = candidate;
                    break;
                }
            }
        }
        String title = questionMessage.getContent();
        if (title.length() > 100) title = title.substring(0, 100);
        StringBuilder detail = new StringBuilder("来自知道会话 #").append(session.getSessionId());
        detail.append("\n原问题：").append(questionMessage.getContent());
        if (assistantMessage != null) detail.append("\n智能回答：").append(assistantMessage.getContent());
        if (background != null && !background.trim().isEmpty()) {
            detail.append("\n补充背景：").append(background.trim());
        }
        ExpertQuestion question = expertService.createQuestion(user.getUserId(), title, detail.toString(), false);
        return Result.ok("已转交专家，原会话已保留", question);
    }
}
