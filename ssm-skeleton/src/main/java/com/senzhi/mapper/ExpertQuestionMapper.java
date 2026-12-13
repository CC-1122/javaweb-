package com.senzhi.mapper;

import com.senzhi.entity.ExpertQuestion;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家问题 Mapper */
/**
 * ExpertQuestionMapper —— 对应数据库 expert_question 表（专家咨询问题表）。
 * <p>SQL 实现位于 resources/mapper/ExpertQuestionMapper.xml。</p>
 * <p>主要用途：专家咨询模块，负责提问、分派专家、答复状态流转与问题列表查询。</p>
 * <p>作者：森知团队</p>
 */
public interface ExpertQuestionMapper {
    /**
     * 按提问人、专家、状态、公开标记、关键字查询问题。
     *
     * @param askerId 提问人 ID，null 表示不限
     * @param expertId 被分派的专家 ID，null 表示不限
     * @param status 问题状态（待分派/已分派/已答复/已关闭），null 表示不限
     * @param isPublic 是否公开：1 公开可见 / 0 仅提问人可见，null 表示不限
     * @param keyword 标题、问题背景或问题编号关键字（模糊匹配），null 表示不限
     * @return 问题列表，按主键倒序
     */
    List<ExpertQuestion> selectList(@Param("askerId") Integer askerId,
                                    @Param("expertId") Integer expertId,
                                    @Param("status") String status,
                                    @Param("isPublic") Integer isPublic,
                                    @Param("keyword") String keyword);

    /**
     * 按主键查询问题详情。
     *
     * @param qId 问题主键（expert_question.q_id）
     * @return 问题实体；不存在时返回 null
     */
    ExpertQuestion selectById(@Param("qId") Integer qId);

    /**
     * 新增提问（回填自增主键）。
     *
     * @param entity 问题实体，含问题编号、提问人、标题、背景、状态
     * @return 影响行数，1 表示成功
     */
    int insert(ExpertQuestion entity);
    /**
     * 按主键动态更新问题（分派专家、状态、关闭时间等）。
     *
     * @param entity 问题实体，按 qId 定位
     * @return 影响行数
     */
    int update(ExpertQuestion entity);
    /**
     * 清空问题的专家分派信息（取消分派，回到待分派状态）。
     *
     * @param qId 问题主键
     * @return 影响行数
     */
    int clearAssignment(@Param("qId") Integer qId);
    /**
     * 按主键删除问题。
     *
     * @param qId 问题主键
     * @return 影响行数
     */
    int deleteById(@Param("qId") Integer qId);
    /**
     * 统计问题数量（可统计某专家的待答复数）。
     *
     * @param expertId 专家 ID，null 表示不限
     * @param status 问题状态，null 表示不限
     * @return 问题条数
     */
    int count(@Param("expertId") Integer expertId,
              @Param("status") String status);

    /** 按专家查询问题 */
    /**
     * 查询分派给某个专家的全部问题，按主键倒序。
     *
     * @param expertId 专家 ID
     * @return 问题列表
     */
    List<ExpertQuestion> selectByExpertId(@Param("expertId") Integer expertId);
}
