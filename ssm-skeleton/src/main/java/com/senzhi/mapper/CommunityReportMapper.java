package com.senzhi.mapper;

import com.senzhi.entity.CommunityReport;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 社区举报 Mapper */
/**
 * CommunityReportMapper —— 对应数据库 community_report 表（社区举报表）。
 * <p>SQL 实现位于 resources/mapper/CommunityReportMapper.xml。</p>
 * <p>主要用途：社区模块的举报处理，支持对帖子或评论进行举报、审核与计数。</p>
 * <p>作者：森知团队</p>
 */
public interface CommunityReportMapper {
    /**
     * 按举报对象、举报人、处理状态查询举报记录。
     *
     * @param targetType 被举报对象类型（如 POST 帖子 / COMMENT 评论），null 表示不限
     * @param targetId 被举报对象主键，null 表示不限
     * @param reporterId 举报人 ID，null 表示不限
     * @param status 处理状态：0 待处理 / 1 已处理，null 表示不限
     * @return 举报记录列表
     */
    List<CommunityReport> selectList(@Param("targetType") String targetType,
                                     @Param("targetId") Integer targetId,
                                     @Param("reporterId") Integer reporterId,
                                     @Param("status") Integer status);

    /**
     * 按主键查询一条举报记录。
     *
     * @param reportId 举报主键（community_report.report_id）
     * @return 举报实体；不存在时返回 null
     */
    CommunityReport selectById(@Param("reportId") Integer reportId);

    /**
     * 新增举报记录。
     *
     * @param entity 举报实体，含对象类型、对象 ID、举报人、原因
     * @return 影响行数，1 表示成功
     */
    int insert(CommunityReport entity);
    /**
     * 按主键更新举报记录（处理状态、处理人等）。
     *
     * @param entity 举报实体，按 reportId 定位
     * @return 影响行数
     */
    int update(CommunityReport entity);
    /**
     * 按主键删除举报记录。
     *
     * @param reportId 举报主键
     * @return 影响行数
     */
    int deleteById(@Param("reportId") Integer reportId);
    /**
     * 统计某个对象被举报的次数（达到阈值时触发下架审核）。
     *
     * @param targetType 被举报对象类型
     * @param targetId 被举报对象主键
     * @return 举报条数
     */
    int count(@Param("targetType") String targetType,
              @Param("targetId") Integer targetId);
}
