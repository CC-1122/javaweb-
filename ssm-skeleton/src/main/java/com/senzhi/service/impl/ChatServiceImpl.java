package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;
import com.senzhi.mapper.ChatMessageMapper;
import com.senzhi.mapper.ChatSessionMapper;
import com.senzhi.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 智能问答 Service 实现 */
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired private ChatSessionMapper sessionMapper;
    @Autowired private ChatMessageMapper messageMapper;

    @Override
    @Transactional
    public ChatSession createSession(Integer userId, String title) {
        ChatSession s = new ChatSession();
        s.setUserId(userId);
        s.setTitle(title == null || title.isEmpty() ? "新会话" : title);
        s.setCreatedAt(LocalDateTime.now());
        s.setUpdatedAt(LocalDateTime.now());
        sessionMapper.insert(s);
        return s;
    }

    @Override
    public ChatSession getSession(Integer sessionId) {
        ChatSession s = sessionMapper.selectById(sessionId);
        if (s == null) throw new BusinessException("会话不存在");
        return s;
    }

    @Override
    public List<ChatSession> listByUser(Integer userId) {
        return sessionMapper.selectList(userId);
    }

    @Override
    public PageInfo<ChatSession> listSessionsByUser(Integer userId, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(sessionMapper.selectList(userId));
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Integer sessionId, String content, String answerMode) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BusinessException("会话不存在");

        ChatMessage m = new ChatMessage();
        m.setSessionId(sessionId);
        m.setMsgType("USER");
        m.setContent(content);
        m.setAnswerMode(answerMode == null ? "AUTO" : answerMode);
        m.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(m);

        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.update(session);
        return m;
    }

    @Override
    @Transactional
    public ChatMessage sendMessage(Integer sessionId, Integer userId, String content) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BusinessException("会话不存在");
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException("无权向他人会话发送消息");
        }
        return sendMessage(sessionId, content, "AUTO");
    }

    @Override
    public List<ChatMessage> listMessages(Integer sessionId) {
        return messageMapper.selectList(sessionId, null);
    }

    @Override
    public PageInfo<ChatMessage> getMessages(Integer sessionId, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(messageMapper.selectList(sessionId, null));
    }

    @Override
    @Transactional
    public void deleteSession(Integer sessionId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BusinessException("会话不存在");
        sessionMapper.deleteById(sessionId);
    }

    @Override
    @Transactional
    public void deleteSession(Integer sessionId, Integer userId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BusinessException("会话不存在");
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException("无权删除他人会话");
        }
        sessionMapper.deleteById(sessionId);
    }
}
