package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.ExpertService;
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

    private static final String ROLE_CODE_EXPERT = "EXPERT";

    private static final String Q_TO_ACCEPT   = "TO_ACCEPT";
    private static final String Q_PROCESSING  = "PROCESSING";
    private static final String Q_ANSWERED    = "ANSWERED";
    private static final String Q_CLOSED      = "CLOSED";

    // ============== 专家认证 ==============

    @Override
    @Transactional
    public ExpertProfile apply(Integer userId, String fieldDirection, String bio, Integer certFileId) {
        ExpertProfile exist = profileMapper.selectList(userId, null, null)
                .stream().findFirst().orElse(null);
        if (exist != null && exist.getAuditStatus() == 0) {
            throw new BusinessException("已有待审核的专家申请，请耐心等待");
        }

        ExpertProfile p = new ExpertProfile();
        p.setUserId(userId);
        p.setFieldDirection(fieldDirection);
        p.setBio(bio);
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
        PageHelper.startPage(pageNum, pageSize);
        return profileMapper.selectList(null, 0, null);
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

        ExpertProfile p = profileMapper.selectById(expertId);
        if (p == null || p.getAuditStatus() != 1) {
            throw new BusinessException("指定的专家不存在或未通过认证");
        }

        q.setExpertId(expertId);
        q.setAssignedAt(LocalDateTime.now());
        q.setStatus(Q_TO_ACCEPT);
        questionMapper.update(q);
    }

    @Override
    public List<ExpertQuestion> listQuestions(Integer expertId, String status,
                                               int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        if (status != null && !status.isEmpty()) {
            return questionMapper.selectList(null, expertId, status, null);
        }
        return questionMapper.selectList(null, expertId, null, null);
    }

    @Override
    public PageInfo<ExpertQuestion> getQuestionsByExpert(Integer expertId, String status,
                                                         int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<ExpertQuestion> list;
        if (status != null && !status.isEmpty()) {
            list = questionMapper.selectList(null, expertId, status, null);
        } else {
            list = questionMapper.selectList(null, expertId, null, null);
        }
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
        q.setStatus(Q_CLOSED);
        q.setClosedAt(LocalDateTime.now());
        questionMapper.update(q);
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
        return r;
    }

    @Override
    @Transactional
    public void closeQuestion(Integer questionId, Integer operatorId) {
        ExpertQuestion q = questionMapper.selectById(questionId);
        if (q == null) throw new BusinessException("问题不存在");
        q.setStatus(Q_CLOSED);
        q.setClosedAt(LocalDateTime.now());
        questionMapper.update(q);
    }

    // ============== 公开问题 API ==============

    @Override
    public PageInfo<ExpertQuestion> listPublicQuestions(String status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        // isPublic=1 只查公开问题
        List<ExpertQuestion> list = questionMapper.selectList(null, null, status, 1);
        return new PageInfo<>(list);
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
    public ExpertQuestion createQuestion(Integer userId, String title, String background) {
        ExpertQuestion q = new ExpertQuestion();
        q.setQuestionNo("Q" + System.currentTimeMillis());
        q.setAskerId(userId);
        q.setTitle(title);
        q.setBackground(background);
        q.setStatus("PENDING");
        q.setIsPublic(1);
        questionMapper.insert(q);
        return q;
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
            int vCount = verificationMapper.count("IDENTIFY", ir.getResultId());
            if (vCount == 0) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type", "IDENTIFY");
                m.put("id", ir.getResultId());
                m.put("taskId", ir.getTaskId());
                m.put("speciesId", ir.getSpeciesId());
                m.put("score", ir.getScore());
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
        // 校验专家身份
        ExpertProfile p = profileMapper.selectList(null, 1, null)
                .stream()
                .filter(ep -> ep.getUserId().equals(expertId))
                .findFirst().orElse(null);
        if (p == null) throw new BusinessException("当前用户不是已认证专家");

        // 不允许对同一 target 重复复核（幂等）
        int existing = verificationMapper.count(targetType, targetId);
        if (existing > 0) {
            throw new BusinessException("该记录已被复核");
        }

        BizVerification v = new BizVerification();
        v.setTargetType(targetType);
        v.setTargetId(targetId);
        v.setVerifierId(expertId);
        v.setConclusion(conclusion);
        v.setOpinion(opinion);
        v.setCreatedAt(LocalDateTime.now());
        verificationMapper.insert(v);
        return v;
    }
}
