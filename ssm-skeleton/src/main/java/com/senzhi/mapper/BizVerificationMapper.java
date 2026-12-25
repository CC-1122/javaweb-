package com.senzhi.mapper;

import com.senzhi.entity.BizVerification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家复核 Mapper */
/**
 * BizVerificationMapper —— 对应数据库 biz_verification 表（专家复核记录表），复核人信息来自 sys_user 表。
 * <p>SQL 实现位于 resources/mapper/BizVerificationMapper.xml。</p>
 * <p>主要用途：专家复核模块，记录专家对识别结果/观察记录的复核意见与结论。</p>
 * <p>作者：森知团队</p>
 */
public interface BizVerificationMapper {
    /**
     * 按复核对象、复核人查询复核记录。
     *
     * @param targetType 复核对象类型（如 IDENTIFY_RESULT、OBSERVATION），null 表示不限
     * @param targetId 复核对象主键，null 表示不限
     * @param verifierId 复核专家 ID（sys_user.user_id），null 表示不限
     * @return 复核记录列表
     */
    List<BizVerification> selectList(@Param("targetType") String targetType,
                                    @Param("targetId") Integer targetId,
                                    @Param("verifierId") Integer verifierId);

    /**
     * 按主键查询一条复核记录。
     *
     * @param verifyId 复核记录主键（biz_verification.verify_id）
     * @return 复核实体；不存在时返回 null
     */
    BizVerification selectById(@Param("verifyId") Integer verifyId);

    /**
     * 新增复核记录（专家提交复核结论时写入）。
     *
     * @param entity 复核实体，含对象类型、对象 ID、复核人、结论
     * @return 影响行数，1 表示成功
     */
    int insert(BizVerification entity);
    /**
     * 按主键更新复核记录（结论、备注等）。
     *
     * @param entity 复核实体，按 verifyId 定位
     * @return 影响行数
     */
    int update(BizVerification entity);
    /**
     * 按主键删除复核记录。
     *
     * @param verifyId 复核记录主键
     * @return 影响行数
     */
    int deleteById(@Param("verifyId") Integer verifyId);
    /**
     * 统计某个业务对象被复核的次数。
     *
     * @param targetType 复核对象类型
     * @param targetId 复核对象主键
     * @return 复核条数
     */
    int count(@Param("targetType") String targetType,
              @Param("targetId") Integer targetId);
}
