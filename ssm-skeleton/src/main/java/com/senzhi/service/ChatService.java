package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.entity.ChatMessage;
import com.senzhi.entity.ChatSession;

import java.util.List;

/** 智能问答（知道问答）服务 */
// 职责：管理"智能问答"的会话（ChatSession）与消息（ChatMessage），并负责调用问答能力生成回答。
// 调用方：ChatController；依赖：ChatSessionMapper、ChatMessageMapper、AI 问答能力。
// 关键规则：会话与消息都归属于用户，带 userId 的重载方法会在内部校验归属，防止越权读删他人会话；删除会话时级联清理其消息。
// 作者：森知团队
public interface ChatService {

    /** 创建一个新的问答会话 */
    // 入参 userId：会话归属用户；title：会话标题（可为空，由前端生成默认标题）；返回：落库后的会话实体（带 sessionId）。
    ChatSession createSession(Integer userId, String title);

    /** 根据 sessionId 获取会话 */
    // 入参 sessionId：会话主键；返回：会话实体，不存在时返回 null；本方法不做归属校验。
    ChatSession getSession(Integer sessionId);

    /** 按用户查询全部会话（Controller 便捷方法，不分页） */
    // 入参 userId：会话归属用户；返回：该用户全部会话，通常按最后更新时间倒序。
    List<ChatSession> listByUser(Integer userId);

    /** 按用户分页列出会话（名称模糊查询，任务清单方法） */
    // 入参 userId：会话归属用户；keyword：标题模糊匹配关键字，null 表示不过滤；pageNum/pageSize：页码与每页条数。
    // 返回：分页后的会话列表（按最后更新时间倒序）。
    PageInfo<ChatSession> listSessionsByUser(Integer userId, String keyword, int pageNum, int pageSize);

    /** 在指定会话中发送一条消息，返回新建的消息实体（无 userId 参数版本，Controller 用） */
    // 入参 sessionId：会话主键；content：用户提问内容；answerMode：回答模式（影响问答能力的生成风格/提示词）。
    // 返回：新建的消息实体（含用户提问与系统回答）；本重载不做归属校验，调用方需自行保证 sessionId 可靠。
    ChatMessage sendMessage(Integer sessionId, String content, String answerMode);

    /** 在指定会话中发送一条消息 —— 带 userId 版本（任务清单方法，内部会做权限校验） */
    // 入参 sessionId：会话主键；userId：当前用户，用于校验会话归属；content：提问内容。
    // 返回：新建的消息实体；异常：会话不存在或不属于该用户时抛 BusinessException。
    ChatMessage sendMessage(Integer sessionId, Integer userId, String content);

    /** 获取会话的全部消息（Controller 便捷方法，不分页） */
    // 入参 sessionId：会话主键；返回：该会话全部消息，按发送时间正序排列。
    List<ChatMessage> listMessages(Integer sessionId);

    /** 分页获取会话的消息列表（任务清单方法） */
    // 入参 sessionId：会话主键；pageNum/pageSize：页码与每页条数；返回：分页后的消息列表（一般按时间正序展示）。
    PageInfo<ChatMessage> getMessages(Integer sessionId, int pageNum, int pageSize);

    /** 删除会话（Controller 便捷方法，假设调用方已做权限校验） */
    // 入参 sessionId：会话主键；本重载不做归属校验，仅删除会话及其消息。
    void deleteSession(Integer sessionId);

    /** 删除会话 —— 只能删除自己的（任务清单方法，内部做权限校验） */
    // 入参 sessionId：会话主键；userId：当前用户；异常：会话不存在或不属于该用户时抛 BusinessException。
    void deleteSession(Integer sessionId, Integer userId);

    /** 批量删除会话：逐条校验归属，返回成功数与失败原因 */
    // 入参 userId：当前用户；sessionIds：待删除会话主键集合；返回：BatchResult（成功条数 + 每个失败项的原因）。
    BatchResult deleteSessions(Integer userId, List<Integer> sessionIds);
}
