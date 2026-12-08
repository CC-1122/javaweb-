package com.senzhi.mapper;

import com.senzhi.entity.ChatSession;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 问答会话 Mapper */
public interface ChatSessionMapper {
    List<ChatSession> selectList(@Param("userId") Integer userId,
                                 @Param("keyword") String keyword);

    ChatSession selectById(@Param("sessionId") Integer sessionId);

    int insert(ChatSession entity);
    int update(ChatSession entity);
    int deleteById(@Param("sessionId") Integer sessionId);
    int count(@Param("userId") Integer userId);
}
