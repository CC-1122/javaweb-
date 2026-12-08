package com.senzhi.mapper;

import com.senzhi.entity.KnowledgeRelation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 知识关系三元组 Mapper */
public interface KnowledgeRelationMapper {
    List<KnowledgeRelation> selectList(@Param("subjectId") Integer subjectId,
                                       @Param("subjectType") String subjectType,
                                       @Param("relationType") String relationType,
                                       @Param("auditStatus") Integer auditStatus);

    KnowledgeRelation selectById(@Param("relationId") Integer relationId);

    int insert(KnowledgeRelation entity);
    int update(KnowledgeRelation entity);
    int deleteById(@Param("relationId") Integer relationId);
    int count(@Param("subjectId") Integer subjectId,
              @Param("subjectType") String subjectType);
}
