package com.senzhi.mapper;

import com.senzhi.entity.FieldWorkArea;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 作业区 Mapper */
public interface FieldWorkAreaMapper {
    List<FieldWorkArea> selectList(@Param("orgId") Integer orgId,
                                   @Param("name") String name,
                                   @Param("status") Integer status);

    FieldWorkArea selectById(@Param("areaId") Integer areaId);

    List<FieldWorkArea> selectAccessible(@Param("orgId") Integer orgId,
                                         @Param("name") String name,
                                         @Param("userId") Integer userId,
                                         @Param("admin") boolean admin);

    int insert(FieldWorkArea entity);
    int update(FieldWorkArea entity);
    int logicDelete(@Param("areaId") Integer areaId);
    int deactivate(@Param("areaId") Integer areaId);
    int count(@Param("orgId") Integer orgId,
              @Param("status") Integer status);

    /** 按单位查询作业区 */
    List<FieldWorkArea> selectByOrgId(@Param("orgId") Integer orgId);
}
