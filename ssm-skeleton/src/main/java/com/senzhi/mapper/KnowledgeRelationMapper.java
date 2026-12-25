package com.senzhi.mapper;

import com.senzhi.entity.KnowledgeRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 知识关系三元组 Mapper */
/**
 * KnowledgeRelationMapper —— 对应数据库 knowledge_relation 表（知识关系三元组表）。
 * <p>SQL 实现位于 resources/mapper/KnowledgeRelationMapper.xml。</p>
 * <p>主要用途：知识图谱模块，维护“主体 - 关系 - 客体”三元组，支撑物种知识推理与展示。</p>
 * <p>作者：森知团队</p>
 */
public interface KnowledgeRelationMapper {
    /**
     * 按主体、关系类型、审核状态查询三元组。
     *
     * @param subjectId 主体实体 ID，null 表示不限
     * @param subjectType 主体实体类型，null 表示不限
     * @param relationType 关系类型（如 EATS 捕食 / LIVES_IN 栖息于），null 表示不限
     * @param auditStatus 审核状态：0 待审 / 1 通过 / 2 驳回，null 表示不限
     * @return 三元组列表
     */
    List<KnowledgeRelation> selectList(@Param("subjectId") Integer subjectId,
                                       @Param("subjectType") String subjectType,
                                       @Param("relationType") String relationType,
                                       @Param("auditStatus") Integer auditStatus);

    /**
     * 按主键查询单条三元组。
     *
     * @param relationId 三元组主键（knowledge_relation.relation_id）
     * @return 三元组实体；不存在时返回 null
     */
    KnowledgeRelation selectById(@Param("relationId") Integer relationId);

    /**
     * 新增三元组（主体 + 关系 + 客体）。
     *
     * @param entity 三元组实体，含主体、关系类型、客体与审核状态
     * @return 影响行数，1 表示成功
     */
    int insert(KnowledgeRelation entity);
    /**
     * 按主键更新三元组（关系类型、审核状态等）。
     *
     * @param entity 三元组实体，按 relationId 定位
     * @return 影响行数
     */
    int update(KnowledgeRelation entity);
    /**
     * 按主键删除三元组。
     *
     * @param relationId 三元组主键
     * @return 影响行数
     */
    int deleteById(@Param("relationId") Integer relationId);
    /**
     * 统计某个主体的三元组数量。
     *
     * @param subjectId 主体实体 ID
     * @param subjectType 主体实体类型
     * @return 三元组条数
     */
    int count(@Param("subjectId") Integer subjectId,
              @Param("subjectType") String subjectType);
}
