package com.senzhi.mapper;

import com.senzhi.entity.ChatSession;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 问答会话 Mapper */
/**
 * ChatSessionMapper —— 对应数据库 chat_session 表（AI 问答会话表）。
 * <p>SQL 实现位于 resources/mapper/ChatSessionMapper.xml。</p>
 * <p>主要用途：AI 问答模块，负责会话的创建、重命名、删除与会话列表展示。</p>
 * <p>作者：森知团队</p>
 */
public interface ChatSessionMapper {
    /**
     * 查询会话列表，可按用户和标题关键字过滤。
     *
     * @param userId 会话所属用户 ID，null 表示不限
     * @param keyword 会话标题关键字（模糊匹配），null 表示不限
     * @return 会话列表
     */
    List<ChatSession> selectList(@Param("userId") Integer userId,
                                 @Param("keyword") String keyword);

    /**
     * 按主键查询会话。
     *
     * @param sessionId 会话主键（chat_session.session_id）
     * @return 会话实体；不存在时返回 null
     */
    ChatSession selectById(@Param("sessionId") Integer sessionId);

    /**
     * 新建会话（回填自增主键）。
     *
     * @param entity 会话实体，含所属用户与标题
     * @return 影响行数，1 表示成功
     */
    int insert(ChatSession entity);
    /**
     * 按主键更新会话（标题等）。
     *
     * @param entity 会话实体，按 sessionId 定位
     * @return 影响行数
     */
    int update(ChatSession entity);
    /**
     * 按主键删除会话。
     *
     * @param sessionId 会话主键
     * @return 影响行数
     */
    int deleteById(@Param("sessionId") Integer sessionId);
    /**
     * 统计某用户的会话数量。
     *
     * @param userId 用户 ID
     * @return 会话条数
     */
    int count(@Param("userId") Integer userId);
}
