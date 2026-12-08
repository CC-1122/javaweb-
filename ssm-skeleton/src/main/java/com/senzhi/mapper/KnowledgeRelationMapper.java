package com.senzhi.mapper;

import com.senzhi.entity.KnowledgeRelation;
import com.senzhi.entity.KnowledgeObservation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 知识关系三元组 Mapper */
public interface KnowledgeRelationMapper {
    List<KnowledgeRelation> selectList(@Param("subjectId") Integer subjectId,
                                       @Param("subjectType") String subjectType,
                                       @Param("relationType") String relationType,
                                       @Param("auditStatus") Integer auditStatus);

    KnowledgeRelation selectById(@Param("relationId") Integer relationId);

    List<KnowledgeRelation> selectPublicGraphRelations(@Param("entityId") Integer entityId);

    List<KnowledgeObservation> selectPublicGraphObservations(@Param("speciesId") Integer speciesId,
                                                              @Param("observationId") Integer observationId);

    int insert(KnowledgeRelation entity);
    int update(KnowledgeRelation entity);
    int deleteById(@Param("relationId") Integer relationId);
    int count(@Param("subjectId") Integer subjectId,
              @Param("subjectType") String subjectType);
}
