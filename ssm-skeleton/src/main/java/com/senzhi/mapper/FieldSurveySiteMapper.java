package com.senzhi.mapper;

import com.senzhi.entity.FieldSurveySite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 样线/样点 Mapper */
public interface FieldSurveySiteMapper {
    List<FieldSurveySite> selectList(@Param("taskId") Integer taskId,
                                     @Param("parentId") Integer parentId,
                                     @Param("siteType") String siteType);

    FieldSurveySite selectById(@Param("siteId") Integer siteId);

    int insert(FieldSurveySite entity);
    int update(FieldSurveySite entity);
    int deleteById(@Param("siteId") Integer siteId);
    int count(@Param("taskId") Integer taskId);
}
