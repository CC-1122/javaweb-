package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.BizVerification;
import com.senzhi.entity.ExpertProfile;
import com.senzhi.entity.ExpertQuestion;
import com.senzhi.entity.ExpertReply;

import java.util.List;
import java.util.Map;

/** 专家服务 —— 认证 + 问题 + 复核 全链路 */
public interface ExpertService {

    // ========== 专家认证相关 ==========

    /** 专家申请 —— Controller 用，含 certFileId */
    ExpertProfile apply(Integer userId, String fieldDirection, String bio, Integer certFileId);

    /** 专家申请 —— 任务清单简化版（certFileId 内部设为 null） */
    ExpertProfile applyExpert(Integer userId, String fieldDirection, String bio);

    /** 专家审核 —— Controller 用 */
    void audit(Integer profileId, Integer auditStatus, String auditComment, Integer auditorId);

    /** 专家审核 —— 任务清单版 */
    void auditExpert(Integer profileId, Integer status, String comment, Integer auditorId);

    /** 按 userId 查专家资料 —— Controller 用 */
    ExpertProfile getByUserId(Integer userId);

    /** 按 userId 查专家资料 —— 任务清单版 */
    ExpertProfile getProfileByUser(Integer userId);

    /** 列出待审核专家资料（给管理员分页展示）—— Controller 用 */
    List<ExpertProfile> listPendingAudit(int pageNum, int pageSize);

    List<ExpertProfile> listAvailableExperts();

    /** 专家自身提交更多核实资料 —— Controller 用 */
    void submitVerification(Integer expertId, Integer userId, Integer certFileId, String fieldDirection);

    // ========== 专家问题处理 ==========

    /** 管理员将问题指派给专家 —— 任务清单 */
    void assignQuestion(Integer questionId, Integer expertId, Integer operatorId);

    /** 专家视角查询问题列表 —— Controller 用（返回 List，BaseController.toPage 包装） */
    List<ExpertQuestion> listQuestions(Integer expertId, String status, int pageNum, int pageSize);

    /** 专家视角查询问题列表 —— 任务清单（返回 PageInfo，支持关键词） */
    PageInfo<ExpertQuestion> getQuestionsByExpert(Integer expertId, String status,
                                                   String keyword, int pageNum, int pageSize);

    /** 专家接单 —— Controller 用（参数是 userId，内部映射到 expertId 校验） */
    void acceptQuestion(Integer questionId, Integer userId);

    /** 专家接单 —— 任务清单版 */
    void acceptQuestionAsExpert(Integer questionId, Integer expertId);

    /** 专家拒接 —— Controller 用（userId 版本） */
    void rejectQuestion(Integer questionId, Integer userId, String reason);

    /** 专家拒接 —— 任务清单版 */
    void rejectQuestionAsExpert(Integer questionId, Integer expertId, String reason);

    /** 专家提交回复 —— Controller 用（reply 方法名，含 mediaRefs） */
    ExpertReply reply(Integer questionId, Integer expertId, String content, String mediaRefs);

    /** 专家提交回复 —— 任务清单版 */
    ExpertReply replyQuestion(Integer questionId, Integer expertId, String content);

    void requestSupply(Integer questionId, Integer userId, String content);

    void supplyQuestion(Integer questionId, Integer userId, String content);

    /** 管理员关闭问题 —— 任务清单 */
    void closeQuestion(Integer questionId, Integer operatorId);

    // ========== 公开问题 API（所有人可看 + 用户可提问） ==========

    /** 公开问题列表（所有用户可浏览，默认仅已分配专家或已关闭的问题） */
    PageInfo<ExpertQuestion> listPublicQuestions(String status, String keyword, int pageNum, int pageSize);

    PageInfo<ExpertQuestion> listMyQuestions(Integer userId, String status, String keyword,
                                             int pageNum, int pageSize);

    PageInfo<ExpertQuestion> listPendingAssignments(int pageNum, int pageSize);

    /** 单个问题详情 */
    ExpertQuestion getQuestion(Integer qId);

    /** 问题的回答列表 */
    List<ExpertReply> listReplies(Integer qId);

    /** 用户发起提问 */
    ExpertQuestion createQuestion(Integer userId, String title, String background, boolean isPublic);

    void updateQuestionVisibility(ExpertQuestion question);

    // ========== 专家复核 ==========

    /** 专家查看待复核的识别/观察记录（合并返回） —— 任务清单 */
    List<Map<String, Object>> getPendingVerifications(Integer expertId);

    /** 专家提交一次复核结论 —— 任务清单 */
    BizVerification verify(Integer expertId, String targetType, Integer targetId,
                            String conclusion, String opinion);
}
