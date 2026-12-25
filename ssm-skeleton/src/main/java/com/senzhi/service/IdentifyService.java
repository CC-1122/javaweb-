package com.senzhi.service;

import com.senzhi.entity.IdentifyTask;
import com.senzhi.entity.IdentifyResult;

import java.util.List;
import java.util.Map;

/** 识图/知音 服务 —— 覆盖课程知识点 JDBC/事务 */
// 职责：AI 识别业务——上传图片/音频后创建识别任务、执行（当前为 mock）识别、产出识别结果，并可一键转成野外观察记录。
// 调用方：IdentifyController；依赖：IdentifyTaskMapper、IdentifyResultMapper、BizObservationService/Mapper、附件服务。
// 关键规则：所有"我的"操作都带 userId 做归属校验，非本人任务/结果一律拒绝；convertToObservation 有事务边界（更新任务状态 + 插入观察记录必须同成败）。
// 作者：森知团队
public interface IdentifyService {

    /** 创建识别任务（识图或知音） */
    // 入参 submitterId：提交人用户主键；mediaType：媒体类型（IMAGE 识图 / AUDIO 知音）；subType：细分场景，决定后续 mock 结果形态。
    // 入参 fileId：已上传的附件主键；返回：新建的识别任务（状态初始为待识别）。
    IdentifyTask createTask(Integer submitterId, String mediaType, String subType, Integer fileId);

    /**
     * 查询"我的"识别任务，任务不属于当前用户时直接拒绝。
     * @param userId 当前登录用户主键
     * @param taskId 识别任务主键
     * @return 识别任务实体
     * @throws com.senzhi.common.result.BusinessException 任务不存在或不属于当前用户时抛出
     */
    IdentifyTask getOwnedTask(Integer userId, Integer taskId);

    /**
     * 查询"我的"识别结果，结果不属于当前用户时直接拒绝。
     * @param userId 当前登录用户主键
     * @param resultId 识别结果主键
     * @return 识别结果实体（含识别出的物种、置信度等）
     * @throws com.senzhi.common.result.BusinessException 结果不存在或不属于当前用户时抛出
     */
    IdentifyResult getOwnedResult(Integer userId, Integer resultId);

    /**
     * 对识别结果发起"请专家复核"：写入待复核队列并带上用户补充说明。
     * @param userId 当前登录用户主键（结果归属人）
     * @param resultId 识别结果主键
     * @param background 用户补充的背景说明，帮助专家判断
     * @throws com.senzhi.common.result.BusinessException 结果不存在、不属于该用户或重复申请时抛出
     */
    void requestVerification(Integer userId, Integer resultId, String background);

    /**
     * 删除"我的"识别任务（连同结果一并清理）。
     * @param userId 当前登录用户主键
     * @param taskId 识别任务主键
     * @throws com.senzhi.common.result.BusinessException 任务不存在或不属于当前用户时抛出
     */
    void deleteOwnedTask(Integer userId, Integer taskId);

    /** 执行识别（模拟模式：按 subType 返回对应的 mock 结果） */
    // 入参 taskId：待执行的识别任务主键；返回：Map 形式的识别结果摘要（模拟数据，不接真实模型）。
    // 副作用：更新任务状态并写入 IdentifyResult 记录。
    Map<String, Object> runIdentification(Integer taskId);

    /** 识别结果转观察记录（事务：task状态 + observation插入） */
    // 入参 userId：当前用户，用于归属校验；resultId：识别结果主键；obsDate：观察日期；lng/lat：观察点经纬度。
    // 入参 habitat/description：生境与备注；locSource/locPrecision：定位来源与精度（手工定位时必填）。
    // 返回：新生成的观察记录主键 obsId；异常：结果不存在/无权限/坐标非法时抛 BusinessException，事务整体回滚。
    Integer convertToObservation(Integer userId, Integer resultId, String obsDate,
                                 java.math.BigDecimal lng, java.math.BigDecimal lat,
                                 String habitat, String description, String locSource,
                                 java.math.BigDecimal locPrecision);

    /**
     * 按主键查询识别任务（不做归属校验，内部/已鉴权场景使用）。
     * @param taskId 识别任务主键
     * @return 识别任务实体，不存在时返回 null
     */
    IdentifyTask getTask(Integer taskId);

    /**
     * 分页查询某用户的识别任务。
     * @param userId 用户主键
     * @param mediaType 媒体类型过滤（IMAGE/AUDIO），null 表示不限
     * @param status 任务状态过滤（如 PENDING/DONE），null 表示不限
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 识别任务列表（分页由 PageHelper 在实现中控制）
     */
    List<IdentifyTask> listByUser(Integer userId, String mediaType, String status, int pageNum, int pageSize);

    /**
     * 查询某识别任务产出的全部结果。
     * @param taskId 识别任务主键
     * @return 识别结果列表（可能有多条候选），无结果时返回空列表
     */
    List<IdentifyResult> getResultsByTask(Integer taskId);
}
