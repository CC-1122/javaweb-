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
// 职责：串联野外调查任务的完整生命周期——建任务、定计划点位、分派人员、现场采集（样点/观察/无人机）、异常审批、成果提交与验收、导出。
// 调用方：TaskController、TaskPlanController、TaskExceptionController、ExportController、OverviewService（任务统计）；依赖：FieldTask 与 FieldTaskPlanSnapshot/PlanPoint 等 Mapper、OrgService、NotificationService、SampleService。
// 关键规则：任务状态机 DRAFT→TO_ACCEPT→TO_START→IN_PROGRESS→TO_ACCEPTANCE→COMPLETED（另有 NEED_FIX 返工、CANCELLED 取消）；发布时在同一事务内锁定边界/点位/材料要求生成计划快照，改点位必须 reopenPlan 并升版；所有写操作都带 userId 做归属与数据范围校验。
// 作者：森知团队
public interface TaskService {

    // ==================== 基础 CRUD ====================

    /** 创建任务（Controller 已注入属性 + userId 用于审计） */
    // 入参 task：任务实体（名称、单位、作业区、起止时间、执行方式等）；userId：创建人，用于权限校验与 created_by 审计。
    // 返回：落库后的任务（status=DRAFT，versionNo 初始为 1）；异常：必填项缺失、无权限时抛 BusinessException。
    FieldTask create(FieldTask task, Integer userId);

    /** 分页查询任务列表（orgId / executorId / status 过滤） */
    // 入参 orgId：单位过滤；executorId：执行人过滤；status：任务状态过滤；三者均可为 null 表示不限；pageNum/pageSize：分页参数。
    // 返回：分页任务列表；说明：不做数据权限过滤，需要按账号范围过滤请用 listForUser。
    PageInfo<FieldTask> list(Integer orgId, Integer executorId, String status,
                             int pageNum, int pageSize);

    /** 查询任务详情 */
    // 入参 taskId：任务主键；返回：任务实体，不存在时抛 BusinessException("任务不存在")；本方法不做权限校验。
    FieldTask getById(Integer taskId);

    /** 更新任务（仅 DRAFT 状态可修改） */
    // 入参 task：待更新字段，taskId 必填；userId：操作者，需具备该任务的管理权限。
    // 异常：任务不存在、非草稿状态、无权限时抛 BusinessException；已发布的任务需先 reopenPlan 退回草稿才能改。
    void update(FieldTask task, Integer userId);

    /** 校验任务可见范围；manage=true 时还要求本单位管理权限。 */
    // 实现说明：管理员直接放行；其他角色要求任务所属单位与本人单位一致，manage=true 时还要求 ORG_MGR 角色。
    // 异常：任务不存在或无权访问时抛 BusinessException(403)；本方法无返回值，只做拦截。
    void checkTaskAccess(Integer taskId, Integer userId, boolean manage);

    /**
     * 删除任务（仅草稿可删，执行中的数据需先取消）。
     * @param taskId 任务主键
     * @param userId 操作者，需具备该任务的管理权限
     * @throws com.senzhi.common.result.BusinessException 任务不存在、状态不允许删除、无权限时抛出
     */
    void deleteTask(Integer taskId, Integer userId);

    /** 将任务列表限制在当前账号的数据范围内。 */
    // 入参 orgId/executorId/status：过滤条件，均可为 null；userId：当前登录用户。
    // 数据范围：ADMIN/SUPER_ADMIN 看全平台，ORG_MGR 看本单位，普通成员只看自己参与/被分派的任务。
    PageInfo<FieldTask> listForUser(Integer orgId, Integer executorId, String status,
                                    int pageNum, int pageSize, Integer userId);

    // ==================== 状态流转 ====================

    /** 发布任务：DRAFT/TO_ACCEPT → TO_ACCEPT；同一事务内锁定边界、点位和材料要求生成计划快照 */
    // 入参 taskId：任务主键；operatorId：发布人（需管理权限）。
    // 副作用：写入 FieldTaskPlanSnapshot + 快照点位，任务状态变为 TO_ACCEPT 且 planVersion 升版；异常：任务不存在、无点位、状态不允许时抛 BusinessException，事务整体回滚。
    void publish(Integer taskId, Integer operatorId);

    /** 重开计划：TO_ACCEPT → DRAFT，允许修改点位后重新发布并自动升版。 */
    // 入参 taskId：任务主键；userId：操作者（需管理权限）；异常：不是待接单状态、已有采集数据、无权限时抛 BusinessException。
    void reopenPlan(Integer taskId, Integer userId);

    /** 查询任务最新计划快照（含发布时锁定的边界与材料要求） */
    // 入参 taskId：任务主键；返回：最新一版快照，未发布过时返回 null。
    FieldTaskPlanSnapshot getLatestPlan(Integer taskId);

    /** 查询快照下的计划点/样线 */
    // 入参 snapshotId：计划快照主键；返回：该快照下锁定的全部计划点位与样线列表。
    List<FieldTaskPlanPoint> listPlanPoints(Integer snapshotId);

    // ==================== 分派 ====================

    /** 分派任务：指定负责人/执行人，并写入分派历史 */
    // 入参 taskId：任务主键；leaderId：负责人；executorId：现场执行人；note：分派说明；operatorId：操作人（需管理权限）。
    // 副作用：更新任务上的负责人/执行人并追加一条 FieldTaskAssignment 历史、给执行人发通知；异常：人员不属于该单位时抛 BusinessException。
    void assign(Integer taskId, Integer leaderId, Integer executorId, String note, Integer operatorId);

    /** 查询分派历史 */
    // 入参 taskId：任务主键；返回：按时间倒序的分派记录（谁在什么时候把任务分给了谁、附言）。
    List<FieldTaskAssignment> listAssignments(Integer taskId);

    /** 查询任务所属单位内可选执行人（纯 WORKER 账号） */
    List<OrgMember> listEligibleExecutors(Integer taskId, Integer operatorId);

    // ==================== 异常审批 ====================

    /** 作业人员提交手工补位/漏点申请 */
    // 入参 taskId：任务主键；siteId：涉及的样点/计划点；userId：申请人；exceptionType：异常类型（手工补位/漏点等）。
    // 入参 reason：申请理由；originalLng/originalLat：原计划坐标；correctedLng/correctedLat：实际坐标。
    // 返回：新建的异常申请（状态待审批）；异常：任务状态不允许、坐标非法时抛 BusinessException。
    FieldTaskException submitException(Integer taskId, Integer siteId, Integer userId,
                                       String exceptionType, String reason,
                                       BigDecimal originalLng, BigDecimal originalLat,
                                       BigDecimal correctedLng, BigDecimal correctedLat);

    /** 管理者审批异常申请 */
    // 入参 exceptionId：异常申请主键；approved：true 通过 / false 驳回；reason：审批意见；approverId：审批人。
    // 副作用：更新申请状态并通知申请人；通过后该申请可作为该点位"已批准例外"参与验收计算。
    void approveException(Integer exceptionId, boolean approved, String reason, Integer approverId);

    /** 查询任务异常申请 */
    // 入参 taskId：任务主键；status：申请状态过滤（如 PENDING/APPROVED/REJECTED），null 表示全部；返回：异常申请列表。
    List<FieldTaskException> listExceptions(Integer taskId, String status);

    // ==================== 验收检查 / 统计 ====================

    /** 验收前检查：必到点、照片数量、已批准例外 */
    // 入参 taskId：任务主键；userId：验收人（需管理权限）；返回：检查结果 Map（必到点总数/已到点数/缺照片点/通过与否等）。
    Map<String, Object> acceptanceCheck(Integer taskId, Integer userId);

    /** 验收历史（PASS / REJECT 记录） */
    // 入参 taskId：任务主键；userId：当前用户（用于权限校验）；返回：历次验收结论与意见，按时间倒序。
    List<FieldTaskAcceptance> listAcceptances(Integer taskId, Integer userId);

    /** 任务进度统计（按作业区、日期筛选），供 9 号概览使用 */
    // 入参 areaId：作业区过滤，null 表示不限；startDate/endDate：任务日期区间，null 表示不限；返回：任务数、完成率、各状态数量等指标。
    Map<String, Object> taskStats(Integer areaId, String startDate, String endDate);

    /** 8 号采集状态：逐点返回是否到点、照片数、已批准例外 */
    // 入参 taskId：任务主键；userId：当前用户（用于权限校验）；返回：每个计划点的采集明细与整体完成度。
    Map<String, Object> collectionStatus(Integer taskId, Integer userId);

    /** 无人机架次管理：登记架次 */
    // 入参 taskId：所属任务；flight：架次信息（起飞时间、航线、覆盖面积等）；userId：操作者。
    // 返回：落库后的架次（带 flightId）；异常：任务状态不允许、参数非法时抛 BusinessException。
    FieldDroneFlight addDroneFlight(Integer taskId, FieldDroneFlight flight, Integer userId);

    /** 无人机架次管理：查询架次 */
    // 入参 taskId：任务主键；userId：当前用户（用于权限校验）；返回：该任务下的全部架次记录。
    List<FieldDroneFlight> listDroneFlights(Integer taskId, Integer userId);

    /** 无人机架次管理：修改架次 */
    // 入参 flightId：架次主键；flight：待更新字段；userId：操作者（需有权限）；返回：更新后的架次。
    FieldDroneFlight updateDroneFlight(Integer flightId, FieldDroneFlight flight, Integer userId);

    /** 无人机架次管理：删除架次 */
    // 入参 flightId：架次主键；userId：操作者（需有权限）；异常：架次不存在或无权限时抛 BusinessException。
    void deleteDroneFlight(Integer flightId, Integer userId);

    /** 执行人接单/指派：TO_ACCEPT → TO_START（executorId=执行人, userId=操作者） */
    // 入参 taskId：任务主键；executorId：接单的执行人；userId：操作者（可能是管理员代接，也可能是执行人本人）。
    // 异常：任务不是待接单状态、执行人未指派给该任务时抛 BusinessException。
    void accept(Integer taskId, Integer executorId, Integer userId);

    /** 开始执行：TO_START → IN_PROGRESS */
    // 入参 taskId：任务主键；userId：当前用户（须为该任务执行人）；异常：状态不是待开始、非执行人时抛 BusinessException。
    void start(Integer taskId, Integer userId);

    /** 提交成果：IN_PROGRESS / NEED_FIX → TO_ACCEPTANCE */
    // 入参 taskId：任务主键；userId：当前用户（执行人）；副作用：状态置为待验收并记录提交时间；异常：状态不允许时抛出。
    void submit(Integer taskId, Integer userId);

    /** 取消任务：任意非终态 → CANCELLED */
    // 入参 taskId：任务主键；reason：取消原因（必填，写入任务与分派历史）；userId：操作者（需管理权限）。
    // 异常：任务已完成/已取消时抛 BusinessException。
    void cancel(Integer taskId, String reason, Integer userId);

    /** 验收通过：TO_ACCEPTANCE → COMPLETED */
    // 入参 taskId：任务主键；userId：验收人（需管理权限）；副作用：写入 PASS 验收记录、状态置为已完成并通知执行人。
    void acceptResult(Integer taskId, Integer userId);

    /** 验收驳回：TO_ACCEPTANCE → NEED_FIX */
    // 入参 taskId：任务主键；reason：驳回原因（必填）；userId：验收人；副作用：写入 REJECT 验收记录、任务退回返工。
    void rejectResult(Integer taskId, String reason, Integer userId);

    // ==================== 样点 / 样线 ====================

    /** 新增样点（Controller 已注入 taskId 等属性） */
    // 入参 site：样点/样线实体（类型、经纬度、名称等）；userId：操作者，需对任务有管理权限且任务处于草稿状态。
    // 返回：落库后的样点；异常：任务非草稿、坐标超出作业区、无权限时抛 BusinessException。
    FieldSurveySite addSite(FieldSurveySite site, Integer userId);

    /** 修改草稿任务下的样点/样线 */
    // 入参 site：含 siteId 的样点实体；userId：操作者；异常：任务已发布、样点不存在、无权限时抛 BusinessException。
    FieldSurveySite updateSite(FieldSurveySite site, Integer userId);

    /** 删除草稿任务下的样点/样线 */
    // 入参 siteId：样点主键；userId：操作者；异常：任务已发布、样点不存在、无权限时抛 BusinessException。
    void deleteSite(Integer siteId, Integer userId);

    /** 查询任务下所有样点 */
    // 入参 taskId：任务主键；返回：任务下全部样点/样线，无数据时返回空列表。
    List<FieldSurveySite> listSites(Integer taskId);

    /** GPS 校验（作业区中心 5km 范围内，且落在某计划点到达半径内） */
    // 入参 taskId：任务主键；lng/lat：待校验坐标；返回：true 表示坐标合法（在作业区范围内且命中计划点半径），false 表示不符。
    boolean checkGps(Integer taskId, BigDecimal lng, BigDecimal lat);

    /** 8 号到点核验：返回任务版本、点位距离、半径、精度和版本匹配等明细。 */
    // 入参 taskId：任务主键；siteId：被核验的计划点；lng/lat：实际到点坐标；planVersion：前端使用的计划版本号；locPrecision：定位精度（米）。
    // 入参 userId：当前用户（执行人）；返回：核验明细 Map（是否通过、距离、半径、精度阈值、版本是否匹配等）。
    Map<String, Object> verifyPoint(Integer taskId, Integer siteId, BigDecimal lng, BigDecimal lat,
                                    Integer planVersion, BigDecimal locPrecision, Integer userId);

    // ==================== 导出 ====================

    /** 导出用任务列表（不分页，支持区/分区/方式/日期/人员/物种筛选） */
    // 入参 orgId/areaId/subAreaId：单位、作业区、分区过滤；execMethod：执行方式；executorId：执行人；status：任务状态。
    // 入参 startDate/endDate：日期区间；speciesId：按采集到的物种过滤；userId：当前用户，决定数据范围。
    // 返回：导出用的任务列表（不落库，供 writeTaskCsv 输出）。
    List<FieldTask> listForExport(Integer orgId, Integer areaId, Integer subAreaId, String execMethod,
                                  Integer executorId, String status,
                                  String startDate, String endDate, Integer speciesId, Integer userId);

    /** 写出任务 CSV（UTF-8 BOM 由 Controller 写入） */
    // 入参 os：输出流（由 Controller 负责关闭）；tasks：待导出的任务列表；效果：按固定表头写出 CSV 行。
    void writeTaskCsv(OutputStream os, List<FieldTask> tasks);

    // ==================== 我的任务 / 观察记录 ====================

    /** 我的任务（当前用户作为执行人） */
    // 入参 userId：当前用户；status：状态过滤，null 表示全部；pageNum/pageSize：分页参数；返回：分页后"可作为执行人处理"的任务列表。
    PageInfo<FieldTask> listMyTasks(Integer userId, String status, int pageNum, int pageSize);

    /**
     * 提交现场观察。
     * 入参 input 至少包含经纬度；可选填写日期、数量、生境、行为、暂定物种、说明，
     * 以及定位来源、精度、手工补位原因、原始坐标与提交时任务计划版本。
     * fileIds 为已上传附件，服务端据此建立物种样本并关联本条观察（失败项由调用方补传）。
     * <p>异常：任务不是执行中/返工状态、坐标缺失或超出允许范围、定位精度不合格时抛 BusinessException。</p>
     * <p>返回：新建的观察记录（含 observationId、定位校验结果），附件失败明细通过 attachFiles 的 BatchResult 反馈。</p>
     */
    BizObservation submitObservation(Integer taskId, SysUser user, BizObservation input, List<Integer> fileIds);

    /** 定位核验详情：是否在范围内、最近计划点与距离、精度阈值 */
    // 入参 taskId：任务主键；lng/lat：待核验坐标；返回：核验明细 Map（是否在范围、最近计划点、距离、允许半径等），只读不落库。
    Map<String, Object> locate(Integer taskId, BigDecimal lng, BigDecimal lat);

    /** 为已有观察补传附件（建立样本并关联观察），返回逐项结果 */
    // 入参 obsId：观察记录主键；fileIds：本次补传的附件主键集合；user：当前用户（执行人）。
    // 返回：BatchResult（成功数与失败项原因），调用方可据此让用户重传。
    BatchResult attachFiles(Integer obsId, List<Integer> fileIds, SysUser user);

    /** 查看某任务的观察记录列表 */
    // 入参 taskId：任务主键；返回：该任务下全部观察记录（含物种、坐标、采集时间、附件），无数据时返回空列表。
    List<BizObservation> listObservationsByTask(Integer taskId);

    /** 导出用观察记录列表（支持区/分区/人员/物种/日期筛选） */
    // 入参 taskId：限定任务；orgId/areaId/subAreaId：单位与作业区、分区；execMethod：执行方式；executorId：执行人。
    // 入参 speciesId：物种过滤；startDate/endDate：日期区间；userId：当前用户，决定数据范围；返回：导出用的观察记录列表。
    List<BizObservation> listObservationsForExport(Integer taskId, Integer orgId, Integer areaId,
                                                   Integer subAreaId, String execMethod, Integer executorId,
                                                   Integer speciesId, String startDate, String endDate,
                                                   Integer userId);

    /** 写出观察记录 CSV */
    // 入参 os：输出流（由调用方关闭）；obs：待导出的观察记录；效果：按固定表头逐行写出 CSV。
    void writeObservationCsv(OutputStream os, List<BizObservation> obs);
}
