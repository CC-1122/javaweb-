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
/**
 * ExportMapper —— 对应数据库 多张表（field_survey_site、biz_sample、biz_observation、field_task 及其关联表）。
 * <p>SQL 实现位于 resources/mapper/ExportMapper.xml。</p>
 * <p>主要用途：后台数据导出模块，为 4 类 CSV 导出提供只读联表查询，不接受写操作。</p>
 * <p>作者：森知团队</p>
 */
public interface ExportMapper {

    /** 计划/采集点位（field_survey_site）：含任务名、作业区、是否已采集。 */
    /**
     * 导出采集点位明细（联任务名、作业区名，并标记是否已采集）。
     *
     * @param taskId 任务 ID 过滤条件，null 表示不限
     * @param workAreaId 作业区 ID 过滤条件，null 表示不限
     * @param userId 当前登录用户 ID，用于数据权限判断
     * @param orgManager 是否单位管理员；true 时只能看本单位数据
     * @param admin 是否平台管理员；true 时导出全量数据
     * @return 点位列表，每行一个 Map，键为查询列名/别名
     */
    List<Map<String, Object>> selectSitesForExport(@Param("taskId") Integer taskId,
                                                    @Param("workAreaId") Integer workAreaId,
                                                    @Param("userId") Integer userId,
                                                    @Param("orgManager") boolean orgManager,
                                                    @Param("admin") boolean admin);

    /** 样本（biz_sample）：联物种、文件、上传者。 */
    /**
     * 导出样本明细（联物种中文名、文件信息、上传者）。
     *
     * @param workAreaId 作业区 ID 过滤条件，null 表示不限
     * @param userId 当前登录用户 ID，用于数据权限判断
     * @param orgManager 是否单位管理员；true 时只能看本单位数据
     * @param admin 是否平台管理员；true 时导出全量数据
     * @return 样本列表，每行一个 Map
     */
    List<Map<String, Object>> selectSamplesForExport(@Param("workAreaId") Integer workAreaId,
                                                      @Param("userId") Integer userId,
                                                      @Param("orgManager") boolean orgManager,
                                                      @Param("admin") boolean admin);

    /** 观察定位（biz_observation）：联观察者、任务、物种、作业区，含 loc_source。 */
    /**
     * 导出观察定位明细（联观察者、任务、物种、作业区，含定位来源 loc_source）。
     *
     * @param taskId 任务 ID 过滤条件，null 表示不限
     * @param workAreaId 作业区 ID 过滤条件，null 表示不限
     * @param userId 当前登录用户 ID，用于数据权限判断
     * @param orgManager 是否单位管理员；true 时只能看本单位数据
     * @param admin 是否平台管理员；true 时导出全量数据
     * @return 观察记录列表，每行一个 Map
     */
    List<Map<String, Object>> selectObservationsForExport(@Param("taskId") Integer taskId,
                                                           @Param("workAreaId") Integer workAreaId,
                                                           @Param("userId") Integer userId,
                                                           @Param("orgManager") boolean orgManager,
                                                           @Param("admin") boolean admin);

    /** 任务验收结果（field_task + 最新验收操作日志）：无验收记录的任务也列出。 */
    /**
     * 导出任务验收结果（联最新一条验收操作日志；无验收记录的任务同样会列出）。
     *
     * @param userId 当前登录用户 ID，用于数据权限判断
     * @param orgManager 是否单位管理员；true 时只能看本单位数据
     * @param admin 是否平台管理员；true 时导出全量数据
     * @return 任务验收列表，每行一个 Map
     */
    List<Map<String, Object>> selectTasksForAcceptanceExport(@Param("userId") Integer userId,
                                                              @Param("orgManager") boolean orgManager,
                                                              @Param("admin") boolean admin);
}
