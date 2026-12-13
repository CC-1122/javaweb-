package com.senzhi.mapper;

import com.senzhi.entity.CommunityPost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区帖子 Mapper */
/**
 * CommunityPostMapper —— 对应数据库 community_post 表（社区帖子表），列表查询联 sys_user、community_like、community_comment。
 * <p>SQL 实现位于 resources/mapper/CommunityPostMapper.xml。</p>
 * <p>主要用途：社区模块，负责科普帖子的发布、审核、信息流展示与统计。</p>
 * <p>作者：森知团队</p>
 */
public interface CommunityPostMapper {
    /**
     * 按作者、分类、状态、关键字查询帖子，并附带作者名、点赞数、评论数。
     *
     * @param authorId 作者 ID，null 表示不限
     * @param category 帖子分类，null 表示不限
     * @param status 帖子状态：DRAFT 草稿 / PENDING 待审 / PUBLISHED 已发布 / REJECTED 驳回，null 表示不限
     * @param title 标题或正文关键字（模糊匹配），null 表示不限
     * @return 帖子列表，按主键倒序
     */
    List<CommunityPost> selectList(@Param("authorId") Integer authorId,
                                   @Param("category") String category,
                                   @Param("status") String status,
                                   @Param("title") String title);

    /**
     * 查询帖子详情，同时带上作者名、点赞数与评论数。
     *
     * @param postId 帖子主键（community_post.post_id）
     * @return 帖子实体；不存在时返回 null
     */
    CommunityPost selectById(@Param("postId") Integer postId);

    /**
     * 统计引用某张图片的已发布帖子数量（删除图片前的占用校验）。
     *
     * @param imageFileId 图片文件 ID（biz_file.file_id）
     * @return 已发布帖子条数
     */
    int countPublishedByImage(@Param("imageFileId") Integer imageFileId);

    /**
     * 新增帖子（回填自增主键）。
     *
     * @param entity 帖子实体，含作者、分类、标题、正文、配图与状态
     * @return 影响行数，1 表示成功
     */
    int insert(CommunityPost entity);
    /**
     * 按主键动态更新帖子（仅更新非 null 字段，并刷新 updated_at）。
     *
     * @param entity 帖子实体，按 postId 定位
     * @return 影响行数
     */
    int update(CommunityPost entity);
    /**
     * 清空帖子的审核意见（作者修改后重新提交审核时调用）。
     *
     * @param postId 帖子主键
     * @return 影响行数
     */
    int clearAuditComment(@Param("postId") Integer postId);
    /**
     * 按主键删除帖子。
     *
     * @param postId 帖子主键
     * @return 影响行数
     */
    int deleteById(@Param("postId") Integer postId);
    /**
     * 按分类、状态统计帖子数量（后台统计用）。
     *
     * @param category 帖子分类，null 表示不限
     * @param status 帖子状态，null 表示不限
     * @return 帖子条数
     */
    int count(@Param("category") String category,
              @Param("status") String status);

    /** 查询已发布的帖子 */
    /**
     * 查询全部已发布帖子，按发布时间倒序（社区首页信息流）。
     *
     * @return 已发布帖子列表
     */
    List<CommunityPost> selectPublished();
}
