package com.senzhi.mapper;

import com.senzhi.entity.FieldSurveySite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 样线/样点 Mapper */
/**
 * FieldSurveySiteMapper —— 对应数据库 field_survey_site 表（样线/样点表）。
 * <p>SQL 实现位于 resources/mapper/FieldSurveySiteMapper.xml。</p>
 * <p>主要用途：野外调查模块，负责调查点位（样线、样点）的维护与按任务查询。</p>
 * <p>作者：森知团队</p>
 */
public interface FieldSurveySiteMapper {
    /**
     * 按任务、父点位、点位类型查询样线/样点。
     *
     * @param taskId 所属任务 ID，null 表示不限
     * @param parentId 父点位 ID（样线下的子样点），null 表示不限
     * @param siteType 点位类型（如 LINE 样线 / POINT 样点），null 表示不限
     * @return 点位列表
     */
    List<FieldSurveySite> selectList(@Param("taskId") Integer taskId,
                                     @Param("parentId") Integer parentId,
                                     @Param("siteType") String siteType);

    /**
     * 按主键查询点位。
     *
     * @param siteId 点位主键（field_survey_site.site_id）
     * @return 点位实体；不存在时返回 null
     */
    FieldSurveySite selectById(@Param("siteId") Integer siteId);

    /**
     * 新增点位（回填自增主键）。
     *
     * @param entity 点位实体，含任务、父点位、类型、经纬度、计划信息
     * @return 影响行数，1 表示成功
     */
    int insert(FieldSurveySite entity);
    /**
     * 按主键更新点位信息。
     *
     * @param entity 点位实体，按 siteId 定位
     * @return 影响行数
     */
    int update(FieldSurveySite entity);
    /**
     * 按主键删除点位。
     *
     * @param siteId 点位主键
     * @return 影响行数
     */
    int deleteById(@Param("siteId") Integer siteId);
    /**
     * 统计某个任务下的点位数量。
     *
     * @param taskId 任务 ID，null 表示不限
     * @return 点位条数
     */
    int count(@Param("taskId") Integer taskId);
}
