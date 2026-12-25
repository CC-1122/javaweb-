package com.senzhi.mapper;

import com.senzhi.entity.KnowledgeEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 知识实体 Mapper */
/**
 * KnowledgeEntityMapper —— 对应数据库 knowledge_entity 表（知识图谱实体表）。
 * <p>SQL 实现位于 resources/mapper/KnowledgeEntityMapper.xml。</p>
 * <p>主要用途：知识图谱模块，维护物种、生境、地区等实体节点，是知识关系三元组的端点。</p>
 * <p>作者：森知团队</p>
 */
public interface KnowledgeEntityMapper {
    /**
     * 按实体类型、名称查询知识实体。
     *
     * @param entityType 实体类型（如 SPECIES 物种 / HABITAT 生境），null 表示不限
     * @param name 实体名称关键字（模糊匹配），null 表示不限
     * @return 知识实体列表
     */
    List<KnowledgeEntity> selectList(@Param("entityType") String entityType,
                                     @Param("name") String name);

    /**
     * 按主键查询知识实体。
     *
     * @param entityId 实体主键（knowledge_entity.entity_id）
     * @return 实体对象；不存在时返回 null
     */
    KnowledgeEntity selectById(@Param("entityId") Integer entityId);

    /**
     * 新增知识实体。
     *
     * @param entity 实体对象，含类型、名称、别名等
     * @return 影响行数，1 表示成功
     */
    int insert(KnowledgeEntity entity);
    /**
     * 按主键更新知识实体。
     *
     * @param entity 实体对象，按 entityId 定位
     * @return 影响行数
     */
    int update(KnowledgeEntity entity);
    /**
     * 按主键删除知识实体。
     *
     * @param entityId 实体主键
     * @return 影响行数
     */
    int deleteById(@Param("entityId") Integer entityId);
    /**
     * 统计某类知识实体的数量。
     *
     * @param entityType 实体类型，null 表示不限
     * @return 实体条数
     */
    int count(@Param("entityType") String entityType);
}
