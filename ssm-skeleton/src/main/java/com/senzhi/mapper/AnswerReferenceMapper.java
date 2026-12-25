package com.senzhi.mapper;

import com.senzhi.entity.AnswerReference;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AnswerReferenceMapper —— 对应数据库 answer_reference 表（AI 回答的引用来源表）。
 * <p>SQL 实现位于 resources/mapper/AnswerReferenceMapper.xml。</p>
 * <p>主要用途：AI 问答模块，记录每条回答引用了哪些知识条目/物种资料，支撑答案溯源。</p>
 * <p>作者：森知团队</p>
 */
public interface AnswerReferenceMapper {
    /**
     * 查询某条回答消息的全部引用来源。
     *
     * @param msgId 消息主键（chat_message.msg_id）
     * @return 引用列表；没有引用时返回空集合
     */
    List<AnswerReference> selectByMsgId(@Param("msgId") Integer msgId);
    /**
     * 新增一条回答引用记录。
     *
     * @param reference 引用实体，包含消息 ID、引用类型与来源标识
     * @return 影响行数，1 表示插入成功
     */
    int insert(AnswerReference reference);
    /**
     * 删除某条消息下的全部引用（回答重新生成或消息删除时清理旧引用）。
     *
     * @param msgId 消息主键（chat_message.msg_id）
     * @return 影响行数，即被删除的引用条数
     */
    int deleteByMsgId(@Param("msgId") Integer msgId);
}
