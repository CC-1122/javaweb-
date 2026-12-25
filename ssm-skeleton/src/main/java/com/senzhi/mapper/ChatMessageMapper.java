package com.senzhi.mapper;

import com.senzhi.entity.ChatMessage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会话消息 Mapper */
/**
 * ChatMessageMapper —— 对应数据库 chat_message 表（问答会话消息表）。
 * <p>SQL 实现位于 resources/mapper/ChatMessageMapper.xml。</p>
 * <p>主要用途：AI 问答模块，负责会话内消息的写入、查询与删除。</p>
 * <p>作者：森知团队</p>
 */
public interface ChatMessageMapper {
    /**
     * 查询某个会话下的消息列表。
     *
     * @param sessionId 会话 ID（chat_session.session_id）
     * @param msgType 消息类型（如 USER 提问 / ASSISTANT 回答），null 表示不限
     * @return 消息列表
     */
    List<ChatMessage> selectList(@Param("sessionId") Integer sessionId,
                                 @Param("msgType") String msgType);

    /**
     * 按主键查询单条消息。
     *
     * @param msgId 消息主键（chat_message.msg_id）
     * @return 消息实体；不存在时返回 null
     */
    ChatMessage selectById(@Param("msgId") Integer msgId);

    /**
     * 新增一条消息（回填自增主键）。
     *
     * @param entity 消息实体，含会话 ID、角色、内容
     * @return 影响行数，1 表示成功
     */
    int insert(ChatMessage entity);
    /**
     * 按主键更新消息（内容、状态等）。
     *
     * @param entity 消息实体，按 msgId 定位
     * @return 影响行数
     */
    int update(ChatMessage entity);
    /**
     * 按主键删除消息。
     *
     * @param msgId 消息主键
     * @return 影响行数
     */
    int deleteById(@Param("msgId") Integer msgId);
    /**
     * 统计某个会话下的消息条数。
     *
     * @param sessionId 会话 ID
     * @return 消息条数
     */
    int count(@Param("sessionId") Integer sessionId);
}
