package com.senzhi.mapper;

import com.senzhi.entity.BizSpecies;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种档案 Mapper */
public interface BizSpeciesMapper {
    List<BizSpecies> selectList(@Param("taxonId") Integer taxonId,
                                @Param("category") String category,
                                @Param("cnName") String cnName,
                                @Param("auditStatus") Integer auditStatus);

    List<BizSpecies> selectCatalog(@Param("taxonIds") List<Integer> taxonIds,
                                   @Param("category") String category,
                                   @Param("keyword") String keyword,
                                   @Param("auditStatus") Integer auditStatus);

    BizSpecies selectById(@Param("speciesId") Integer speciesId);

    int insert(BizSpecies entity);
    int update(BizSpecies entity);
    int logicDelete(@Param("speciesId") Integer speciesId);
    int count(@Param("category") String category,
              @Param("auditStatus") Integer auditStatus);

    /** 按分类叶节点查询物种 */
    BizSpecies selectByTaxonId(@Param("taxonId") Integer taxonId);
}
