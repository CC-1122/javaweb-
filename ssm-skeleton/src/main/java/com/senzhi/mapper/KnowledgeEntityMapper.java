package com.senzhi.mapper;

import com.senzhi.entity.KnowledgeEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 知识实体 Mapper */
public interface KnowledgeEntityMapper {
    List<KnowledgeEntity> selectList(@Param("entityType") String entityType,
                                     @Param("name") String name);

    KnowledgeEntity selectById(@Param("entityId") Integer entityId);

    int insert(KnowledgeEntity entity);
    int update(KnowledgeEntity entity);
    int deleteById(@Param("entityId") Integer entityId);
    int count(@Param("entityType") String entityType);
}
