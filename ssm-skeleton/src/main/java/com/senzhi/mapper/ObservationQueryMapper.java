package com.senzhi.mapper;

import com.senzhi.entity.ObservationView;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 观察记录列表查询（联表展示名称） */
public interface ObservationQueryMapper {

    List<ObservationView> selectViewList(@Param("observerId") Integer observerId,
                                         @Param("taskId") Integer taskId,
                                         @Param("auditStatus") Integer auditStatus,
                                         @Param("keyword") String keyword,
                                         @Param("orgId") Integer orgId);

    ObservationView selectViewById(@Param("obsId") Integer obsId);
}
