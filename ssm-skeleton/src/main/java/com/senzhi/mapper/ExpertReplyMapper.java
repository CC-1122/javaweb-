package com.senzhi.mapper;

import com.senzhi.entity.ExpertReply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家答复 Mapper */
public interface ExpertReplyMapper {
    List<ExpertReply> selectList(@Param("qId") Integer qId,
                                 @Param("authorId") Integer authorId);

    ExpertReply selectById(@Param("replyId") Integer replyId);

    int insert(ExpertReply entity);
    int update(ExpertReply entity);
    int deleteById(@Param("replyId") Integer replyId);
    int count(@Param("qId") Integer qId);
}
