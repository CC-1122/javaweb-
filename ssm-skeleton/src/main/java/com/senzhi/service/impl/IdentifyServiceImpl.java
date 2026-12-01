package com.senzhi.service.impl;

import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.*;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 识图/知音 Service 实现 —— 包含模拟识别逻辑 + 事务 */
@Service
public class IdentifyServiceImpl implements IdentifyService {

    @Autowired private IdentifyTaskMapper taskMapper;
    @Autowired private IdentifyResultMapper resultMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private BizFileMapper fileMapper;

    // mock 规则：subType -> 候选物种
    private static final Map<String, Integer> MOCK_RESULTS = new HashMap<>();
    static {
        MOCK_RESULTS.put("PLANT",  6);   // 银杏
        MOCK_RESULTS.put("ANIMAL", 1);   // 喜鹊
        MOCK_RESULTS.put("BIRD_VOICE", 2); // 树麻雀
        MOCK_RESULTS.put("INDIVIDUAL", 1);
        MOCK_RESULTS.put("DRONE_COUNT", 3);
    }

    @Override
    @Transactional
    public IdentifyTask createTask(Integer submitterId, String mediaType, String subType, Integer fileId) {
        IdentifyTask t = new IdentifyTask();
        t.setSubmitterId(submitterId);
        t.setMediaType(mediaType);
        t.setSubType(subType);
        t.setFileId(fileId);
        t.setInvokeMode("MOCK");
        t.setStatus("PENDING");
        t.setCreatedAt(LocalDateTime.now());
        taskMapper.insert(t);
        return t;
    }

    @Override
    @Transactional
    public Map<String, Object> runIdentification(Integer taskId) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException("任务不存在");
        if ("SUCCESS".equals(task.getStatus())) {
            return buildReturn(taskId);
        }

        try {
            // 1. 更新状态为 PROCESSING
            task.setStatus("PROCESSING");
            task.setStartedAt(LocalDateTime.now());
            taskMapper.update(task);

            // 2. 模拟识别：按 subType 查候选物种
            Integer speciesId = MOCK_RESULTS.get(task.getSubType());
            if (speciesId == null) {
                throw new BusinessException("未知子类型: " + task.getSubType());
            }

            // 3. 主候选
            IdentifyResult r = new IdentifyResult();
            r.setTaskId(taskId);
            r.setSpeciesId(speciesId);
            r.setScore(java.math.BigDecimal.valueOf(0.92));
            r.setRankNum(1);
            r.setSource("MOCK");
            resultMapper.insert(r);

            // 4. 次要候选（可选）
            if (!"DRONE_COUNT".equals(task.getSubType())) {
                IdentifyResult r2 = new IdentifyResult();
                r2.setTaskId(taskId);
                r2.setSpeciesId(MOCK_RESULTS.get("PLANT"));
                r2.setScore(java.math.BigDecimal.valueOf(0.45));
                r2.setRankNum(2);
                r2.setSource("MOCK");
                resultMapper.insert(r2);
            } else {
                // 无人机计数：individualId 写数量
                r.setIndividualId("12");
                r.setScore(java.math.BigDecimal.valueOf(0.85));
                resultMapper.update(r);
            }

            // 5. 更新任务 SUCCESS
            task.setStatus("SUCCESS");
            task.setFinishedAt(LocalDateTime.now());
            taskMapper.update(task);

        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setFinishedAt(LocalDateTime.now());
            task.setErrorMsg(e.getMessage());
            taskMapper.update(task);
            throw new BusinessException("识别失败: " + e.getMessage());
        }
        return buildReturn(taskId);
    }

    private Map<String, Object> buildReturn(Integer taskId) {
        Map<String, Object> m = new HashMap<>();
        m.put("task", taskMapper.selectById(taskId));
        m.put("results", resultMapper.selectList(taskId, null));
        m.put("note", "此为模拟识别结果（MOCK）");
        return m;
    }

    @Override
    @Transactional
    public Integer convertToObservation(Integer userId, Integer resultId, String obsDate,
                                          java.math.BigDecimal lng, java.math.BigDecimal lat,
                                          String habitat, String description) {
        IdentifyResult result = resultMapper.selectById(resultId);
        if (result == null) throw new BusinessException("识别结果不存在");

        BizObservation obs = new BizObservation();
        obs.setObserverId(userId);
        obs.setSpeciesId(result.getSpeciesId());
        obs.setObsDate(java.time.LocalDate.parse(obsDate));
        obs.setLng(lng);
        obs.setLat(lat);
        obs.setLocSource("MANUAL");
        obs.setHabitat(habitat);
        obs.setDescription(description);
        obs.setAuditStatus(0);
        obs.setCreatedAt(LocalDateTime.now());
        obsMapper.insert(obs);
        return obs.getObsId();
    }

    @Override
    public IdentifyTask getTask(Integer taskId) {
        return taskMapper.selectById(taskId);
    }

    @Override
    public List<IdentifyTask> listByUser(Integer userId, String status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return taskMapper.selectList(userId, null, null, status);
    }

    @Override
    public List<IdentifyResult> getResultsByTask(Integer taskId) {
        return resultMapper.selectList(taskId, null);
    }
}
