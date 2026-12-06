package com.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 数据导出专用 Mapper：4 类 CSV 导出的联表查询。
 *
 * <p>权限范围（SUPER_ADMIN/ADMIN 全量；ORG_MGR 仅本单位；普通用户仅本人）
 * 由 service 计算 admin / orgManager 后下推到 SQL，避免内存过滤与 N+1。
 */
public interface ExportMapper {

    /** 计划/采集点位（field_survey_site）：含任务名、作业区、是否已采集。 */
    List<Map<String, Object>> selectSitesForExport(@Param("taskId") Integer taskId,
                                                    @Param("workAreaId") Integer workAreaId,
                                                    @Param("userId") Integer userId,
                                                    @Param("orgManager") boolean orgManager,
                                                    @Param("admin") boolean admin);

    /** 样本（biz_sample）：联物种、文件、上传者。 */
    List<Map<String, Object>> selectSamplesForExport(@Param("workAreaId") Integer workAreaId,
                                                      @Param("userId") Integer userId,
                                                      @Param("orgManager") boolean orgManager,
                                                      @Param("admin") boolean admin);

    /** 观察定位（biz_observation）：联观察者、任务、物种、作业区，含 loc_source。 */
    List<Map<String, Object>> selectObservationsForExport(@Param("taskId") Integer taskId,
                                                           @Param("workAreaId") Integer workAreaId,
                                                           @Param("userId") Integer userId,
                                                           @Param("orgManager") boolean orgManager,
                                                           @Param("admin") boolean admin);

    /** 任务验收结果（field_task + 最新验收操作日志）：无验收记录的任务也列出。 */
    List<Map<String, Object>> selectTasksForAcceptanceExport(@Param("userId") Integer userId,
                                                              @Param("orgManager") boolean orgManager,
                                                              @Param("admin") boolean admin);
}
