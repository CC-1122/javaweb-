package com.senzhi.mapper;

import com.senzhi.entity.CommunityComment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区评论 Mapper */
public interface CommunityCommentMapper {
    List<CommunityComment> selectList(@Param("postId") Integer postId,
                                      @Param("userId") Integer userId,
                                      @Param("status") Integer status);

    CommunityComment selectById(@Param("commentId") Integer commentId);

    int insert(CommunityComment entity);
    int update(CommunityComment entity);
    int deleteById(@Param("commentId") Integer commentId);
    int count(@Param("postId") Integer postId);
}
