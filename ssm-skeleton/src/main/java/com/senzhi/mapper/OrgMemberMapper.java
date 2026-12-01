package com.senzhi.mapper;

import com.senzhi.entity.OrgMember;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 单位成员 Mapper */
public interface OrgMemberMapper {
    List<OrgMember> selectList(@Param("orgId") Integer orgId,
                               @Param("userId") Integer userId,
                               @Param("status") Integer status);

    OrgMember selectById(@Param("id") Integer id);

    int insert(OrgMember entity);
    int update(OrgMember entity);
    int deleteById(@Param("id") Integer id);
    int count(@Param("orgId") Integer orgId,
              @Param("userId") Integer userId);
}
