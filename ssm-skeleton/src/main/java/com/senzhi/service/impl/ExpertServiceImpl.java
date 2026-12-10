package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.ExpertService;
import com.senzhi.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 专家 Service 实现 —— 认证 + 问题 + 复核 全链路 */
@Service
public class ExpertServiceImpl implements ExpertService {

    @Autowired private ExpertProfileMapper profileMapper;
    @Autowired private ExpertQuestionMapper questionMapper;
    @Autowired private ExpertReplyMapper replyMapper;
    @Autowired private BizVerificationMapper verificationMapper;
    @Autowired private SysUserRoleMapper userRoleMapper;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private BizObservationMapper observationMapper;
    @Autowired private IdentifyResultMapper identifyResultMapper;
    @Autowired private IdentifyTaskMapper identifyTaskMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private BizFileMapper fileMapper;

    private static final String ROLE_CODE_EXPERT = "EXPERT";

    private static final String Q_TO_ACCEPT   = "TO_ACCEPT";
    private static final String Q_PROCESSING  = "PROCESSING";
    private static final String Q_ANSWERED    = "ANSWERED";
    private static final String Q_CLOSED      = "CLOSED";

    // ============== 专家认证 ==============

    @Override
    @Transactional
    public ExpertProfile apply(Integer userId, String fieldDirection, String bio, Integer certFileId) {
        if (fieldDirection == null || fieldDirection.trim().isEmpty()
                || fieldDirection.trim().length() > 100) {
            throw new BusinessException("专业方向不能为空且不能超过 100 个字符");
        }
        if (bio != null && bio.length() > 2000) throw new BusinessException("专业简介不能超过 2000 个字符");
        if (certFileId != null) {
            BizFile cert = fileMapper.selectById(certFileId);
            if (cert == null || !userId.equals(cert.getUploaderId())) {
                throw new BusinessException(403, "证明文件不存在或不属于当前账号");
            }
        }
        ExpertProfile exist = profileMapper.selectList(userId, null, null)
                .stream().findFirst().orElse(null);
        if (exist != null && exist.getAuditStatus() == 0) {
            throw new BusinessException("已有待审核的专家申请，请耐心等待");
        }

        if (exist != null) {
            if (exist.getAuditStatus() != null && exist.getAuditStatus() == 1) {
                throw new BusinessException("当前账号已通过专家认证，无需重复申请");
            }
            exist.setFieldDirection(fieldDirection.trim());
            exist.setBio(bio == null ? null : bio.trim());
            exist.setCertFileId(certFileId);
            exist.setAuditStatus(0);
            profileMapper.resetForReview(exist);
            return exist;
        }

        ExpertProfile p = new ExpertProfile();
        p.setUserId(userId);
        p.setFieldDirection(fieldDirection);
        p.setFieldDirection(fieldDirection.trim());
        p.setBio(bio == null ? null : bio.trim());
        p.setCertFileId(certFileId);
        p.setAuditStatus(0);
        p.setCreatedAt(LocalDateTime.now());
        profileMapper.insert(p);
        return p;
    }

    @Override
    public ExpertProfile applyExpert(Integer userId, String fieldDirection, String bio) {
        return apply(userId, fieldDirection, bio, null);
    }

    @Override
    @Transactional
    public void audit(Integer profileId, Integer auditStatus, String auditComment, Integer auditorId) {
        grantExpertRoleIfApproved(profileId, auditStatus, auditComment, auditorId);
    }

    @Override
    public void auditExpert(Integer profileId, Integer status, String comment, Integer auditorId) {
        grantExpertRoleIfApproved(profileId, status, comment, auditorId);
    }

    private void grantExpertRoleIfApproved(Integer profileId, Integer status,
                                            String comment, Integer auditorId) {
        ExpertProfile p = profileMapper.selectById(profileId);
        if (p == null) throw new BusinessException("专家资料不存在");
        if (p.getAuditStatus() != null && p.getAuditStatus() != 0) {
            throw new BusinessException("该申请已审核，不能重复操作");
        }
        if (status == null || (status != 1 && status != 2)) throw new BusinessException("审核结果只能是通过或驳回");
        if (status == 2 && (comment == null || comment.trim().isEmpty())) {
            throw new BusinessException("驳回申请必须填写原因");
        }

        p.setAuditStatus(status);
        p.setAuditComment(comment);
        p.setAuditorId(auditorId);
        p.setAuditedAt(LocalDateTime.now());
        profileMapper.update(p);

        // 审核通过 → 给用户分配 EXPERT 角色
        if (status == 1) {
            SysRole expertRole = roleMapper.selectByCode(ROLE_CODE_EXPERT);
            if (expertRole != null) {
                long already = userRoleMapper.selectRoleIdsByUserId(p.getUserId())
                        .stream().filter(id -> id.equals(expertRole.getRoleId())).count();
                if (already == 0) {
                    SysUserRole ur = new SysUserRole();
                    ur.setUserId(p.getUserId());
                    ur.setRoleId(expertRole.getRoleId());
                    ur.setAssignedBy(auditorId);
                    ur.setAssignedAt(LocalDateTime.now());
                    userRoleMapper.insert(ur);
                }
            }
        }
        // 驳回申请不自动回收 EXPERT 角色：避免误删用户已有的（如管理员直接授予的）专家权限；
        // 角色回收交由“用户管理-角色分配”显式操作。
        notificationService.send(p.getUserId(),
                status == 1 ? "您的专家申请已通过，可以进入专家工作台" : "您的专家申请被驳回：" + comment,
                "EXPERT_PROFILE", profileId);
    }

    @Override
    public ExpertProfile getByUserId(Integer userId) {
        return profileMapper.selectList(userId, null, null)
                .stream().findFirst().orElse(null);
    }

    @Override
    public ExpertProfile getProfileByUser(Integer userId) {
        return getByUserId(userId);
    }

    @Override
    public List<ExpertProfile> listPendingAudit(int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return profileMapper.selectList(null, 0, null);
    }

    @Override
    public List<ExpertProfile> listAvailableExperts() {
        return profileMapper.selectList(null, 1, null);
    }

    @Override
    @Transactional
    public void submitVerification(Integer expertId, Integer userId,
                                    Integer certFileId, String fieldDirection) {
        ExpertProfile p = profileMapper.selectById(expertId);
        if (p == null) throw new BusinessException("专家资料不存在");
        if (!Objects.equals(p.getUserId(), userId)) {
            throw new BusinessException("只能提交自己的核实资料");
        }
        if (certFileId != null) p.setCertFileId(certFileId);
        if (fieldDirection != null) p.setFieldDirection(fieldDirection);
        // 重新进入待审核状态
        p.setAuditStatus(0);
        p.setAuditComment(null);
        p.setAuditorId(null);
        p.setAuditedAt(null);
        profileMapper.update(p);
    }

    // ============== 专家问题处理 ==============

    @Override
    @Transactional
    public void assignQuestion(Integer questionId, Integer expertId, Integer operatorId) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        if (!"PENDING_ASSIGN".equals(q.getStatus()) && !Q_TO_ACCEPT.equals(q.getStatus())) {
            throw new BusinessException("当前状态不允许分派: " + q.getStatus());
        }

        ExpertProfile p = profileMapper.selectById(expertId);
        if (p == null || p.getAuditStatus() != 1) {
            throw new BusinessException("指定的专家不存在或未通过认证");
        }

        q.setExpertId(expertId);
        q.setAssignedAt(LocalDateTime.now());
        q.setStatus(Q_TO_ACCEPT);
        questionMapper.update(q);

        // 站内通知：提醒专家接单
        notificationService.send(p.getUserId(),
                "您有新的专家问题待接收：" + q.getTitle(), "QUESTION", questionId);
    }

    @Override
    public List<ExpertQuestion> listQuestions(Integer expertId, String status,
                                               int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        if (status != null && !status.isEmpty()) {
            return questionMapper.selectList(null, expertId, status, null, null);
        }
        return questionMapper.selectList(null, expertId, null, null, null);
    }

    @Override
    public PageInfo<ExpertQuestion> getQuestionsByExpert(Integer expertId, String status,
                                                         String keyword,
                                                         int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<ExpertQuestion> list = questionMapper.selectList(null, expertId, status, null, keyword);
        return new PageInfo<>(list);
    }

    @Override
    @Transactional
    public void acceptQuestion(Integer questionId, Integer userId) {
        ExpertProfile p = getByUserId(userId);
        Integer expertId = (p != null) ? p.getExpertId() : null;
        if (expertId == null) throw new BusinessException("当前用户不是专家");
        acceptQuestionAsExpert(questionId, expertId);
    }

    @Override
    @Transactional
    public void acceptQuestionAsExpert(Integer questionId, Integer expertId) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        if (!Objects.equals(q.getExpertId(), expertId)) {
            throw new BusinessException("该问题未指派给当前专家");
        }
        if (!Q_TO_ACCEPT.equals(q.getStatus())) {
            throw new BusinessException("问题当前状态不可接单: " + q.getStatus());
        }
        q.setStatus(Q_PROCESSING);
        questionMapper.update(q);
    }

    @Override
    @Transactional
    public void rejectQuestion(Integer questionId, Integer userId, String reason) {
        ExpertProfile p = getByUserId(userId);
        Integer expertId = (p != null) ? p.getExpertId() : null;
        if (expertId == null) throw new BusinessException("当前用户不是专家");
        rejectQuestionAsExpert(questionId, expertId, reason);
    }

    @Override
    @Transactional
    public void rejectQuestionAsExpert(Integer questionId, Integer expertId, String reason) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        if (!Objects.equals(q.getExpertId(), expertId)) {
            throw new BusinessException("该问题未指派给当前专家");
        }
        if (!Q_TO_ACCEPT.equals(q.getStatus())) {
            throw new BusinessException("问题当前状态不可拒接: " + q.getStatus());
        }
        // expert_question 表无 reject_reason 字段，将拒接原因追加到 background 中留痕
        String newBg = (q.getBackground() == null ? "" : q.getBackground())
                + "\n[专家拒接原因:" + reason + "]";
        q.setBackground(newBg);
        q.setExpertId(null);
        q.setAssignedAt(null);
        q.setStatus("PENDING_ASSIGN");
        questionMapper.update(q);
        questionMapper.clearAssignment(questionId);
        if (q.getAskerId() != null) {
            notificationService.send(q.getAskerId(), "专家拒接了问题，平台将重新分派：" + q.getTitle(),
                    "QUESTION", questionId);
        }
    }

    @Override
    @Transactional
    public ExpertReply reply(Integer questionId, Integer expertId, String content, String mediaRefs) {
        ExpertReply r = replyQuestion(questionId, expertId, content);
        // reply 表无 media_refs 字段，忽略 mediaRefs；如需存储可扩展表结构
        return r;
    }

    @Override
    @Transactional
    public ExpertReply replyQuestion(Integer questionId, Integer expertId, String content) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        if (!Objects.equals(q.getExpertId(), expertId)) {
            throw new BusinessException("无权回复该问题");
        }
        if (!Q_PROCESSING.equals(q.getStatus()) && !Q_ANSWERED.equals(q.getStatus())) {
            throw new BusinessException("问题当前状态不允许回复: " + q.getStatus());
        }

        ExpertReply r = new ExpertReply();
        r.setQId(questionId);
        r.setAuthorId(expertId);
        r.setContent(content);
        r.setCreatedAt(LocalDateTime.now());
        replyMapper.insert(r);

        q.setStatus(Q_ANSWERED);
        questionMapper.update(q);

        // 站内通知：提醒提问人查看答复
        if (q.getAskerId() != null) {
            notificationService.send(q.getAskerId(),
                    "您的专家问题已有答复：" + q.getTitle(), "QUESTION", questionId);
        }
        return r;
    }

    @Override
    @Transactional
    public void requestSupply(Integer questionId, Integer userId, String content) {
        ExpertProfile expert = getByUserId(userId);
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null || expert == null || !Objects.equals(q.getExpertId(), expert.getExpertId())) {
            throw new BusinessException(403, "只能处理分派给本人的问题");
        }
        if (!Q_PROCESSING.equals(q.getStatus())) throw new BusinessException("接收问题后才能要求补充材料");
        if (content == null || content.trim().isEmpty()) throw new BusinessException("请明确需要补充的材料");
        appendQuestionNote(q, "专家补充材料要求", content);
        q.setStatus("NEED_SUPPLY");
        questionMapper.update(q);
        notificationService.send(q.getAskerId(), "专家要求补充材料：" + q.getTitle(), "QUESTION", questionId);
    }

    @Override
    @Transactional
    public void supplyQuestion(Integer questionId, Integer userId, String content) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException(404, "问题不存在");
        if (!Objects.equals(q.getAskerId(), userId)) throw new BusinessException(403, "只能补充本人的问题");
        if (!"NEED_SUPPLY".equals(q.getStatus())) throw new BusinessException("当前问题不需要补充材料");
        if (content == null || content.trim().isEmpty()) throw new BusinessException("补充内容不能为空");
        appendQuestionNote(q, "提问人补充材料", content);
        q.setStatus(Q_PROCESSING);
        questionMapper.update(q);
        ExpertProfile expert = profileMapper.selectById(q.getExpertId());
        if (expert != null) {
            notificationService.send(expert.getUserId(), "提问人已补充材料：" + q.getTitle(), "QUESTION", questionId);
        }
    }

    private void appendQuestionNote(ExpertQuestion q, String label, String content) {
        String clean = content.trim();
        if (clean.length() > 2000) throw new BusinessException("补充内容不能超过 2000 个字符");
        String existing = q.getBackground() == null ? "" : q.getBackground();
        String note = "\n[" + label + " " + LocalDateTime.now() + "]\n" + clean;
        if (existing.length() + note.length() > 12000) throw new BusinessException("问答补充记录过长");
        q.setBackground(existing + note);
    }

    @Override
    @Transactional
    public void closeQuestion(Integer questionId, Integer operatorId) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        q.setStatus(Q_CLOSED);
        q.setClosedAt(LocalDateTime.now());
        questionMapper.update(q);

        if (q.getAskerId() != null) {
            notificationService.send(q.getAskerId(),
                    "您的专家问题已关闭：" + q.getTitle(), "QUESTION", questionId);
        }
    }

    // ============== 公开问题 API ==============

    @Override
    public PageInfo<ExpertQuestion> listPublicQuestions(String status, String keyword, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        // isPublic=1 只查公开问题
        // 只有已形成答复或已关闭的公开问答进入游客列表。
        if (!Q_ANSWERED.equals(status) && !Q_CLOSED.equals(status)) status = Q_ANSWERED;
        List<ExpertQuestion> list = questionMapper.selectList(null, null, status, 1, keyword);
        return new PageInfo<>(list);
    }

    @Override
    public PageInfo<ExpertQuestion> listMyQuestions(Integer userId, String status, String keyword,
                                                    int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<ExpertQuestion> list = questionMapper.selectList(userId, null, status, null, keyword);
        return new PageInfo<ExpertQuestion>(list);
    }

    @Override
    public PageInfo<ExpertQuestion> listPendingAssignments(int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<ExpertQuestion>(questionMapper.selectList(null, null, "PENDING_ASSIGN", null, null));
    }

    @Override
    public ExpertQuestion getQuestion(Integer qId) {
        return questionMapper.selectById(qId);
    }

    @Override
    public List<ExpertReply> listReplies(Integer qId) {
        return replyMapper.selectList(qId, null);
    }

    @Override
    @Transactional
    public ExpertQuestion createQuestion(Integer userId, String title, String background, boolean isPublic) {
        if (title == null || title.trim().isEmpty()) {
            throw new BusinessException("问题标题不能为空");
        }
        if (title.trim().length() > 120) {
            throw new BusinessException("问题标题不能超过 120 个字符");
        }
        if (background != null && background.length() > 5000) {
            throw new BusinessException("问题描述不能超过 5000 个字符");
        }
        ExpertQuestion q = new ExpertQuestion();
        q.setQuestionNo("Q" + System.currentTimeMillis());
        q.setAskerId(userId);
        q.setTitle(title.trim());
        q.setBackground(background == null ? null : background.trim());
        q.setStatus("PENDING_ASSIGN");
        q.setIsPublic(isPublic ? 1 : 0);
        q.setCreatedAt(LocalDateTime.now());
        questionMapper.insert(q);
        return q;
    }

    @Override
    @Transactional
    public void updateQuestionVisibility(ExpertQuestion question) {
        questionMapper.update(question);
    }

    // ============== 专家复核 ==============

    @Override
    public List<Map<String, Object>> getPendingVerifications(Integer expertId) {
        List<Map<String, Object>> result = new ArrayList<>();

        // 1) 待复核的观察：audit_status = 0
        List<BizObservation> pendingObs = observationMapper.selectList(null, null, null, null, 0);
        for (BizObservation obs : pendingObs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", "OBSERVATION");
            m.put("id", obs.getObsId());
            m.put("speciesId", obs.getSpeciesId());
            m.put("description", obs.getDescription());
            m.put("obsDate", obs.getObsDate());
            m.put("createdAt", obs.getCreatedAt());
            result.add(m);
        }

        // 2) 待复核的识别结果：尚未被任何专家复核过的
        List<IdentifyResult> allResults = identifyResultMapper.selectList(null, null);
        for (IdentifyResult ir : allResults) {
            if ("PENDING".equals(ir.getReviewStatus()) && verificationMapper.count("IDENTIFY", ir.getResultId()) == 0) {
                IdentifyTask task = identifyTaskMapper.selectById(ir.getTaskId());
                if (task == null) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "IDENTIFY");
                m.put("id", ir.getResultId());
                m.put("taskId", ir.getTaskId());
                m.put("fileId", task.getFileId());
                m.put("mediaType", task.getMediaType());
                m.put("subType", task.getSubType());
                m.put("candidate", ir);
                m.put("speciesId", ir.getSpeciesId());
                m.put("score", ir.getScore());
                m.put("background", ir.getReviewBackground());
                m.put("requestedAt", ir.getReviewRequestedAt());
                m.put("createdAt", ir.getCreatedAt());
                result.add(m);
            }
        }

        return result;
    }

    @Override
    @Transactional
    public BizVerification verify(Integer expertId, String targetType, Integer targetId,
                                  String conclusion, String opinion) {
        // expertId 是专家档案主键，不是用户主键。
        ExpertProfile p = profileMapper.selectById(expertId);
        if (p == null || p.getAuditStatus() == null || p.getAuditStatus() != 1) {
            throw new BusinessException("当前用户不是已认证专家");
        }
        if (!"IDENTIFY".equals(targetType) && !"OBSERVATION".equals(targetType)) {
            throw new BusinessException("复核对象类型不正确");
        }
        if (!"CONFIRM".equals(conclusion) && !"NEED_MORE".equals(conclusion)
                && !"UNCERTAIN".equals(conclusion)) {
            throw new BusinessException("复核结论不正确");
        }
        if (opinion != null && opinion.length() > 1000) {
            throw new BusinessException("复核意见不能超过 1000 个字符");
        }
        if ("IDENTIFY".equals(targetType)) {
            IdentifyResult pending = identifyResultMapper.lockResult(targetId);
            if (pending == null || !"PENDING".equals(pending.getReviewStatus())) {
                throw new BusinessException("该识别结果未申请复核或已处理");
            }
            if (opinion == null || opinion.trim().isEmpty()) throw new BusinessException("请填写复核意见");
        }
        if ("OBSERVATION".equals(targetType) && observationMapper.selectById(targetId) == null) {
            throw new BusinessException("观察记录不存在");
        }

        // 不允许对同一 target 重复复核（幂等）
        int existing = verificationMapper.count(targetType, targetId);
        if (existing > 0) {
            throw new BusinessException("该记录已被复核");
        }

        BizVerification v = new BizVerification();
        v.setTargetType(targetType);
        v.setTargetId(targetId);
        // 数据表 verifier_id 保存实际登录用户，而不是专家档案主键。
        v.setVerifierId(p.getUserId());
        v.setConclusion(conclusion);
        v.setOpinion(opinion);
        v.setCreatedAt(LocalDateTime.now());
        verificationMapper.insert(v);
        if ("IDENTIFY".equals(targetType)) {
            IdentifyResult result = identifyResultMapper.selectById(targetId);
            result.setReviewStatus("COMPLETED");
            identifyResultMapper.update(result);
            IdentifyTask task = identifyTaskMapper.selectById(result.getTaskId());
            if (task != null && task.getSubmitterId() != null) {
                notificationService.send(task.getSubmitterId(), "您的识别结果已有专家复核结论",
                        "IDENTIFY", targetId);
            }
        } else if ("OBSERVATION".equals(targetType)) {
            BizObservation observation = observationMapper.selectById(targetId);
            observation.setAuditStatus("CONFIRM".equals(conclusion) ? 1 : 2);
            observationMapper.update(observation);
            if (observation.getObserverId() != null) {
                notificationService.send(observation.getObserverId(), "您的观察记录已有专家复核结论",
                        "OBSERVATION", targetId);
            }
        }
        return v;
    }
}
