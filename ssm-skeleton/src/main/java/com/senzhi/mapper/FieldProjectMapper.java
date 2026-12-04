package com.senzhi.mapper;

import com.senzhi.entity.FieldProject;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 调查项目 Mapper */
public interface FieldProjectMapper {
    List<FieldProject> selectAccessible(@Param("orgId") Integer orgId,
                                        @Param("userId") Integer userId,
                                        @Param("admin") boolean admin);
    List<FieldProject> selectList(@Param("orgId") Integer orgId,
                                  @Param("leaderId") Integer leaderId,
                                  @Param("name") String name,
                                  @Param("status") Integer status);

    FieldProject selectById(@Param("projectId") Integer projectId);

    int insert(FieldProject entity);
    int update(FieldProject entity);
    int deleteById(@Param("projectId") Integer projectId);
    int count(@Param("orgId") Integer orgId,
              @Param("status") Integer status);
}
