package com.senzhi.mapper;

import com.senzhi.entity.ObservationView;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 观察记录列表查询（联表展示名称） */
/**
 * ObservationQueryMapper —— 对应数据库 biz_observation 表，并联 biz_species、field_task、sys_user 表。
 * <p>SQL 实现位于 resources/mapper/ObservationQueryMapper.xml。</p>
 * <p>主要用途：观察记录展示模块，提供带物种名、任务名、观察者名的只读列表查询（不涉及写操作）。</p>
 * <p>作者：森知团队</p>
 */
public interface ObservationQueryMapper {

    /**
     * 联表查询观察记录列表，返回带名称字段的展示对象（ObservationView）。
     *
     * @param observerId 观察人 ID，null 表示不限
     * @param taskId 任务 ID，null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @param keyword 物种名等关键字（模糊匹配），null 表示不限
     * @param orgId 所属单位 ID，null 表示不限
     * @return 观察记录展示对象列表
     */
    List<ObservationView> selectViewList(@Param("observerId") Integer observerId,
                                         @Param("taskId") Integer taskId,
                                         @Param("auditStatus") Integer auditStatus,
                                         @Param("keyword") String keyword,
                                         @Param("orgId") Integer orgId);

    /**
     * 按主键查询观察记录展示详情（带物种名、任务名、观察者名）。
     *
     * @param obsId 观察记录主键（biz_observation.obs_id）
     * @return 展示对象；不存在时返回 null
     */
    ObservationView selectViewById(@Param("obsId") Integer obsId);
}
