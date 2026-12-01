package com.senzhi.mapper;

import com.senzhi.entity.IdentifyResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 识别结果 Mapper */
public interface IdentifyResultMapper {
    List<IdentifyResult> selectList(@Param("taskId") Integer taskId,
                                    @Param("speciesId") Integer speciesId);

    IdentifyResult selectById(@Param("resultId") Integer resultId);

    int insert(IdentifyResult entity);
    int update(IdentifyResult entity);
    int deleteById(@Param("resultId") Integer resultId);
    int count(@Param("taskId") Integer taskId);
}
