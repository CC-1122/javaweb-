package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.entity.PublicSampleView;
import com.senzhi.entity.SampleView;
import com.senzhi.entity.SysUser;

import java.util.List;
import java.util.Map;

/** 物种样本服务 */
public interface SampleService {

    PageInfo<SampleView> list(Integer speciesId, Boolean unidentified, String mediaType,
                              String keyword, Integer orgId, Integer creatorId,
                              String startDate, String endDate, int pageNum, int pageSize);

    SampleView detail(Integer sampleId);

    /** 保存：同一 fileId 复用已有样本；返回 sampleId */
    Integer save(Integer fileId, Integer speciesId, String mediaType,
                 Integer workAreaId, Integer sourceObsId, String collectedAt,
                 Integer orgId, SysUser user);

    /**
     * 更新样本。speciesProvided / areaProvided 为 true 时才写入对应字段，
     * 用于区分“未传该字段（保持原值）”与“显式清空（传空串）”。
     */
    void update(Integer sampleId, Integer speciesId, boolean speciesProvided,
                String mediaType, Integer workAreaId, boolean areaProvided,
                String collectedAt, SysUser user);

    void delete(Integer sampleId, SysUser user);

    BatchResult batchDelete(List<Integer> ids, SysUser user);

    int batchAssign(List<Integer> ids, Integer speciesId, SysUser user);

    Map<String, Object> mediaStats();

    List<Map<String, Object>> speciesStats();

    List<PublicSampleView> listBySpecies(Integer speciesId);

    void linkObservation(Integer sampleId, Integer obsId, SysUser user);
}
