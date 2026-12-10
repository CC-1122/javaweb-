package com.senzhi.mapper;

import com.senzhi.entity.BizObservation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 观察记录 Mapper */
public interface BizObservationMapper {
    List<BizObservation> selectList(@Param("observerId") Integer observerId,
                                    @Param("orgId") Integer orgId,
                                    @Param("taskId") Integer taskId,
                                    @Param("speciesId") Integer speciesId,
                                    @Param("auditStatus") Integer auditStatus);

    BizObservation selectById(@Param("obsId") Integer obsId);

    int insertFromIdentification(BizObservation entity);
    int insert(BizObservation entity);
    int update(BizObservation entity);
    int logicDelete(@Param("obsId") Integer obsId);
    int count(@Param("observerId") Integer observerId,
              @Param("taskId") Integer taskId);

    /** 待审批的手工补位记录（可按单位过滤） */
    List<BizObservation> selectPendingFix(@Param("orgId") Integer orgId,
                                          @Param("observerId") Integer observerId);

    /** 查询我的观察记录 */
    List<BizObservation> selectMyObservations(@Param("userId") Integer userId,
                                              @Param("taskId") Integer taskId);
}
