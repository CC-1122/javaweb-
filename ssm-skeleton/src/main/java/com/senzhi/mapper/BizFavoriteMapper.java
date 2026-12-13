package com.senzhi.mapper;

import com.senzhi.entity.BizFavorite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种收藏 Mapper */
/**
 * BizFavoriteMapper —— 对应数据库 biz_favorite 表（物种收藏表），查询详情时联 biz_species 表。
 * <p>SQL 实现位于 resources/mapper/BizFavoriteMapper.xml。</p>
 * <p>主要用途：物种档案模块的“我的收藏”，负责收藏/取消收藏与收藏列表展示。</p>
 * <p>作者：森知团队</p>
 */
public interface BizFavoriteMapper {
    /**
     * 按用户、物种条件查询收藏记录。
     *
     * @param userId 收藏人 ID（sys_user.user_id），传 null 表示不限
     * @param speciesId 物种 ID（biz_species.species_id），传 null 表示不限
     * @return 收藏记录列表，按主键倒序
     */
    List<BizFavorite> selectList(@Param("userId") Integer userId,
                                 @Param("speciesId") Integer speciesId);

    /**
     * 按主键查询单条收藏记录。
     *
     * @param id 收藏记录主键（biz_favorite.id）
     * @return 收藏实体；不存在时返回 null
     */
    BizFavorite selectById(@Param("id") Integer id);

    /**
     * 新增一条收藏（同一用户对同一物种通常只保留一条）。
     *
     * @param entity 收藏实体，需带 userId 与 speciesId
     * @return 影响行数，1 表示收藏成功
     */
    int insert(BizFavorite entity);
    /**
     * 更新收藏记录（表中没有可变的业务字段，保留通用更新能力）。
     *
     * @param entity 收藏实体，按 id 定位
     * @return 影响行数
     */
    int update(BizFavorite entity);
    /**
     * 按主键删除收藏记录。
     *
     * @param id 收藏记录主键（biz_favorite.id）
     * @return 影响行数
     */
    int deleteById(@Param("id") Integer id);
    /**
     * 统计某用户的收藏总数（用于“我的收藏”数量展示）。
     *
     * @param userId 用户 ID
     * @return 收藏条数
     */
    int count(@Param("userId") Integer userId);

    /** 检查是否已收藏 */
    /**
     * 判断用户是否已收藏该物种（用于收藏按钮的选中状态回显）。
     *
     * @param userId 用户 ID
     * @param speciesId 物种 ID
     * @return true 表示已收藏，false 表示未收藏
     */
    boolean exists(@Param("userId") Integer userId,
                   @Param("speciesId") Integer speciesId);

    /** 按用户和物种删除 */
    /**
     * 取消收藏：按“用户 + 物种”定位并删除。
     *
     * @param userId 用户 ID
     * @param speciesId 物种 ID
     * @return 影响行数，0 表示原本就没有收藏
     */
    int deleteByUserAndSpecies(@Param("userId") Integer userId,
                               @Param("speciesId") Integer speciesId);

    /** 用户的所有收藏 */
    /**
     * 查询某用户的全部收藏原始记录（不联物种详情）。
     *
     * @param userId 用户 ID
     * @return 收藏列表，按主键倒序
     */
    List<BizFavorite> selectByUserId(@Param("userId") Integer userId);

    /** 用户的所有收藏（带物种名称与封面） */
    /**
     * 查询某用户收藏列表的展示数据（联 biz_species 取中文名、拉丁名、封面）。
     *
     * @param userId 用户 ID
     * @return Map 列表，键包括 id、userId、speciesId、createdAt、cnName、latinName、imageUrl
     */
    List<java.util.Map<String, Object>> selectDetailByUserId(@Param("userId") Integer userId);
}
