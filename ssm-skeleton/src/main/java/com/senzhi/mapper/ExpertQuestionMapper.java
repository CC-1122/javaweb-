package com.senzhi.mapper;

import com.senzhi.entity.ExpertQuestion;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家问题 Mapper */
public interface ExpertQuestionMapper {
    List<ExpertQuestion> selectList(@Param("askerId") Integer askerId,
                                    @Param("expertId") Integer expertId,
                                    @Param("status") String status,
                                    @Param("isPublic") Integer isPublic,
                                    @Param("keyword") String keyword);

    ExpertQuestion selectById(@Param("qId") Integer qId);

    int insert(ExpertQuestion entity);
    int update(ExpertQuestion entity);
    int clearAssignment(@Param("qId") Integer qId);
    int deleteById(@Param("qId") Integer qId);
    int count(@Param("expertId") Integer expertId,
              @Param("status") String status);

    /** 按专家查询问题 */
    List<ExpertQuestion> selectByExpertId(@Param("expertId") Integer expertId);
}
