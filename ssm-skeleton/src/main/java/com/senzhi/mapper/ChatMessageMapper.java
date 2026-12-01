package com.senzhi.mapper;

import com.senzhi.entity.ChatMessage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会话消息 Mapper */
public interface ChatMessageMapper {
    List<ChatMessage> selectList(@Param("sessionId") Integer sessionId,
                                 @Param("msgType") String msgType);

    ChatMessage selectById(@Param("msgId") Integer msgId);

    int insert(ChatMessage entity);
    int update(ChatMessage entity);
    int deleteById(@Param("msgId") Integer msgId);
    int count(@Param("sessionId") Integer sessionId);
}
