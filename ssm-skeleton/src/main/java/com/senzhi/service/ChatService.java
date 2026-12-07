package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;

import java.util.List;

/** 智能问答（知道问答）服务 */
public interface ChatService {

    /** 创建一个新的问答会话 */
    ChatSession createSession(Integer userId, String title);

    /** 根据 sessionId 获取会话 */
    ChatSession getSession(Integer sessionId);

    /** 按用户查询全部会话（Controller 便捷方法，不分页） */
    List<ChatSession> listByUser(Integer userId);

    /** 按用户分页列出会话（名称模糊查询，任务清单方法） */
    PageInfo<ChatSession> listSessionsByUser(Integer userId, String keyword, int pageNum, int pageSize);

    /** 在指定会话中发送一条消息，返回新建的消息实体（无 userId 参数版本，Controller 用） */
    ChatMessage sendMessage(Integer sessionId, String content, String answerMode);

    /** 在指定会话中发送一条消息 —— 带 userId 版本（任务清单方法，内部会做权限校验） */
    ChatMessage sendMessage(Integer sessionId, Integer userId, String content);

    /** 获取会话的全部消息（Controller 便捷方法，不分页） */
    List<ChatMessage> listMessages(Integer sessionId);

    /** 分页获取会话的消息列表（任务清单方法） */
    PageInfo<ChatMessage> getMessages(Integer sessionId, int pageNum, int pageSize);

    /** 删除会话（Controller 便捷方法，假设调用方已做权限校验） */
    void deleteSession(Integer sessionId);

    /** 删除会话 —— 只能删除自己的（任务清单方法，内部做权限校验） */
    void deleteSession(Integer sessionId, Integer userId);

    /** 批量删除会话：逐条校验归属，返回成功数与失败原因 */
    BatchResult deleteSessions(Integer userId, List<Integer> sessionIds);
}
