package com.senzhi.mapper;

import com.senzhi.entity.FieldSubArea;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 作业区分区 Mapper */
public interface FieldSubAreaMapper {
    List<FieldSubArea> selectList(@Param("areaId") Integer areaId,
                                 @Param("name") String name,
                                 @Param("status") Integer status);

    FieldSubArea selectById(@Param("subAreaId") Integer subAreaId);

    int insert(FieldSubArea entity);
    int update(FieldSubArea entity);
    int deleteById(@Param("subAreaId") Integer subAreaId);
    int count(@Param("areaId") Integer areaId);
}
