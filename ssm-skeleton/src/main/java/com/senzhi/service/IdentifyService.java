package com.senzhi.service;

import com.senzhi.entity.IdentifyTask;
import com.senzhi.entity.IdentifyResult;

import java.util.List;
import java.util.Map;

/** 识图/知音 服务 —— 覆盖课程知识点 JDBC/事务 */
public interface IdentifyService {
    /** 创建识别任务（识图或知音） */
    IdentifyTask createTask(Integer submitterId, String mediaType, String subType, Integer fileId);

    IdentifyTask getOwnedTask(Integer userId, Integer taskId);

    IdentifyResult getOwnedResult(Integer userId, Integer resultId);

    Integer askWithAttachment(Integer userId, Integer resultId, String background, String contextPath);

    void requestVerification(Integer userId, Integer resultId, String background);

    void deleteOwnedTask(Integer userId, Integer taskId);

    /** 执行识别（模拟模式：按 subType 返回对应的 mock 结果） */
    Map<String, Object> runIdentification(Integer taskId);

    /** 识别结果转观察记录（事务：task状态 + observation插入） */
    Integer convertToObservation(Integer userId, Integer resultId, String obsDate,
                                 java.math.BigDecimal lng, java.math.BigDecimal lat,
                                 String habitat, String description, String locSource,
                                 java.math.BigDecimal locPrecision);

    IdentifyTask getTask(Integer taskId);
    List<IdentifyTask> listByUser(Integer userId, String mediaType, String status, int pageNum, int pageSize);
    List<IdentifyResult> getResultsByTask(Integer taskId);
}
