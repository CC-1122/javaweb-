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

    CommunityPost selectById(@Param("postId") Integer postId);

    int countPublishedByImage(@Param("imageFileId") Integer imageFileId);

    int insert(CommunityPost entity);
    int update(CommunityPost entity);
    int clearAuditComment(@Param("postId") Integer postId);
    int deleteById(@Param("postId") Integer postId);
    int count(@Param("category") String category,
              @Param("status") String status);

    /** 查询已发布的帖子 */
    List<CommunityPost> selectPublished();
}
