package com.senzhi.mapper;

import com.senzhi.entity.CommunityLike;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区点赞 Mapper */
/**
 * CommunityLikeMapper —— 对应数据库 community_like 表（社区点赞表）。
 * <p>SQL 实现位于 resources/mapper/CommunityLikeMapper.xml。</p>
 * <p>主要用途：社区模块，负责帖子的点赞、取消点赞与点赞数统计。</p>
 * <p>作者：森知团队</p>
 */
public interface CommunityLikeMapper {
    /**
     * 按帖子、点赞人查询点赞记录。
     *
     * @param postId 帖子 ID，null 表示不限
     * @param userId 点赞人 ID，null 表示不限
     * @return 点赞记录列表
     */
    List<CommunityLike> selectList(@Param("postId") Integer postId,
                                   @Param("userId") Integer userId);

    /**
     * 按主键查询单条点赞记录。
     *
     * @param id 点赞主键（community_like.id）
     * @return 点赞实体；不存在时返回 null
     */
    CommunityLike selectById(@Param("id") Integer id);

    /**
     * 新增点赞记录。
     *
     * @param entity 点赞实体，含帖子 ID 与点赞人 ID
     * @return 影响行数，1 表示点赞成功
     */
    int insert(CommunityLike entity);
    /**
     * 更新点赞记录（表中无业务可变字段，保留通用更新能力）。
     *
     * @param entity 点赞实体，按 id 定位
     * @return 影响行数
     */
    int update(CommunityLike entity);
    /**
     * 按主键删除点赞记录（取消点赞）。
     *
     * @param id 点赞主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Integer id);
    /**
     * 统计点赞记录条数：只传 postId 时是帖子点赞数，同时传 userId 时可判断是否已点赞。
     *
     * @param postId 帖子 ID，null 表示不限
     * @param userId 点赞人 ID，null 表示不限
     * @return 点赞条数
     */
    int count(@Param("postId") Integer postId,
              @Param("userId") Integer userId);
}
