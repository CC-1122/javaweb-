package com.senzhi.mapper;

import com.senzhi.entity.CommunityReport;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区举报 Mapper */
public interface CommunityReportMapper {
    List<CommunityReport> selectList(@Param("targetType") String targetType,
                                     @Param("targetId") Integer targetId,
                                     @Param("reporterId") Integer reporterId,
                                     @Param("status") Integer status);

    CommunityReport selectById(@Param("reportId") Integer reportId);

    int insert(CommunityReport entity);
    int update(CommunityReport entity);
    int deleteById(@Param("reportId") Integer reportId);
    int count(@Param("targetType") String targetType,
              @Param("targetId") Integer targetId);
}
