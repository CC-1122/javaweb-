package com.senzhi.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.pagehelper.PageHelper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.IdentifyService;
import com.senzhi.service.NotificationService;
import com.senzhi.service.SampleService;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 识图/知音 Service：模拟识别与图鉴候选关联。 */
@Service
public class IdentifyServiceImpl implements IdentifyService {
    private static final Logger LOG = LoggerFactory.getLogger(IdentifyServiceImpl.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private IdentifyTaskMapper taskMapper;
    @Autowired private IdentifyResultMapper resultMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private BizFileMapper fileMapper;
    @Autowired private ExpertProfileMapper expertProfileMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private BizVerificationMapper verificationMapper;
    @Autowired private SampleService sampleService;
    @Autowired private SysUserService userService;

    private static final Set<String> IMAGE_TYPES = new HashSet<String>(
            Arrays.asList("PLANT", "ANIMAL", "INDIVIDUAL", "DRONE_COUNT"));

    @Override
    @Transactional
    public IdentifyTask createTask(Integer submitterId, String mediaType, String subType, Integer fileId) {
        if (fileId == null) throw new BusinessException("请先上传识别文件");
        BizFile file = fileMapper.selectById(fileId);
        if (file == null) throw new BusinessException("上传文件不存在");
        if (!submitterId.equals(file.getUploaderId())) {
            throw new BusinessException(403, "只能使用本人上传的文件创建识别任务");
        }
        boolean imageTask = IMAGE_TYPES.contains(subType);
        if (!imageTask && !"BIRD_VOICE".equals(subType)) {
            throw new BusinessException("不支持的识别任务类型");
        }
        String expectedMedia = imageTask ? "IMAGE" : "AUDIO";
        if (!expectedMedia.equals(mediaType) || !expectedMedia.equals(file.getFileType())) {
            throw new BusinessException("文件介质与识别任务类型不匹配");
        }

        IdentifyTask task = new IdentifyTask();
        task.setSubmitterId(submitterId);
        task.setMediaType(expectedMedia);
        task.setSubType(subType);
        task.setFileId(fileId);
        task.setInvokeMode("MOCK");
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        taskMapper.insert(task);
        return task;
    }

    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public Map<String, Object> runIdentification(Integer taskId) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "任务不存在");
        if ("SUCCESS".equals(task.getStatus())) return buildReturn(taskId);
        if (!"PENDING".equals(task.getStatus()) && !"FAILED".equals(task.getStatus())) {
            throw new BusinessException("当前任务状态不允许重复执行");
        }

        if (taskMapper.claimForInference(taskId) != 1) {
            throw new BusinessException("任务已被执行，请刷新识别历史");
        }
        task.setStartedAt(null); // 开始时间已由数据库在领取任务时写入
        // 保留领取状态和行锁，失败时仅回滚本次识别产生的写入。
        TransactionStatus transaction = TransactionAspectSupport.currentTransactionStatus();
        Object checkpoint = transaction.createSavepoint();
        try {
            List<IdentifyResult> rows = mockResults(task.getSubType());
            resultMapper.deleteByTaskId(taskId);
            for (IdentifyResult result : rows) {
                result.setTaskId(taskId);
                if (result.getSpeciesId() != null) {
                    ObjectNode annotation = annotationOf(result);
                    annotation.putNull("observationId");
                    result.setAnnotJson(annotation.toString());
                }
                resultMapper.insert(result);
            }
            task.setStatus("SUCCESS");
            task.setFinishedAt(LocalDateTime.now());
            task.setErrorMsg(null);
            taskMapper.update(task);
            return buildReturn(taskId);
        } catch (RuntimeException e) {
            transaction.rollbackToSavepoint(checkpoint);
            BusinessException failure;
            if (e instanceof BusinessException) {
                failure = (BusinessException) e;
            } else {
                LOG.error("识别任务执行失败，任务编号 " + taskId, e);
                failure = new BusinessException(500, "识别执行失败，请在识别历史中重试");
            }
            task.setStatus("FAILED");
            task.setFinishedAt(LocalDateTime.now());
            String message = failure.getMessage();
            task.setErrorMsg(message == null ? "识别失败" : message.substring(0, Math.min(500, message.length())));
            taskMapper.update(task);
            throw failure;
        } finally {
            transaction.releaseSavepoint(checkpoint);
        }
    }

    private List<IdentifyResult> mockResults(String type) {
        List<IdentifyResult> rows = new ArrayList<>();
        if ("DRONE_COUNT".equals(type)) {
            IdentifyResult count = mockResult(1);
            count.setIndividualId("2");
            count.setAnnotJson("{\"count\":2,\"boxes\":["
                    + "{\"x\":0.18,\"y\":0.22,\"width\":0.08,\"height\":0.11},"
                    + "{\"x\":0.57,\"y\":0.43,\"width\":0.09,\"height\":0.12}]}");
            rows.add(count);
            return rows;
        }

        boolean plant = "PLANT".equals(type);
        List<BizSpecies> candidates = speciesMapper.selectList(null, plant ? "PLANT" : "ANIMAL", null, 1);
        if (candidates.isEmpty()) throw new BusinessException("物种库暂无可用于模拟识别的资料");
        List<String> preferred = plant ? Arrays.asList("银杏", "构树")
                : "BIRD_VOICE".equals(type) ? Arrays.asList("树麻雀", "喜鹊") : Arrays.asList("喜鹊", "树麻雀");
        List<BizSpecies> ordered = new ArrayList<>(candidates);
        ordered.sort(java.util.Comparator.comparingInt(species -> {
            int index = preferred.indexOf(species.getCnName());
            return index < 0 ? preferred.size() : index;
        }));
        boolean individual = "INDIVIDUAL".equals(type);
        int limit = Math.min(ordered.size(), individual ? 1 : 2);
        for (int i = 0; i < limit; i++) {
            IdentifyResult row = mockResult(i + 1);
            row.setSpeciesId(ordered.get(i).getSpeciesId());
            row.setScore(BigDecimal.valueOf(i == 0 ? 0.92 : 0.45));
            if (individual) row.setIndividualId("MOCK-001");
            rows.add(row);
        }
        return rows;
    }

    private IdentifyResult mockResult(int rank) {
        IdentifyResult row = new IdentifyResult();
        row.setRankNum(rank);
        row.setSource("MOCK");
        row.setReviewStatus("NOT_REQUESTED");
        return row;
    }

    private Map<String, Object> buildReturn(Integer taskId) {
        Map<String, Object> data = new HashMap<String, Object>();
        IdentifyTask task = taskMapper.selectById(taskId);
        data.put("task", task);
        data.put("results", getResultsByTask(taskId));
        data.put("note", "MOCK".equals(task.getInvokeMode()) ? "模拟识别结果（MOCK），仅供流程演示" : "本地模型结果，候选分值仅供比对");
        return data;
    }

    @Override
    public IdentifyTask getOwnedTask(Integer userId, Integer taskId) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "识别任务不存在");
        if (!userId.equals(task.getSubmitterId())) {
            throw new BusinessException(403, "只能查看本人的识别任务");
        }
        return task;
    }

    @Override
    public IdentifyResult getOwnedResult(Integer userId, Integer resultId) {
        IdentifyResult result = resultMapper.lockResult(resultId);
        if (result == null) throw new BusinessException(404, "识别结果不存在");
        getOwnedTask(userId, result.getTaskId());
        return result;
    }

    @Override
    @Transactional
    public void requestVerification(Integer userId, Integer resultId, String background) {
        IdentifyResult result = getOwnedResult(userId, resultId);
        if (verificationMapper.count("IDENTIFY", resultId) > 0
                || "COMPLETED".equals(result.getReviewStatus())) {
            throw new BusinessException("该结果已有专家复核结论");
        }
        if ("PENDING".equals(result.getReviewStatus())) {
            throw new BusinessException("专家复核申请已提交，请勿重复操作");
        }
        if (background != null && background.length() > 2000) {
            throw new BusinessException("观察背景不能超过 2000 个字符");
        }
        result.setReviewStatus("PENDING");
        result.setReviewBackground(background == null ? null : background.trim());
        result.setReviewRequestedAt(LocalDateTime.now());
        resultMapper.update(result);
        List<ExpertProfile> experts = expertProfileMapper.selectList(null, 1, null);
        for (ExpertProfile expert : experts) {
            notificationService.send(expert.getUserId(), "有新的识别结果等待复核，结果编号 #" + resultId,
                    "IDENTIFY", resultId);
        }
    }

    @Override
    @Transactional
    public void deleteOwnedTask(Integer userId, Integer taskId) {
        // 和领取任务的 UPDATE 锁住同一行，等识别事务结束后再读取结果。
        IdentifyTask task = taskMapper.lockById(taskId);
        if (task == null) throw new BusinessException(404, "识别任务不存在");
        if (!userId.equals(task.getSubmitterId())) throw new BusinessException(403, "只能删除本人的识别任务");
        if ("PROCESSING".equals(task.getStatus())) throw new BusinessException("任务正在识别，请稍后再删除");
        List<IdentifyResult> results = resultMapper.selectList(taskId, null);
        for (IdentifyResult candidate : results) {
            IdentifyResult result = resultMapper.lockResult(candidate.getResultId());
            if (result == null) continue;
            if ("COMPLETED".equals(result.getReviewStatus())
                    || verificationMapper.count("IDENTIFY", result.getResultId()) > 0) {
                throw new BusinessException("已有专家复核记录的任务不能删除");
            }
            if ("PENDING".equals(result.getReviewStatus())) {
                throw new BusinessException("专家复核尚未完成，暂不能删除该任务");
            }
            resultMapper.deleteById(result.getResultId());
        }
        taskMapper.deleteById(taskId);
    }

    @Override
    @Transactional
    public Integer convertToObservation(Integer userId, Integer resultId, String obsDate,
                                        BigDecimal lng, BigDecimal lat,
                                        String habitat, String description, String locSource,
                                        BigDecimal locPrecision) {
        IdentifyResult result = getOwnedResult(userId, resultId);
        if (result.getSpeciesId() == null) throw new BusinessException("请先取得物种候选，再转为观察记录");
        Integer existing = observationFor(result);
        if (existing != null) return existing;
        if (lng == null || lat == null || lng.abs().compareTo(BigDecimal.valueOf(180)) > 0
                || lat.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new BusinessException("经纬度超出有效范围");
        }
        if (description != null && description.length() > 2000) {
            throw new BusinessException("观察说明不能超过 2000 个字符");
        }
        if (locSource == null || locSource.trim().isEmpty()) locSource = "MANUAL";
        if (!Arrays.asList("GPS", "MANUAL", "MAP", "SIMULATED").contains(locSource)) {
            throw new BusinessException("位置来源不正确");
        }
        if (locPrecision != null && (locPrecision.compareTo(BigDecimal.ZERO) < 0
                || locPrecision.compareTo(BigDecimal.valueOf(100000)) > 0)) {
            throw new BusinessException("定位精度数值不正确");
        }
        BizObservation observation = new BizObservation();
        observation.setObserverId(userId);
        observation.setSpeciesId(result.getSpeciesId());
        try {
            observation.setObsDate(java.time.LocalDate.parse(obsDate));
        } catch (Exception e) {
            throw new BusinessException("观察日期格式应为 yyyy-MM-dd");
        }
        observation.setLng(lng);
        observation.setLat(lat);
        observation.setLocSource(locSource);
        observation.setLocPrecision(locPrecision);
        observation.setHabitat(habitat);
        observation.setDescription(description);
        observation.setAuditStatus(0);
        observation.setDeletedFlag(0);
        observation.setCreatedAt(LocalDateTime.now());
        observation.setPublicScope("PRIVATE");
        obsMapper.insertFromIdentification(observation);
        IdentifyTask sourceTask = getOwnedTask(userId, result.getTaskId());
        // 只有转为观察时才建立样本；单纯上传识别不会增加样本计数。
        sampleService.save(sourceTask.getFileId(), result.getSpeciesId(), sourceTask.getMediaType(),
                null, observation.getObsId(), obsDate + " 00:00:00", null,
                userService.getById(userId));
        if (!observation.getObsId().equals(resultMapper.findObservation(resultId, observation.getObsId()))) {
            throw new BusinessException("观察与附件关联失败，请重试");
        }
        ObjectNode annotation = annotationOf(result);
        annotation.put("observationId", observation.getObsId());
        result.setAnnotJson(annotation.toString());
        if (resultMapper.update(result) != 1) throw new BusinessException("识别结果关联失败，请重试");
        return observation.getObsId();
    }

    private ObjectNode annotationOf(IdentifyResult result) {
        String raw = result.getAnnotJson();
        if (raw == null || raw.trim().isEmpty()) return JSON.createObjectNode();
        try {
            JsonNode value = JSON.readTree(raw);
            if (value.isObject()) return (ObjectNode) value;
            return JSON.createObjectNode().set("legacyAnnotation", value);
        } catch (JsonProcessingException e) {
            return JSON.createObjectNode().put("legacyAnnotation", raw);
        }
    }

    private Integer observationFor(IdentifyResult result) {
        JsonNode id = annotationOf(result).get("observationId");
        // 新结果显式记录未转换或观察编号。只有旧结果才尝试唯一关联。
        if (id == null) return resultMapper.findObservation(result.getResultId(), null);
        if (!id.isIntegralNumber() || !id.canConvertToInt() || id.intValue() <= 0) return null;
        return resultMapper.findObservation(result.getResultId(), id.intValue());
    }

    @Override
    public IdentifyTask getTask(Integer taskId) {
        return taskMapper.selectById(taskId);
    }

    @Override
    public List<IdentifyTask> listByUser(Integer userId, String mediaType, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return taskMapper.selectList(userId, mediaType, null, status);
    }

    @Override
    public List<IdentifyResult> getResultsByTask(Integer taskId) {
        List<IdentifyResult> results = resultMapper.selectList(taskId, null);
        for (IdentifyResult result : results) {
            if (result.getSpeciesId() == null) continue;
            result.setObservationId(observationFor(result));
            BizSpecies species = speciesMapper.selectById(result.getSpeciesId());
            if (species != null) {
                result.setSpeciesName(species.getCnName());
                result.setLatinName(species.getLatinName());
            }
        }
        return results;
    }
}
