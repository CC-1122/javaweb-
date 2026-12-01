package com.senzhi.mapper;

import com.senzhi.entity.BizSample;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 物种样本 Mapper */
public interface BizSampleMapper {
    List<BizSample> selectList(@Param("speciesId") Integer speciesId,
                               @Param("mediaType") String mediaType,
                               @Param("creatorId") Integer creatorId,
                               @Param("auditStatus") Integer auditStatus);

    BizSample selectById(@Param("sampleId") Integer sampleId);

    int insert(BizSample entity);
    int update(BizSample entity);
    int logicDelete(@Param("sampleId") Integer sampleId);
    int count(@Param("speciesId") Integer speciesId,
              @Param("creatorId") Integer creatorId);
}
