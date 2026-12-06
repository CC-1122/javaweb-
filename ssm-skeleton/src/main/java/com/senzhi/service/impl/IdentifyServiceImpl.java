package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.ExpertService;
import com.senzhi.service.IdentifyService;
import com.senzhi.service.NotificationService;
import com.senzhi.service.SampleService;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 识图/知音 Service：真实任务与文件记录 + 明确标注的模拟识别。 */
@Service
public class IdentifyServiceImpl implements IdentifyService {

    @Autowired private IdentifyTaskMapper taskMapper;
    @Autowired private IdentifyResultMapper resultMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private BizSpeciesMapper speciesMapper;
    @Autowired private BizFileMapper fileMapper;
    @Autowired private ExpertProfileMapper expertProfileMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private BizVerificationMapper verificationMapper;
    @Autowired private SampleService sampleService;
    @Autowired private ExpertService expertService;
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
        IdentifyTask task = taskMapper.lockById(taskId);
        if (task == null) throw new BusinessException(404, "任务不存在");
        if ("SUCCESS".equals(task.getStatus())) return buildReturn(taskId);
        if (!"PENDING".equals(task.getStatus()) && !"FAILED".equals(task.getStatus())) {
            throw new BusinessException("当前任务状态不允许重复执行");
        }

        boolean firstAttempt = task.getStartedAt() == null;
        task.setStatus("PROCESSING");
        task.setStartedAt(LocalDateTime.now());
        taskMapper.update(task);
        TransactionStatus transaction = TransactionAspectSupport.currentTransactionStatus();
        Object checkpoint = transaction.createSavepoint();
        try {
            BizFile media = fileMapper.selectById(task.getFileId());
            if (media == null) throw new BusinessException("附件不存在");
            if (firstAttempt && "retry-once.wav".equalsIgnoreCase(media.getOriginalName())) {
                throw new BusinessException("模拟接口首次调用超时");
            }
            boolean alternateSample = "magpie.wav".equalsIgnoreCase(media.getOriginalName())
                    && "BIRD_VOICE".equals(task.getSubType());
            BizSpecies primary = chooseSpecies(task.getSubType(), !alternateSample);
            if (primary == null) throw new BusinessException("物种库暂无可用于模拟识别的资料");

            IdentifyResult result = new IdentifyResult();
            result.setTaskId(taskId);
            result.setSpeciesId(primary.getSpeciesId());
            result.setScore(BigDecimal.valueOf(0.92));
            result.setRankNum(1);
            result.setSource("MOCK");
            result.setReviewStatus("NOT_REQUESTED");
            if ("INDIVIDUAL".equals(task.getSubType())) result.setIndividualId("SZ-MOCK-001");
            if ("DRONE_COUNT".equals(task.getSubType())) {
                result.setScore(BigDecimal.valueOf(0.85));
                result.setAnnotJson("{\"count\":2,\"boxes\":[{\"x\":0.18,\"y\":0.22,\"width\":0.08,\"height\":0.11},{\"x\":0.57,\"y\":0.43,\"width\":0.09,\"height\":0.12}]}");
            }
            resultMapper.insert(result);

            if (!"DRONE_COUNT".equals(task.getSubType()) && !"INDIVIDUAL".equals(task.getSubType())) {
                BizSpecies secondary = chooseSpecies(task.getSubType(), alternateSample);
                IdentifyResult alternative = new IdentifyResult();
                alternative.setTaskId(taskId);
                alternative.setSpeciesId(secondary == null ? primary.getSpeciesId() : secondary.getSpeciesId());
                alternative.setScore(BigDecimal.valueOf(0.45));
                alternative.setRankNum(2);
                alternative.setSource("MOCK");
                alternative.setReviewStatus("NOT_REQUESTED");
                resultMapper.insert(alternative);
            }

            task.setStatus("SUCCESS");
            task.setFinishedAt(LocalDateTime.now());
            task.setErrorMsg(null);
            taskMapper.update(task);
        } catch (Exception e) {
            transaction.rollbackToSavepoint(checkpoint);
            task.setStatus("FAILED");
            task.setFinishedAt(LocalDateTime.now());
            task.setErrorMsg(e instanceof BusinessException ? e.getMessage() : "模拟服务处理异常");
            taskMapper.update(task);
            throw new BusinessException("任务 #" + taskId + "：" + task.getErrorMsg() + "，请在识别历史中重试");
        } finally {
            transaction.releaseSavepoint(checkpoint);
        }
        return buildReturn(taskId);
    }

    private Map<String, Object> buildReturn(Integer taskId) {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("task", taskMapper.selectById(taskId));
        data.put("results", getResultsByTask(taskId));
        data.put("note", "模拟识别结果（MOCK），仅用于验证业务流程，不代表真实模型结论");
        return data;
    }

    private BizSpecies chooseSpecies(String subType, boolean primary) {
        String category = "PLANT".equals(subType) ? "PLANT" : "ANIMAL";
        String preferred;
        if ("PLANT".equals(subType)) preferred = primary ? "银杏" : "构树";
        else if ("BIRD_VOICE".equals(subType)) preferred = primary ? "树麻雀" : "喜鹊";
        else preferred = primary ? "喜鹊" : "树麻雀";
        List<BizSpecies> exact = speciesMapper.selectList(null, category, preferred, 1);
        for (BizSpecies species : exact) {
            if (preferred.equals(species.getCnName())) return species;
        }
        List<BizSpecies> fallback = speciesMapper.selectList(null, category, null, 1);
        if (fallback.isEmpty()) return null;
        return fallback.size() > 1 && !primary ? fallback.get(1) : fallback.get(0);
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
        IdentifyResult result = resultMapper.selectById(resultId);
        if (result == null) throw new BusinessException(404, "识别结果不存在");
        getOwnedTask(userId, result.getTaskId());
        return result;
    }

    @Override
    @Transactional
    public Integer askWithAttachment(Integer userId, Integer resultId, String background, String contextPath) {
        IdentifyResult result = getOwnedResult(userId, resultId);
        IdentifyTask task = getOwnedTask(userId, result.getTaskId());
        String description = (background == null ? "" : background.trim())
                + "\n识别结果 #" + resultId + "，原始附件地址：" + contextPath
                + "/api/file/" + task.getFileId() + "/content";
        ExpertQuestion question = expertService.createQuestion(userId, "识别任务 #" + task.getTaskId()
                + " 的附件求证", description, false);
        fileMapper.attachQuestion(task.getFileId(), question.getQId());
        return question.getQId();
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
        getOwnedTask(userId, taskId);
        List<IdentifyResult> results = resultMapper.selectList(taskId, null);
        for (IdentifyResult result : results) {
            if (verificationMapper.count("IDENTIFY", result.getResultId()) > 0) {
                throw new BusinessException("已有专家复核记录的任务不能归档");
            }
            if ("PENDING".equals(result.getReviewStatus())) {
                throw new BusinessException("专家复核尚未完成，暂不能归档该任务");
            }
        }
        if (taskMapper.archive(taskId) == 0) throw new BusinessException("任务已归档");
    }

    @Override
    @Transactional
    public Integer convertToObservation(Integer userId, Integer resultId, String obsDate,
                                        BigDecimal lng, BigDecimal lat,
                                        String habitat, String description, String locSource,
                                        BigDecimal locPrecision) {
        IdentifyResult result = resultMapper.lockById(resultId);
        if (result == null) throw new BusinessException(404, "识别结果不存在");
        IdentifyTask sourceTask = getOwnedTask(userId, result.getTaskId());
        if (result.getObservationId() != null) return result.getObservationId();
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
        observation.setPublicScope("PRIVATE");
        observation.setHabitat(habitat);
        observation.setDescription(description);
        observation.setAuditStatus(0);
        observation.setDeletedFlag(0);
        observation.setCreatedAt(LocalDateTime.now());
        obsMapper.insert(observation);
        // 只有转为观察时才建立样本；单纯上传识别不会增加样本计数。
        sampleService.save(sourceTask.getFileId(), result.getSpeciesId(), sourceTask.getMediaType(),
                null, observation.getObsId(), obsDate + " 00:00:00", null,
                userService.getById(userId));
        resultMapper.linkObservation(resultId, observation.getObsId());
        return observation.getObsId();
    }

    @Override
    public IdentifyTask getTask(Integer taskId) {
        return taskMapper.selectById(taskId);
    }

    @Override
    public List<IdentifyTask> listByUser(Integer userId, String mediaType, String status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return taskMapper.selectList(userId, mediaType, null, status);
    }

    @Override
    public List<IdentifyResult> getResultsByTask(Integer taskId) {
        List<IdentifyResult> results = resultMapper.selectList(taskId, null);
        for (IdentifyResult result : results) {
            if (result.getSpeciesId() == null) continue;
            BizSpecies species = speciesMapper.selectById(result.getSpeciesId());
            if (species != null) {
                result.setSpeciesName(species.getCnName());
                result.setLatinName(species.getLatinName());
            }
        }
        return results;
    }
}
