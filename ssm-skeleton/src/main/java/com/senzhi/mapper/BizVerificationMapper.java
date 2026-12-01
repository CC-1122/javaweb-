package com.senzhi.mapper;

import com.senzhi.entity.BizVerification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 专家复核 Mapper */
public interface BizVerificationMapper {
    List<BizVerification> selectList(@Param("targetType") String targetType,
                                    @Param("targetId") Integer targetId,
                                    @Param("verifierId") Integer verifierId);

    BizVerification selectById(@Param("verifyId") Integer verifyId);

    int insert(BizVerification entity);
    int update(BizVerification entity);
    int deleteById(@Param("verifyId") Integer verifyId);
    int count(@Param("targetType") String targetType,
              @Param("targetId") Integer targetId);
}
