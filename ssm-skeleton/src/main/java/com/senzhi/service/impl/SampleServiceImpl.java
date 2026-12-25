package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.BizFile;
import com.senzhi.entity.BizObservation;
import com.senzhi.entity.BizSample;
import com.senzhi.entity.BizSpecies;
import com.senzhi.entity.SampleView;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizFileMapper;
import com.senzhi.mapper.BizObservationMapper;
import com.senzhi.mapper.BizSpeciesMapper;
import com.senzhi.mapper.SampleQueryMapper;
import com.senzhi.service.SampleService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 物种样本服务实现：查询、幂等保存、归属校验、批量操作、聚合统计 */
// 职责：SampleService 的实现。样本的列表/详情/保存/修改/删除/批量操作/关联观察/统计，以及"文件地址转受控 URL"。
// 调用方：SampleController、TaskService（观察上传附件时建样本）、IdentifyServiceImpl（识别结果转观察时建样本）；依赖：SampleQueryMapper、BizFileMapper、BizSpeciesMapper、BizObservationMapper、SysUserRoleService。
// 关键规则：同一 fileId 只保留一条样本（幂等复用）；所有写操作先 checkManage 校验"本人或管理员/专家"；删除是逻辑删除并清掉样本-观察关联；对外只暴露 /api/file/{id}/content 这类受控地址。
// 作者：森知团队
@Service
public class SampleServiceImpl implements SampleService {

    private static final Logger log = LoggerFactory.getLogger(SampleServiceImpl.class);

    private static final String MEDIA_IMAGE = "IMAGE";
    private static final String MEDIA_AUDIO = "AUDIO";
    private static final DateTimeFormatter DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired private SampleQueryMapper  sampleMapper;
    @Autowired private BizFileMapper      fileMapper;
    @Autowired private BizSpeciesMapper   speciesMapper;
    @Autowired private BizObservationMapper observationMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Value("${upload.store.path:/opt/senzhi/uploads/}")
    private String uploadPath;

    // ==================== 查询 ====================

    @Override
    // 关键步骤：1. 纠正分页参数；2. PageHelper 分页查样本视图；3. 逐条把存储路径换成受控访问 URL 后返回。
    public PageInfo<SampleView> list(Integer speciesId, Boolean unidentified, String mediaType,
                                     String keyword, Integer orgId, Integer creatorId,
                                     String startDate, String endDate,
                                     int pageNum, int pageSize) {
        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0 || pageSize > 200) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<SampleView> list = sampleMapper.selectViewList(
                speciesId, unidentified, mediaType, keyword, orgId, creatorId, startDate, endDate);
        PageInfo<SampleView> info = new PageInfo<SampleView>(list);
        for (SampleView v : list) {
            v.setFileUrl(toWebUrl(v.getFileId(), v.getStoredPath()));
        }
        return info;
    }

    @Override
    // 关键步骤：1. 校验 sampleId 非空；2. 查视图对象（404 兜底）；3. 补受控访问 URL。
    public SampleView detail(Integer sampleId) {
        if (sampleId == null) throw new BusinessException(400, "样本ID不能为空");
        SampleView v = sampleMapper.selectViewById(sampleId);
        if (v == null) throw new BusinessException(404, "样本不存在");
        v.setFileUrl(toWebUrl(v.getFileId(), v.getStoredPath()));
        return v;
    }

    @Override
    // 关键步骤：1. 校验 speciesId；2. 查该物种全部样本；3. 剔除"附件挂在受限观察上"的样本（保护隐私观察的图片）；4. 补受控访问 URL。
    public List<SampleView> listBySpecies(Integer speciesId) {
        if (speciesId == null) throw new BusinessException(400, "物种ID不能为空");
        List<SampleView> list = sampleMapper.selectViewList(
                speciesId, null, null, null, null, null, null, null);
        list.removeIf(v -> v.getFileId() != null
                && (v.getStoredPath() == null || !v.getStoredPath().startsWith("classpath:"))
                && sampleMapper.countRestrictedObservations(v.getFileId()) > 0);
        for (SampleView v : list) {
            v.setFileUrl(toWebUrl(v.getFileId(), v.getStoredPath()));
        }
        return list;
    }

    // ==================== 写入 ====================

    @Override
    @Transactional
    // 关键步骤：1. 校验登录、附件存在、有权管理该附件；2. 校验物种与来源观察存在；3. 推断媒体类型、解析采集时间；
    // 4. 同一 fileId 已有样本则复用（必要时复活/补物种）并建立观察关联，直接返回原 sampleId；5. 否则新建样本（审核通过、未删除）并建立关联。
    public Integer save(Integer fileId, Integer speciesId, String mediaType,
                        Integer workAreaId, Integer sourceObsId, String collectedAt,
                        Integer orgId, SysUser user) {
        if (user == null) throw new BusinessException(401, "未登录");
        if (fileId == null) throw new BusinessException(400, "附件不能为空");

        BizFile file = fileMapper.selectById(fileId);
        if (file == null) throw new BusinessException(400, "附件不存在：" + fileId);
        checkManage(user, file.getUploaderId());

        if (speciesId != null) checkSpecies(speciesId);
        if (sourceObsId != null) checkObservation(sourceObsId);
        String media = normalizeMedia(mediaType, file);
        LocalDateTime collected = parseDateTime(collectedAt);

        // 同一附件复用：一份媒体内容只对应一条样本记录
        BizSample exist = sampleMapper.selectByFileId(fileId);
        if (exist != null) {
            boolean changed = false;
            if (exist.getDeletedFlag() != null && exist.getDeletedFlag() == 1) {
                exist.setDeletedFlag(0);
                changed = true;
            }
            if (exist.getSpeciesId() == null && speciesId != null) {
                exist.setSpeciesId(speciesId);
                changed = true;
            }
            if (changed) sampleMapper.updateSample(exist);
            // 复用已有样本时，若带来源观察，一并建立关联（同一事务）
            if (sourceObsId != null) {
                insertRelationSafe(exist.getSampleId(), sourceObsId);
                insertFileRelationSafe(fileId, sourceObsId);
            }
            return exist.getSampleId();
        }

        BizSample entity = new BizSample();
        entity.setFileId(fileId);
        entity.setSpeciesId(speciesId);
        entity.setMediaType(media);
        entity.setSourceObsId(sourceObsId);
        entity.setWorkAreaId(workAreaId);
        entity.setCollectedAt(collected == null ? LocalDateTime.now() : collected);
        entity.setOrgId(orgId);
        entity.setCreatorId(user.getUserId());
        entity.setAuditStatus(1);
        entity.setDeletedFlag(0);
        sampleMapper.insert(entity);
        // 保存样本与来源观察的关联（同一事务），满足“事务中保存样本与观察关联”
        if (sourceObsId != null) {
            insertRelationSafe(entity.getSampleId(), sourceObsId);
            insertFileRelationSafe(fileId, sourceObsId);
        }
        return entity.getSampleId();
    }

    @Override
    @Transactional
    // 关键步骤：1. 查样本（不存在或已删除抛 404）；2. 校验管理权限；3. 校验新物种与媒体类型合法；
    // 4. 只有 speciesProvided / areaProvided 为 true 时才覆盖对应字段（用于区分"没传"与"显式清空"）；5. 更新采集时间后整行更新。
    public void update(Integer sampleId, Integer speciesId, boolean speciesProvided,
                       String mediaType, Integer workAreaId, boolean areaProvided,
                       String collectedAt, SysUser user) {
        BizSample sample = sampleMapper.selectById(sampleId);
        if (sample == null || (sample.getDeletedFlag() != null && sample.getDeletedFlag() == 1)) {
            throw new BusinessException(404, "样本不存在");
        }
        checkManage(user, sample.getCreatorId());
        if (speciesProvided && speciesId != null) checkSpecies(speciesId);
        if (mediaType != null && !mediaType.isEmpty() && !isMedia(mediaType)) {
            throw new BusinessException(400, "介质类型只能是 IMAGE 或 AUDIO");
        }

        // 只有显式传了物种（含空串=清空）才修改
        if (speciesProvided) {
            sample.setSpeciesId(speciesId);
        }
        if (mediaType != null && !mediaType.isEmpty()) {
            sample.setMediaType(mediaType.trim().toUpperCase());
        }
        // 只有显式传了作业区（含空串=清空）才修改
        if (areaProvided) {
            sample.setWorkAreaId(workAreaId);
        }
        if (collectedAt != null && !collectedAt.trim().isEmpty()) {
            sample.setCollectedAt(parseDateTime(collectedAt));
        }
        sampleMapper.updateSample(sample);
    }

    @Override
    @Transactional
    // 关键步骤：1. 查样本并校验管理权限；2. 先删样本-观察关联；3. 再逻辑删除样本（同一事务，避免留下孤儿关联）。
    public void delete(Integer sampleId, SysUser user) {
        BizSample sample = sampleMapper.selectById(sampleId);
        if (sample == null || (sample.getDeletedFlag() != null && sample.getDeletedFlag() == 1)) {
            throw new BusinessException(404, "样本不存在");
        }
        checkManage(user, sample.getCreatorId());
        sampleMapper.deleteRelationBySample(sampleId);
        sampleMapper.logicDelete(sampleId);
    }

    @Override
    @Transactional
    // 关键步骤：第一阶段逐条校验存在性与归属，失败项写入 BatchResult；第二阶段对通过校验的 id 批量删关联 + 批量逻辑删除。
    public BatchResult batchDelete(List<Integer> ids, SysUser user) {
        if (ids == null || ids.isEmpty()) throw new BusinessException(400, "请选择要删除的样本");
        BatchResult result = new BatchResult();
        List<Integer> valid = new ArrayList<Integer>();

        // 第一阶段：逐条校验（存在性 + 归属），失败项记录原因
        for (Integer id : ids) {
            try {
                BizSample sample = sampleMapper.selectById(id);
                if (sample == null
                        || (sample.getDeletedFlag() != null && sample.getDeletedFlag() == 1)) {
                    throw new BusinessException(404, "样本不存在");
                }
                checkManage(user, sample.getCreatorId());
                if (!valid.contains(id)) valid.add(id);
            } catch (BusinessException e) {
                result.fail(id, e.getMessage());
            }
        }

        // 第二阶段：统一删除（样本与关联表处于同一事务）
        if (!valid.isEmpty()) {
            sampleMapper.deleteRelationsBySampleIds(valid);
            int n = sampleMapper.batchLogicDelete(valid);
            result.setSuccessCount(n);
        }
        return result;
    }

    @Override
    @Transactional
    // 关键步骤：1. 校验样本集合与物种非空；2. 要求操作者是专家或管理员；3. 校验物种存在；4. 批量把物种写回样本，返回受影响行数。
    public int batchAssign(List<Integer> ids, Integer speciesId, SysUser user) {
        if (ids == null || ids.isEmpty()) throw new BusinessException(400, "请选择样本");
        if (speciesId == null) throw new BusinessException(400, "请选择物种");
        checkExpertOrAdmin(user);
        checkSpecies(speciesId);
        return sampleMapper.batchAssignSpecies(ids, speciesId);
    }

    @Override
    @Transactional
    // 关键步骤：1. 校验样本与观察 id 非空；2. 校验样本存在且有权管理；3. 校验观察记录存在且有权管理；4. 写入样本-观察关联。
    public void linkObservation(Integer sampleId, Integer obsId, SysUser user) {
        if (sampleId == null || obsId == null) {
            throw new BusinessException(400, "样本与观察记录不能为空");
        }
        BizSample sample = sampleMapper.selectById(sampleId);
        if (sample == null || (sample.getDeletedFlag() != null && sample.getDeletedFlag() == 1)) {
            throw new BusinessException(404, "样本不存在");
        }
        checkManage(user, sample.getCreatorId());
        BizObservation observation = observationMapper.selectById(obsId);
        if (observation == null) throw new BusinessException(404, "观察记录不存在");
        checkManage(user, observation.getObserverId());
        sampleMapper.insertRelation(sampleId, obsId);
    }

    // ==================== 统计 ====================

    @Override
    // 关键步骤：把"按媒体类型分组统计"的若干行结果，折叠成 image / audio / total 三个固定 key，方便前端直接取用。
    public Map<String, Object> mediaStats() {
        List<Map<String, Object>> rows = sampleMapper.countByMedia();
        int image = 0;
        int audio = 0;
        for (Map<String, Object> row : rows) {
            Object type = row.get("mediaType");
            Object cnt = row.get("cnt");
            int n = cnt == null ? 0 : ((Number) cnt).intValue();
            if (MEDIA_IMAGE.equals(type)) image = n;
            if (MEDIA_AUDIO.equals(type)) audio = n;
        }
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("image", image);
        m.put("audio", audio);
        m.put("total", image + audio);
        return m;
    }

    @Override
    // 简单委托：直接返回"物种 × 媒体类型"的交叉统计结果。
    public List<Map<String, Object>> speciesStats() {
        return sampleMapper.countBySpeciesMedia();
    }

    // ==================== 内部工具 ====================

    // 校验物种存在，不存在抛 400。
    private void checkSpecies(Integer speciesId) {
        BizSpecies species = speciesMapper.selectById(speciesId);
        if (species == null) throw new BusinessException(400, "物种不存在：" + speciesId);
    }

    /** 校验观察记录存在且未删除 */
    // 实现要点：obs 为空或 deletedFlag=1 都视为不存在，抛 400 并带上 obsId 便于排查。
    private void checkObservation(Integer obsId) {
        BizObservation obs = observationMapper.selectById(obsId);
        if (obs == null || (obs.getDeletedFlag() != null && obs.getDeletedFlag() == 1)) {
            throw new BusinessException(400, "观察记录不存在：" + obsId);
        }
    }

    /** 关联写入容错：关系表未初始化时不阻断样本保存，仅记录告警 */
    // 实现要点：id 为空直接跳过；insertRelation 抛任何异常都只 warn，不影响主流程（样本仍然保存成功）。
    private void insertRelationSafe(Integer sampleId, Integer obsId) {
        if (sampleId == null || obsId == null) return;
        try {
            sampleMapper.insertRelation(sampleId, obsId);
        } catch (Exception e) {
            log.warn("样本-观察关联写入失败 sampleId={} obsId={}", sampleId, obsId, e);
        }
    }

    /** 记录文件与观察记录的关联，供验收统计照片数使用 */
    private void insertFileRelationSafe(Integer fileId, Integer obsId) {
        if (fileId == null || obsId == null) return;
        try {
            fileMapper.insertRelation(fileId, "OBSERVATION", obsId, "ATTACH");
        } catch (Exception e) {
            log.warn("文件-观察关联写入失败 fileId={} obsId={}", fileId, obsId, e);
        }
    }

    // 归属校验：未登录抛 401；本人记录直接放行；ADMIN/SUPER_ADMIN/EXPERT 也放行；其余抛 403。
    private void checkManage(SysUser user, Integer creatorId) {
        if (user == null) throw new BusinessException(401, "未登录");
        if (creatorId != null && creatorId.equals(user.getUserId())) return;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN")
                || roles.contains("EXPERT"))) {
            return;
        }
        throw new BusinessException(403, "无权操作他人的样本");
    }

    // 批量鉴定权限校验：只有 EXPERT / ADMIN / SUPER_ADMIN 可以批量关联物种。
    private void checkExpertOrAdmin(SysUser user) {
        if (user == null) throw new BusinessException(401, "未登录");
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null || (!roles.contains("EXPERT") && !roles.contains("ADMIN")
                && !roles.contains("SUPER_ADMIN"))) {
            throw new BusinessException(403, "只有专家或管理员可以批量关联物种");
        }
    }

    // 判断媒体类型是否合法（只有 IMAGE / AUDIO 两种）。
    private boolean isMedia(String mediaType) {
        return MEDIA_IMAGE.equals(mediaType) || MEDIA_AUDIO.equals(mediaType);
    }

    // 推断媒体类型：前端传了就以传入值为准（并校验与附件实际类型一致），没传则用附件类型，兜底 IMAGE。
    private String normalizeMedia(String mediaType, BizFile file) {
        if (mediaType != null && !mediaType.trim().isEmpty()) {
            String m = mediaType.trim().toUpperCase();
            if (!isMedia(m)) throw new BusinessException(400, "介质类型只能是 IMAGE 或 AUDIO");
            String fileType = file.getFileType();
            if (fileType != null && isMedia(fileType) && !fileType.equals(m)) {
                throw new BusinessException(400, "介质类型与附件实际类型不一致");
            }
            return m;
        }
        if (file.getFileType() != null && isMedia(file.getFileType())) return file.getFileType();
        return MEDIA_IMAGE;
    }

    // 解析"yyyy-MM-dd HH:mm:ss"：兼容前端 ISO 的 T 分隔符，以及缺秒（16 位）的写法，格式不对抛 400。
    private LocalDateTime parseDateTime(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        String v = text.trim().replace('T', ' ');
        if (v.length() == 16) v = v + ":00";
        try {
            return LocalDateTime.parse(v, DT_FORMAT);
        } catch (Exception e) {
            throw new BusinessException(400, "采集时间格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }

    /** 受控访问 URL：优先走文件内容接口，避免直接暴露 uploads 目录 */
    // 实现要点：有 fileId 一律返回 /api/file/{id}/content；否则把存储路径规整成 http 外链或 /uploads/xxx 相对地址。
    private String toWebUrl(Integer fileId, String storedPath) {
        if (fileId != null) {
            return "/api/file/" + fileId + "/content";
        }
        if (storedPath == null || storedPath.isEmpty()) return null;
        String p = storedPath.replace('\\', '/');
        if (p.startsWith("http://") || p.startsWith("https://")) return p;
        String base = uploadPath == null ? "" : uploadPath.replace('\\', '/');
        if (!base.isEmpty() && !base.endsWith("/")) base = base + "/";
        if (!base.isEmpty() && p.startsWith(base)) {
            return "/uploads/" + p.substring(base.length());
        }
        int i = p.indexOf("/uploads/");
        if (i >= 0) return p.substring(i);
        int j = p.lastIndexOf('/');
        return "/uploads/" + (j >= 0 ? p.substring(j + 1) : p);
    }
}
