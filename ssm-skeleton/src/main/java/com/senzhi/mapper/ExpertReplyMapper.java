package com.senzhi.mapper;

import com.senzhi.entity.ExpertReply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家答复 Mapper */
/**
 * ExpertReplyMapper —— 对应数据库 expert_reply 表（专家答复表）。
 * <p>SQL 实现位于 resources/mapper/ExpertReplyMapper.xml。</p>
 * <p>主要用途：专家咨询模块，负责专家对问题的答复写入、修改与删除。</p>
 * <p>作者：森知团队</p>
 */
public interface ExpertReplyMapper {
    /**
     * 按问题、答复人查询答复列表。
     *
     * @param qId 问题 ID（expert_question.q_id），null 表示不限
     * @param authorId 答复人 ID，null 表示不限
     * @return 答复列表
     */
    List<ExpertReply> selectList(@Param("qId") Integer qId,
                                 @Param("authorId") Integer authorId);

    /**
     * 按主键查询单条答复。
     *
     * @param replyId 答复主键（expert_reply.reply_id）
     * @return 答复实体；不存在时返回 null
     */
    ExpertReply selectById(@Param("replyId") Integer replyId);

    /**
     * 新增答复（专家提交答复时写入）。
     *
     * @param entity 答复实体，含问题 ID、答复人、答复内容
     * @return 影响行数，1 表示成功
     */
    int insert(ExpertReply entity);
    /**
     * 按主键更新答复内容。
     *
     * @param entity 答复实体，按 replyId 定位
     * @return 影响行数
     */
    int update(ExpertReply entity);
    /**
     * 按主键删除答复。
     *
     * @param replyId 答复主键
     * @return 影响行数
     */
    int deleteById(@Param("replyId") Integer replyId);
    /**
     * 统计某个问题下的答复条数。
     *
     * @param qId 问题 ID
     * @return 答复条数
     */
    int count(@Param("qId") Integer qId);
}
