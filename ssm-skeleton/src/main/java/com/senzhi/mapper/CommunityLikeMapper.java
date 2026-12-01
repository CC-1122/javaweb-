package com.senzhi.mapper;

import com.senzhi.entity.CommunityLike;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区点赞 Mapper */
public interface CommunityLikeMapper {
    List<CommunityLike> selectList(@Param("postId") Integer postId,
                                   @Param("userId") Integer userId);

    CommunityLike selectById(@Param("id") Integer id);

    int insert(CommunityLike entity);
    int update(CommunityLike entity);
    int deleteById(@Param("id") Integer id);
    int count(@Param("postId") Integer postId,
              @Param("userId") Integer userId);
}
