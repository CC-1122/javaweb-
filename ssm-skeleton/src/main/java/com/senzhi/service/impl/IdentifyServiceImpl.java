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
// 职责：IdentifyService 的实现。建识别任务 → 领取并执行（当前全为 MOCK 模拟结果）→ 写结果 → 可请专家复核 → 可转成观察记录。
// 调用方：IdentifyController；依赖：IdentifyTaskMapper、IdentifyResultMapper、BizObservationMapper、BizSpeciesMapper、BizFileMapper、ExpertProfileMapper、BizVerificationMapper、NotificationService、SampleService、SysUserService。
// 关键规则：只能使用本人上传的文件；执行识别用 claimForInference 做"乐观领取"，并用保存点（savepoint）保证失败时只回滚识别写入、任务能落 FAILED；转观察与建样本在同一事务内，任何一步失败整体回滚。
// 作者：森知团队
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
    // 关键步骤：1. 校验附件存在且是本人上传；2. 校验 subType 属于支持的识别类型（图像类或鸟鸣类）；
    // 3. 校验 mediaType 与附件真实 fileType 一致；4. 置 MOCK/PENDING 后插入任务。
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
    // 关键步骤：1. 查任务：已成功直接回读结果，非 PENDING/FAILED 拒绝重复执行；2. claimForInference 抢占任务（返回 1 才算抢到，防并发重复执行）；
    // 3. 建保存点，写入 mock 结果并把任务置 SUCCESS；4. 出错则回滚到保存点、任务置 FAILED 并记录错误信息后抛出；5. 释放保存点。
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

    // 生成模拟识别结果：无人机计数直接返回带框的计数结果；其它类型从物种库按"偏好名称"排序后取前 1~2 条，并给递减的置信分。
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

    // 构造一条空的模拟结果骨架：只设名次、来源 MOCK、复核状态未申请，具体物种由调用方补。
    private IdentifyResult mockResult(int rank) {
        IdentifyResult row = new IdentifyResult();
        row.setRankNum(rank);
        row.setSource("MOCK");
        row.setReviewStatus("NOT_REQUESTED");
        return row;
    }

    // 组装识别接口的返回体：任务本体 + 结果列表 + 一句"这是模拟结果"的提示，供前端统一渲染。
    private Map<String, Object> buildReturn(Integer taskId) {
        Map<String, Object> data = new HashMap<String, Object>();
        IdentifyTask task = taskMapper.selectById(taskId);
        data.put("task", task);
        data.put("results", getResultsByTask(taskId));
        data.put("note", "MOCK".equals(task.getInvokeMode()) ? "模拟识别结果（MOCK），仅供流程演示" : "本地模型结果，候选分值仅供比对");
        return data;
    }

    @Override
    // 关键步骤：1. 查任务（404 兜底）；2. 比对 submitterId，非本人抛 403；3. 返回任务。
    public IdentifyTask getOwnedTask(Integer userId, Integer taskId) {
        IdentifyTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "识别任务不存在");
        if (!userId.equals(task.getSubmitterId())) {
            throw new BusinessException(403, "只能查看本人的识别任务");
        }
        return task;
    }

    @Override
    // 关键步骤：1. 用 lockResult 加行锁取结果；2. 复用 getOwnedTask 校验该结果所属任务归不归当前用户。
    public IdentifyResult getOwnedResult(Integer userId, Integer resultId) {
        IdentifyResult result = resultMapper.lockResult(resultId);
        if (result == null) throw new BusinessException(404, "识别结果不存在");
        getOwnedTask(userId, result.getTaskId());
        return result;
    }

    @Override
    @Transactional
    // 关键步骤：1. 校验结果归属；2. 已复核完成或已有复核记录则拒绝，复核申请中则拒绝重复提交；3. 校验背景说明长度；
    // 4. 结果置 reviewStatus=PENDING 并记录背景与申请时间；5. 给全部在册专家发站内通知。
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
    // 关键步骤：1. 用 lockById 锁任务行（与执行识别的 UPDATE 抢同一行）；2. 校验归属、不能在 PROCESSING 中删除；
    // 3. 逐条锁定结果，已有复核记录或复核中则拒绝，否则删除结果；4. 最后删除任务本身。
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
    // 关键步骤：1. 校验结果归属、必须有物种候选；2. 已转过观察则直接返回原 obsId（幂等）；3. 校验经纬度范围、说明长度、定位来源与精度；
    // 4. 组装并插入观察记录（PRIVATE、待审核）；5. 用任务附件建样本并回填观察 id；6. 把 obsId 写回结果的 annotJson 完成双向关联。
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

    // 安全解析 annotJson：为空返回空对象；是对象直接返回；是数组等非对象或非法 JSON 时包成 legacyAnnotation 字段保留原值。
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

    // 判断该结果是否已转过观察：注解里没有 observationId 说明是新结果（未转换，返回 null）；有合法正整数则回查该观察是否仍存在。
    private Integer observationFor(IdentifyResult result) {
        JsonNode id = annotationOf(result).get("observationId");
        // 新结果显式记录未转换或观察编号。只有旧结果才尝试唯一关联。
        if (id == null) return resultMapper.findObservation(result.getResultId(), null);
        if (!id.isIntegralNumber() || !id.canConvertToInt() || id.intValue() <= 0) return null;
        return resultMapper.findObservation(result.getResultId(), id.intValue());
    }

    @Override
    // 简单委托：按主键查识别任务，查不到返回 null。
    public IdentifyTask getTask(Integer taskId) {
        return taskMapper.selectById(taskId);
    }

    @Override
    // 关键步骤：1. 纠正每页条数；2. PageHelper 分页；3. 按用户 + 媒体类型 + 状态查识别任务。
    public List<IdentifyTask> listByUser(Integer userId, String mediaType, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return taskMapper.selectList(userId, mediaType, null, status);
    }

    @Override
    // 关键步骤：查任务下全部结果，为有物种的结果补齐"已转观察的 obsId"与物种中文名/拉丁名，方便前端直接展示。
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
