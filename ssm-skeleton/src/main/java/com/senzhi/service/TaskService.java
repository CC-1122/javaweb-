package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.entity.BizObservation;
import com.senzhi.entity.FieldDroneFlight;
import com.senzhi.entity.OrgMember;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.FieldSurveySite;
import com.senzhi.entity.FieldTask;
import com.senzhi.entity.FieldTaskAcceptance;
import com.senzhi.entity.FieldTaskAssignment;
import com.senzhi.entity.FieldTaskException;
import com.senzhi.entity.FieldTaskPlanPoint;
import com.senzhi.entity.FieldTaskPlanSnapshot;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 野外调查任务全流程 服务接口 */
public interface TaskService {

    // ==================== 基础 CRUD ====================

    /** 创建任务（Controller 已注入属性 + userId 用于审计） */
    FieldTask create(FieldTask task, Integer userId);

    /** 分页查询任务列表（orgId / executorId / status 过滤） */
    PageInfo<FieldTask> list(Integer orgId, Integer executorId, String status,
                             int pageNum, int pageSize);

    /** 查询任务详情 */
    FieldTask getById(Integer taskId);

    /** 更新任务（仅 DRAFT 状态可修改） */
    void update(FieldTask task, Integer userId);

    /** 校验任务可见范围；manage=true 时还要求本单位管理权限。 */
    void checkTaskAccess(Integer taskId, Integer userId, boolean manage);

    void deleteTask(Integer taskId, Integer userId);

    /** 将任务列表限制在当前账号的数据范围内。 */
    PageInfo<FieldTask> listForUser(Integer orgId, Integer executorId, String status,
                                    int pageNum, int pageSize, Integer userId);

    // ==================== 状态流转 ====================

    /** 发布任务：DRAFT/TO_ACCEPT → TO_ACCEPT；同一事务内锁定边界、点位和材料要求生成计划快照 */
    void publish(Integer taskId, Integer operatorId);

    /** 重开计划：TO_ACCEPT → DRAFT，允许修改点位后重新发布并自动升版。 */
    void reopenPlan(Integer taskId, Integer userId);

    /** 查询任务最新计划快照（含发布时锁定的边界与材料要求） */
    FieldTaskPlanSnapshot getLatestPlan(Integer taskId);

    /** 查询快照下的计划点/样线 */
    List<FieldTaskPlanPoint> listPlanPoints(Integer snapshotId);

    // ==================== 分派 ====================

    /** 分派任务：指定负责人/执行人，并写入分派历史 */
    void assign(Integer taskId, Integer leaderId, Integer executorId, String note, Integer operatorId);

    /** 查询分派历史 */
    List<FieldTaskAssignment> listAssignments(Integer taskId);

    /** 查询任务所属单位内可选执行人（纯 WORKER 账号） */
    List<OrgMember> listEligibleExecutors(Integer taskId, Integer operatorId);

    // ==================== 异常审批 ====================

    /** 作业人员提交手工补位/漏点申请 */
    FieldTaskException submitException(Integer taskId, Integer siteId, Integer userId,
                                       String exceptionType, String reason,
                                       BigDecimal originalLng, BigDecimal originalLat,
                                       BigDecimal correctedLng, BigDecimal correctedLat);

    /** 管理者审批异常申请 */
    void approveException(Integer exceptionId, boolean approved, String reason, Integer approverId);

    /** 查询任务异常申请 */
    List<FieldTaskException> listExceptions(Integer taskId, String status);

    // ==================== 验收检查 / 统计 ====================

    /** 验收前检查：必到点、照片数量、已批准例外 */
    Map<String, Object> acceptanceCheck(Integer taskId, Integer userId);

    /** 验收历史（PASS / REJECT 记录） */
    List<FieldTaskAcceptance> listAcceptances(Integer taskId, Integer userId);

    /** 任务进度统计（按作业区、日期筛选），供 9 号概览使用 */
    Map<String, Object> taskStats(Integer areaId, String startDate, String endDate);

    /** 8 号采集状态：逐点返回是否到点、照片数、已批准例外 */
    Map<String, Object> collectionStatus(Integer taskId, Integer userId);

    /** 无人机架次管理：登记架次 */
    FieldDroneFlight addDroneFlight(Integer taskId, FieldDroneFlight flight, Integer userId);

    /** 无人机架次管理：查询架次 */
    List<FieldDroneFlight> listDroneFlights(Integer taskId, Integer userId);

    /** 无人机架次管理：修改架次 */
    FieldDroneFlight updateDroneFlight(Integer flightId, FieldDroneFlight flight, Integer userId);

    /** 无人机架次管理：删除架次 */
    void deleteDroneFlight(Integer flightId, Integer userId);

    /** 执行人接单/指派：TO_ACCEPT → TO_START（executorId=执行人, userId=操作者） */
    void accept(Integer taskId, Integer executorId, Integer userId);

    /** 开始执行：TO_START → IN_PROGRESS */
    void start(Integer taskId, Integer userId);

    /** 提交成果：IN_PROGRESS / NEED_FIX → TO_ACCEPTANCE */
    void submit(Integer taskId, Integer userId);

    /** 取消任务：任意非终态 → CANCELLED */
    void cancel(Integer taskId, String reason, Integer userId);

    /** 验收通过：TO_ACCEPTANCE → COMPLETED */
    void acceptResult(Integer taskId, Integer userId);

    /** 验收驳回：TO_ACCEPTANCE → NEED_FIX */
    void rejectResult(Integer taskId, String reason, Integer userId);

    // ==================== 样点 / 样线 ====================

    /** 新增样点（Controller 已注入 taskId 等属性） */
    FieldSurveySite addSite(FieldSurveySite site, Integer userId);

    /** 修改草稿任务下的样点/样线 */
    FieldSurveySite updateSite(FieldSurveySite site, Integer userId);

    /** 删除草稿任务下的样点/样线 */
    void deleteSite(Integer siteId, Integer userId);

    /** 查询任务下所有样点 */
    List<FieldSurveySite> listSites(Integer taskId);

    /** GPS 校验（作业区中心 5km 范围内，且落在某计划点到达半径内） */
    boolean checkGps(Integer taskId, BigDecimal lng, BigDecimal lat);

    /** 8 号到点核验：返回任务版本、点位距离、半径、精度和版本匹配等明细。 */
    Map<String, Object> verifyPoint(Integer taskId, Integer siteId, BigDecimal lng, BigDecimal lat,
                                    Integer planVersion, BigDecimal locPrecision, Integer userId);

    // ==================== 导出 ====================

    /** 导出用任务列表（不分页，支持区/分区/方式/日期/人员/物种筛选） */
    List<FieldTask> listForExport(Integer orgId, Integer areaId, Integer subAreaId, String execMethod,
                                  Integer executorId, String status,
                                  String startDate, String endDate, Integer speciesId, Integer userId);

    /** 写出任务 CSV（UTF-8 BOM 由 Controller 写入） */
    void writeTaskCsv(OutputStream os, List<FieldTask> tasks);

    // ==================== 我的任务 / 观察记录 ====================

    /** 我的任务（当前用户作为执行人） */
    PageInfo<FieldTask> listMyTasks(Integer userId, String status, int pageNum, int pageSize);

    /**
     * 提交现场观察。
     * 入参 input 至少包含经纬度；可选填写日期、数量、生境、行为、暂定物种、说明，
     * 以及定位来源、精度、手工补位原因、原始坐标与提交时任务计划版本。
     * fileIds 为已上传附件，服务端据此建立物种样本并关联本条观察（失败项由调用方补传）。
     */
    BizObservation submitObservation(Integer taskId, SysUser user, BizObservation input, List<Integer> fileIds);

    /** 定位核验详情：是否在范围内、最近计划点与距离、精度阈值 */
    Map<String, Object> locate(Integer taskId, BigDecimal lng, BigDecimal lat);

    /** 为已有观察补传附件（建立样本并关联观察），返回逐项结果 */
    BatchResult attachFiles(Integer obsId, List<Integer> fileIds, SysUser user);

    /** 查看某任务的观察记录列表 */
    List<BizObservation> listObservationsByTask(Integer taskId);

    /** 导出用观察记录列表（支持区/分区/人员/物种/日期筛选） */
    List<BizObservation> listObservationsForExport(Integer taskId, Integer orgId, Integer areaId,
                                                   Integer subAreaId, String execMethod, Integer executorId,
                                                   Integer speciesId, String startDate, String endDate,
                                                   Integer userId);

    /** 写出观察记录 CSV */
    void writeObservationCsv(OutputStream os, List<BizObservation> obs);
}
