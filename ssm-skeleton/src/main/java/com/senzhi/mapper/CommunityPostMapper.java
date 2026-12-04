package com.senzhi.mapper;

import com.senzhi.entity.CommunityPost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区帖子 Mapper */
public interface CommunityPostMapper {
    List<CommunityPost> selectList(@Param("authorId") Integer authorId,
                                   @Param("category") String category,
                                   @Param("status") String status,
                                   @Param("title") String title);

    List<CommunityPost> selectReview(@Param("title") String title);

    CommunityPost selectById(@Param("postId") Integer postId);

    int insert(CommunityPost entity);
    int update(CommunityPost entity);
    int clearPending(CommunityPost entity);
    int applyPending(CommunityPost entity);
    int deleteById(@Param("postId") Integer postId);
    int count(@Param("category") String category,
              @Param("status") String status);

    /** 查询已发布的帖子 */
    List<CommunityPost> selectPublished();
}
