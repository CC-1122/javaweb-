package com.senzhi.mapper;

import com.senzhi.entity.BizFavorite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种收藏 Mapper */
public interface BizFavoriteMapper {
    List<BizFavorite> selectList(@Param("userId") Integer userId,
                                 @Param("speciesId") Integer speciesId);

    BizFavorite selectById(@Param("id") Integer id);

    int insert(BizFavorite entity);
    int update(BizFavorite entity);
    int deleteById(@Param("id") Integer id);
    int count(@Param("userId") Integer userId);

    /** 检查是否已收藏 */
    boolean exists(@Param("userId") Integer userId,
                   @Param("speciesId") Integer speciesId);

    /** 按用户和物种删除 */
    int deleteByUserAndSpecies(@Param("userId") Integer userId,
                               @Param("speciesId") Integer speciesId);

    /** 用户的所有收藏 */
    List<BizFavorite> selectByUserId(@Param("userId") Integer userId);

    /** 用户的所有收藏（带物种名称与封面） */
    List<java.util.Map<String, Object>> selectDetailByUserId(@Param("userId") Integer userId);
}
