package com.senzhi.mapper;

import com.senzhi.entity.BizSample;
import com.senzhi.entity.PublicSampleView;
import com.senzhi.entity.SampleView;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 样本专用 Mapper：列表联查、条件查询、批量操作、聚合统计、样本与观察关联。
 * 不修改原有 BizSampleMapper，新增命名空间独立维护。
 */
public interface SampleQueryMapper {

    /** 条件列表（分页由 Service 的 PageHelper 完成） */
    List<SampleView> selectViewList(@Param("speciesId") Integer speciesId,
                                    @Param("unidentified") Boolean unidentified,
                                    @Param("mediaType") String mediaType,
                                    @Param("keyword") String keyword,
                                    @Param("orgId") Integer orgId,
                                    @Param("creatorId") Integer creatorId,
                                    @Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    SampleView selectViewById(@Param("sampleId") Integer sampleId);

    List<PublicSampleView> selectPublicBySpecies(@Param("speciesId") Integer speciesId);

    BizSample selectById(@Param("sampleId") Integer sampleId);

    BizSample selectByFileId(@Param("fileId") Integer fileId);

    int insert(BizSample entity);

    int updateSample(BizSample entity);

    int logicDelete(@Param("sampleId") Integer sampleId);

    int batchLogicDelete(@Param("ids") List<Integer> ids);

    int batchAssignSpecies(@Param("ids") List<Integer> ids,
                           @Param("speciesId") Integer speciesId);

    /** 按介质聚合 */
    List<Map<String, Object>> countByMedia();

    /** 按物种聚合（LEFT JOIN，保证无样本物种显示 0） */
    List<Map<String, Object>> countBySpeciesMedia();

    int insertRelation(@Param("sampleId") Integer sampleId,
                       @Param("obsId") Integer obsId);

    int deleteRelationBySample(@Param("sampleId") Integer sampleId);

    int deleteRelationsBySampleIds(@Param("ids") List<Integer> ids);

    int countRelation(@Param("sampleId") Integer sampleId);
}
