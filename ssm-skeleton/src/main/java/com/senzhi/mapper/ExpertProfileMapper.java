package com.senzhi.mapper;

import com.senzhi.entity.ExpertProfile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家资料 Mapper */
public interface ExpertProfileMapper {
    List<ExpertProfile> selectList(@Param("userId") Integer userId,
                                   @Param("auditStatus") Integer auditStatus,
                                   @Param("fieldDirection") String fieldDirection);

    ExpertProfile selectById(@Param("expertId") Integer expertId);

    int insert(ExpertProfile entity);
    int update(ExpertProfile entity);
    int resetForReview(ExpertProfile entity);
    int deleteById(@Param("expertId") Integer expertId);
    int count(@Param("auditStatus") Integer auditStatus);
}
