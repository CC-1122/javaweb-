package com.senzhi.mapper;

import com.senzhi.entity.ExpertProfile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家资料 Mapper */
/**
 * ExpertProfileMapper —— 对应数据库 expert_profile 表（专家资料表），列表查询联 sys_user 取姓名与账号。
 * <p>SQL 实现位于 resources/mapper/ExpertProfileMapper.xml。</p>
 * <p>主要用途：专家模块，负责专家入驻资料提交、审核状态维护与专家列表展示。</p>
 * <p>作者：森知团队</p>
 */
public interface ExpertProfileMapper {
    /**
     * 按用户、审核状态、擅长领域查询专家资料（附带真实姓名与账号）。
     *
     * @param userId 关联的用户 ID，null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @param fieldDirection 擅长领域关键字（模糊匹配），null 表示不限
     * @return 专家资料列表，按主键倒序
     */
    List<ExpertProfile> selectList(@Param("userId") Integer userId,
                                   @Param("auditStatus") Integer auditStatus,
                                   @Param("fieldDirection") String fieldDirection);

    /**
     * 按主键查询专家资料。
     *
     * @param expertId 专家资料主键（expert_profile.expert_id）
     * @return 专家资料实体；不存在时返回 null
     */
    ExpertProfile selectById(@Param("expertId") Integer expertId);

    /**
     * 新增专家资料（用户首次提交入驻申请时写入）。
     *
     * @param entity 专家资料实体，含用户 ID、擅长领域、简介、资质文件与审核状态
     * @return 影响行数，1 表示成功
     */
    int insert(ExpertProfile entity);
    /**
     * 按主键动态更新专家资料（含审核相关字段）。
     *
     * @param entity 专家资料实体，按 expertId 定位
     * @return 影响行数
     */
    int update(ExpertProfile entity);
    /**
     * 专家修改资料后重置为待审核：更新资料字段，并把审核状态置 0、清空原审核意见/审核人/审核时间。
     *
     * @param entity 专家资料实体，需带 expertId 与最新资料字段
     * @return 影响行数
     */
    int resetForReview(ExpertProfile entity);
    /**
     * 按主键删除专家资料。
     *
     * @param expertId 专家资料主键
     * @return 影响行数
     */
    int deleteById(@Param("expertId") Integer expertId);
    /**
     * 统计专家资料数量（可按审核状态统计待审数量）。
     *
     * @param auditStatus 审核状态，null 表示不限
     * @return 专家条数
     */
    int count(@Param("auditStatus") Integer auditStatus);
}
