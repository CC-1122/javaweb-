package com.senzhi.mapper;

import com.senzhi.entity.CommunityComment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区评论 Mapper */
/**
 * CommunityCommentMapper —— 对应数据库 community_comment 表（社区评论表），展示时联 sys_user 取评论人昵称。
 * <p>SQL 实现位于 resources/mapper/CommunityCommentMapper.xml。</p>
 * <p>主要用途：社区模块，负责帖子评论的发布、删除与计数。</p>
 * <p>作者：森知团队</p>
 */
public interface CommunityCommentMapper {
    /**
     * 按帖子、评论人、状态查询评论列表。
     *
     * @param postId 帖子 ID（community_post.post_id），null 表示不限
     * @param userId 评论人 ID，null 表示不限
     * @param status 评论状态：1 正常 / 0 已被审核隐藏，null 表示不限
     * @return 评论列表
     */
    List<CommunityComment> selectList(@Param("postId") Integer postId,
                                      @Param("userId") Integer userId,
                                      @Param("status") Integer status);

    /**
     * 按主键查询单条评论。
     *
     * @param commentId 评论主键（community_comment.comment_id）
     * @return 评论实体；不存在时返回 null
     */
    CommunityComment selectById(@Param("commentId") Integer commentId);

    /**
     * 新增一条评论。
     *
     * @param entity 评论实体，含帖子 ID、评论人、内容
     * @return 影响行数，1 表示成功
     */
    int insert(CommunityComment entity);
    /**
     * 按主键更新评论（内容、状态等）。
     *
     * @param entity 评论实体，按 commentId 定位
     * @return 影响行数
     */
    int update(CommunityComment entity);
    /**
     * 按主键删除评论。
     *
     * @param commentId 评论主键
     * @return 影响行数
     */
    int deleteById(@Param("commentId") Integer commentId);
    /**
     * 统计某个帖子下的评论条数。
     *
     * @param postId 帖子 ID
     * @return 评论条数
     */
    int count(@Param("postId") Integer postId);
}
