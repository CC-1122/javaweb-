package com.senzhi.mapper;

import com.senzhi.entity.AnswerReference;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AnswerReferenceMapper {
    List<AnswerReference> selectByMsgId(@Param("msgId") Integer msgId);
    int insert(AnswerReference reference);
    int deleteByMsgId(@Param("msgId") Integer msgId);
}
