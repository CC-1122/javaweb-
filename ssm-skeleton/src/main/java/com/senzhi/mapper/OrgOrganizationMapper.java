package com.senzhi.mapper;

import com.senzhi.entity.OrgOrganization;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 单位 Mapper */
public interface OrgOrganizationMapper {
    List<OrgOrganization> selectAccessible(@Param("name") String name,
                                           @Param("userId") Integer userId,
                                           @Param("admin") boolean admin);
    List<OrgOrganization> selectList(@Param("name") String name,
                                     @Param("status") Integer status);

    OrgOrganization selectById(@Param("orgId") Integer orgId);

    int insert(OrgOrganization entity);
    int update(OrgOrganization entity);
    int logicDelete(@Param("orgId") Integer orgId);
    int count(@Param("name") String name,
              @Param("status") Integer status);
}
