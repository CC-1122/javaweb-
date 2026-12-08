package com.senzhi.mapper;

import com.senzhi.entity.TaxonNode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 分类节点 Mapper */
public interface TaxonNodeMapper {
    List<TaxonNode> selectList(@Param("parentId") Integer parentId,
                               @Param("rank") String rank,
                               @Param("category") String category,
                               @Param("cnName") String cnName);

    TaxonNode selectById(@Param("taxonId") Integer taxonId);

    int insert(TaxonNode entity);
    int update(TaxonNode entity);
    int deleteById(@Param("taxonId") Integer taxonId);
    int count(@Param("parentId") Integer parentId,
              @Param("rank") String rank);

    /** 分类树懒加载：查某节点的直接子节点 */
    List<TaxonNode> selectChildren(@Param("parentId") Integer parentId,
                                    @Param("category") String category);

    /** 查物种叶节点（has_species=1） */
    List<TaxonNode> selectSpeciesLeaf();

    /** 按中文名或学名查找包含关键词的分类节点 */
    List<TaxonNode> selectByNameLike(@Param("keyword") String keyword);
}
