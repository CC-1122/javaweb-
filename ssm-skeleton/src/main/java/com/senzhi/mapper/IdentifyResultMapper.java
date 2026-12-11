package com.senzhi.mapper;

import com.senzhi.entity.IdentifyResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 识别结果 Mapper */
public interface IdentifyResultMapper {
    List<IdentifyResult> selectList(@Param("taskId") Integer taskId,
                                    @Param("speciesId") Integer speciesId);

    IdentifyResult selectById(@Param("resultId") Integer resultId);

    IdentifyResult lockResult(@Param("id") Integer id);
    Integer findObservation(@Param("id") Integer id, @Param("obsId") Integer obsId);
    int insert(IdentifyResult entity);
    int update(IdentifyResult entity);
    int deleteById(@Param("resultId") Integer resultId);
    int count(@Param("taskId") Integer taskId);

    /** 删除某任务下的全部识别结果（失败时清理半截数据） */
    int deleteByTaskId(@Param("taskId") Integer taskId);
}
