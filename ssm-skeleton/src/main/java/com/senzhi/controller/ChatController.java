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

/** 智慧问答 / AI 问答 Controller */
@RestController
@RequestMapping("/api/chat")
public class ChatController extends BaseController {

    @Autowired private ChatService chatService;
    @Autowired private ChatMessageMapper messageMapper;
    @Autowired private ExpertService expertService;

    /** 创建新会话 */
    @PostMapping("/session")
    public Result<ChatSession> createSession(@RequestParam(required = false) String title,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        ChatSession session = chatService.createSession(user.getUserId(), title);
        return Result.ok("会话已创建", session);
    }

    /** 我的会话列表 */
    @GetMapping("/session/my")
    public Result<List<ChatSession>> mySessions(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(chatService.listByUser(user.getUserId()));
    }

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

    /** 批量删除本人会话（复选 + 批量删除规范） */
    @PostMapping("/session/batch-delete")
    public Result<BatchResult> batchDeleteSessions(@RequestParam("ids") List<Integer> ids,
                                                    HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(chatService.deleteSessions(user.getUserId(), ids));
    }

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
