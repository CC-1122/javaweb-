package com.senzhi.mapper;

import com.senzhi.entity.IdentifyTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 识别任务 Mapper */
public interface IdentifyTaskMapper {
    List<IdentifyTask> selectList(@Param("submitterId") Integer submitterId,
                                  @Param("mediaType") String mediaType,
                                  @Param("subType") String subType,
                                  @Param("status") String status);

    IdentifyTask selectById(@Param("taskId") Integer taskId);
    IdentifyTask lockById(@Param("taskId") Integer taskId);

    int claimForInference(@Param("taskId") Integer taskId);
    int insert(IdentifyTask entity);
    int update(IdentifyTask entity);
    int deleteById(@Param("taskId") Integer taskId);
    int count(@Param("submitterId") Integer submitterId,
              @Param("status") String status);

    /** 查询成功的任务结果 */
    IdentifyTask selectSuccessResult(@Param("taskId") Integer taskId);
}
