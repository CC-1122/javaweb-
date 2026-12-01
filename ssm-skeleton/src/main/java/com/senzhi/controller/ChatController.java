package com.senzhi.controller;

import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;
import com.senzhi.entity.SysUser;
import com.senzhi.service.ChatService;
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
}
