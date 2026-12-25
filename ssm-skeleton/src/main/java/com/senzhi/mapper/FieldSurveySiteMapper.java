package com.senzhi.mapper;

import com.senzhi.entity.FieldSurveySite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 草稿计划点位 Mapper，对应 field_survey_site 表。
 * 草稿阶段对点位做增删改查；发布时由 publish() 复制到 field_task_plan_point。
 */
public interface FieldSurveySiteMapper {
    /**
     * 按任务、父点位、点位类型查询草稿点位，按调查顺序排序。
     */
    List<FieldSurveySite> selectList(@Param("taskId") Integer taskId,
                                     @Param("parentId") Integer parentId,
                                     @Param("siteType") String siteType);

    /**
     * 按点位主键查询。
     */
    FieldSurveySite selectById(@Param("siteId") Integer siteId);

    /**
     * 新增一个草稿点位，并回填自增 site_id。
     */
    int insert(FieldSurveySite entity);

    /**
     * 按非空字段动态更新草稿点位。
     * 这是原地更新同一条 site_id 记录，不会新增点位行。
     */
    int update(FieldSurveySite entity);

    /**
     * 按主键删除草稿点位。
     */
    int deleteById(@Param("siteId") Integer siteId);

    /**
     * 统计某个任务的草稿点位数量。
     */
    int count(@Param("taskId") Integer taskId);
}
