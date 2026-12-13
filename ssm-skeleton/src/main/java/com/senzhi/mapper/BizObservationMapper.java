package com.senzhi.mapper;

import com.senzhi.entity.BizObservation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 观察记录 Mapper */
/**
 * BizObservationMapper —— 对应数据库 biz_observation 表（野外观察记录表）。
 * <p>SQL 实现位于 resources/mapper/BizObservationMapper.xml。</p>
 * <p>主要用途：野外调查数据模块，负责观察记录的录入、修改、逻辑删除、审核与手工补位查询。</p>
 * <p>作者：森知团队</p>
 */
public interface BizObservationMapper {
    /**
     * 多条件查询未删除的观察记录（SQL 内已固定 deleted_flag = 0）。
     *
     * @param observerId 观察人 ID，null 表示不限
     * @param orgId 所属单位 ID，null 表示不限
     * @param taskId 所属调查任务 ID，null 表示不限
     * @param speciesId 物种 ID，null 表示不限
     * @param auditStatus 审核状态：0 待审核 / 1 通过 / 2 驳回，null 表示不限
     * @return 观察记录列表，按主键倒序
     */
    List<BizObservation> selectList(@Param("observerId") Integer observerId,
                                    @Param("orgId") Integer orgId,
                                    @Param("taskId") Integer taskId,
                                    @Param("speciesId") Integer speciesId,
                                    @Param("auditStatus") Integer auditStatus);

    /**
     * 按主键查询观察记录详情（已过滤逻辑删除的数据）。
     *
     * @param obsId 观察记录主键（biz_observation.obs_id）
     * @return 观察记录实体；不存在或已删除时返回 null
     */
    BizObservation selectById(@Param("obsId") Integer obsId);

    /**
     * AI 识别成功后回写观察记录，只写入识别场景需要的字段。
     *
     * @param entity 观察实体，含观察人、物种、日期、经纬度、定位来源等
     * @return 影响行数，1 表示成功
     */
    int insertFromIdentification(BizObservation entity);
    /**
     * 新增完整观察记录（含任务、作业区、点位、定位精度等全部字段）。
     *
     * @param entity 观察实体
     * @return 影响行数，1 表示成功
     */
    int insert(BizObservation entity);
    /**
     * 按主键动态更新观察记录（仅更新非 null 字段，并刷新 updated_at）。
     *
     * @param entity 观察实体，按 obsId 定位
     * @return 影响行数
     */
    int update(BizObservation entity);
    /**
     * 逻辑删除观察记录（deleted_flag 置 1，数据保留）。
     *
     * @param obsId 观察记录主键
     * @return 影响行数
     */
    int logicDelete(@Param("obsId") Integer obsId);
    /**
     * 统计观察记录数量（用于任务进度与个人统计）。
     *
     * @param observerId 观察人 ID，null 表示不限
     * @param taskId 调查任务 ID，null 表示不限
     * @return 记录条数
     */
    int count(@Param("observerId") Integer observerId,
              @Param("taskId") Integer taskId);

    /** 待审批的手工补位记录（可按单位过滤） */
    /**
     * 查询待审批的手工补位记录（fix_status = 1，即经纬度人工修正待审）。
     *
     * @param orgId 所属单位 ID，null 表示不限
     * @param observerId 观察人 ID，null 表示不限
     * @return 待审核的观察记录列表
     */
    List<BizObservation> selectPendingFix(@Param("orgId") Integer orgId,
                                          @Param("observerId") Integer observerId);

    /** 查询我的观察记录 */
    /**
     * 查询“我的观察记录”，按观察日期倒序。
     *
     * @param userId 当前登录用户 ID（对应 observer_id）
     * @param taskId 可选的任务过滤条件，null 表示全部
     * @return 本人的观察记录列表
     */
    List<BizObservation> selectMyObservations(@Param("userId") Integer userId,
                                              @Param("taskId") Integer taskId);
}
