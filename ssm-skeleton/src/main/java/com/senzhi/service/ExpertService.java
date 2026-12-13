package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.BizVerification;
import com.senzhi.entity.ExpertProfile;
import com.senzhi.entity.ExpertQuestion;
import com.senzhi.entity.ExpertReply;

import java.util.List;
import java.util.Map;

/** 专家服务 —— 认证 + 问题 + 复核 全链路 */
// 职责：管理"专家"这条业务主线——专家资料申请与审核、用户提问与专家接单/拒接/回复、问题关闭，以及专家对识别结果的复核。
// 调用方：ExpertController（专家端）、ExpertAdminController（管理端）、CommunityController（用户提问）；依赖：ExpertProfile/ExpertQuestion/ExpertReply/BizVerification 相关 Mapper、NotificationService、IdentifyService。
// 关键规则：问题有状态机（待指派→待接单→处理中→已回复→已关闭），接单/回复前必须校验"问题是否指派给了本专家"；专家资料需审核通过（auditStatus=1）才能接单；带 userId 的重载通常先按 userId 反查 expertId 再做归属校验。
// 作者：森知团队
public interface ExpertService {

    // ========== 专家认证相关 ==========

    /** 专家申请 —— Controller 用，含 certFileId */
    // 入参 userId：申请人；fieldDirection：擅长领域；bio：个人简介；certFileId：证明材料附件主键。
    // 返回：新建的专家资料（auditStatus=0 待审核）；异常：重复申请、材料缺失时抛 BusinessException。
    ExpertProfile apply(Integer userId, String fieldDirection, String bio, Integer certFileId);

    /** 专家申请 —— 任务清单简化版（certFileId 内部设为 null） */
    // 入参 userId：申请人；fieldDirection：擅长领域；bio：个人简介；返回：待审核的专家资料。
    // 与 apply 的区别：不校验证明材料（兼容早期前端未上传材料的提交流程）。
    ExpertProfile applyExpert(Integer userId, String fieldDirection, String bio);

    /** 专家审核 —— Controller 用 */
    // 入参 profileId：专家资料主键；auditStatus：1 通过 / 2 驳回；auditComment：审核意见；auditorId：审核人。
    // 副作用：更新审核状态并通知申请人；异常：资料不存在、已审核过时抛 BusinessException。
    void audit(Integer profileId, Integer auditStatus, String auditComment, Integer auditorId);

    /** 专家审核 —— 任务清单版 */
    // 入参 profileId：专家资料主键；status：1 通过 / 2 驳回；comment：审核意见；auditorId：审核人；行为与 audit 一致，仅参数命名不同。
    void auditExpert(Integer profileId, Integer status, String comment, Integer auditorId);

    /** 按 userId 查专家资料 —— Controller 用 */
    // 入参 userId：用户主键；返回：该用户的专家资料，不是专家时返回 null。
    ExpertProfile getByUserId(Integer userId);

    /** 按 userId 查专家资料 —— 任务清单版 */
    // 入参 userId：用户主键；返回：该用户的专家资料，不存在时返回 null；与 getByUserId 等价。
    ExpertProfile getProfileByUser(Integer userId);

    /** 列出待审核专家资料（给管理员分页展示）—— Controller 用 */
    // 入参 pageNum/pageSize：分页参数；返回：auditStatus=0 的专家资料列表（由实现内部用 PageHelper 分页）。
    List<ExpertProfile> listPendingAudit(int pageNum, int pageSize);

    /**
     * 列出当前可接单的专家（审核通过且启用）。
     * @return 可指派的专家资料列表，用于管理员指派问题时的下拉选择
     */
    List<ExpertProfile> listAvailableExperts();

    /** 专家自身提交更多核实资料 —— Controller 用 */
    // 入参 expertId：专家资料主键；userId：当前用户（必须是该专家本人）；certFileId：新增证明材料附件；fieldDirection：更新后的擅长领域。
    // 副作用：写入核实记录并可能把资料状态重置为待审核；异常：非本人操作、资料不存在时抛 BusinessException。
    void submitVerification(Integer expertId, Integer userId, Integer certFileId, String fieldDirection);

    // ========== 专家问题处理 ==========

    /** 管理员将问题指派给专家 —— 任务清单 */
    // 入参 questionId：问题主键；expertId：目标专家资料主键；operatorId：操作人（管理员）。
    // 副作用：问题状态变为"已指派"并通知专家；异常：问题已被指派、专家不可用时抛 BusinessException。
    void assignQuestion(Integer questionId, Integer expertId, Integer operatorId);

    /** 专家视角查询问题列表 —— Controller 用（返回 List，BaseController.toPage 包装） */
    // 入参 expertId：专家资料主键；status：问题状态过滤，null 表示全部；pageNum/pageSize：分页参数；返回：指派给该专家的问题列表。
    List<ExpertQuestion> listQuestions(Integer expertId, String status, int pageNum, int pageSize);

    /** 专家视角查询问题列表 —— 任务清单（返回 PageInfo，支持关键词） */
    // 与 listQuestions 的区别：直接返回 PageInfo 并支持 keyword 在问题标题/正文中模糊匹配。
    PageInfo<ExpertQuestion> getQuestionsByExpert(Integer expertId, String status,
                                                   String keyword, int pageNum, int pageSize);

    /** 专家接单 —— Controller 用（参数是 userId，内部映射到 expertId 校验） */
    // 入参 questionId：问题主键；userId：当前登录用户，实现中先按 userId 查专家资料再校验"问题是否指派给我"。
    // 异常：问题不存在、未指派给该专家、状态不允许接单时抛 BusinessException。
    void acceptQuestion(Integer questionId, Integer userId);

    /** 专家接单 —— 任务清单版 */
    // 入参 questionId：问题主键；expertId：专家资料主键；直接把问题状态从"待接单"改为"处理中"。
    void acceptQuestionAsExpert(Integer questionId, Integer expertId);

    /** 专家拒接 —— Controller 用（userId 版本） */
    // 入参 questionId：问题主键；userId：当前用户（内部映射为 expertId）；reason：拒接原因，会反馈给用户与管理端。
    void rejectQuestion(Integer questionId, Integer userId, String reason);

    /** 专家拒接 —— 任务清单版 */
    // 入参 questionId：问题主键；expertId：专家资料主键；reason：拒接原因；异常：非指派专家或状态不允许时抛出。
    void rejectQuestionAsExpert(Integer questionId, Integer expertId, String reason);

    /** 专家提交回复 —— Controller 用（reply 方法名，含 mediaRefs） */
    // 入参 questionId：问题主键；expertId：专家资料主键；content：回复正文；mediaRefs：回复引用的图片/音频等附件标识（逗号分隔或 JSON）。
    // 返回：新建的专家回复；副作用：问题状态置为"已回复"并通知提问人。
    ExpertReply reply(Integer questionId, Integer expertId, String content, String mediaRefs);

    /** 专家提交回复 —— 任务清单版 */
    // 入参 questionId：问题主键；expertId：专家资料主键；content：回复正文；不携带媒体引用，适用于纯文字回复。
    ExpertReply replyQuestion(Integer questionId, Integer expertId, String content);

    /**
     * 请用户补充材料（专家向提问人索取更多信息）。
     * @param questionId 问题主键
     * @param userId 当前用户（专家本人），实现中映射为 expertId 做校验
     * @param content 需要用户补充的内容说明
     * @throws com.senzhi.common.result.BusinessException 非该问题的专家或状态不允许时抛出
     */
    void requestSupply(Integer questionId, Integer userId, String content);

    /**
     * 用户提交补充材料。
     * @param questionId 问题主键
     * @param userId 当前用户（提问人本人）
     * @param content 补充的说明或材料引用
     * @throws com.senzhi.common.result.BusinessException 非提问人、问题不存在时抛出
     */
    void supplyQuestion(Integer questionId, Integer userId, String content);

    /** 管理员关闭问题 —— 任务清单 */
    // 入参 questionId：问题主键；operatorId：操作人（管理员）；副作用：问题置为已关闭并通知相关人。
    void closeQuestion(Integer questionId, Integer operatorId);

    // ========== 公开问题 API（所有人可看 + 用户可提问） ==========

    /** 公开问题列表（所有用户可浏览，默认仅已分配专家或已关闭的问题） */
    // 入参 status：状态过滤，null 时只返回对外可见的问题；keyword：标题/正文模糊匹配；pageNum/pageSize：分页参数。
    PageInfo<ExpertQuestion> listPublicQuestions(String status, String keyword, int pageNum, int pageSize);

    /**
     * 我提出的问题列表。
     * @param userId 提问人用户主键
     * @param status 状态过滤，null 表示全部
     * @param keyword 标题/正文模糊匹配关键字，null 表示不过滤
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的问题列表（含专家回复状态）
     */
    PageInfo<ExpertQuestion> listMyQuestions(Integer userId, String status, String keyword,
                                             int pageNum, int pageSize);

    /**
     * 待指派问题列表（管理员筛选待分配专家的问题）。
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的问题列表，状态为"待指派"
     */
    PageInfo<ExpertQuestion> listPendingAssignments(int pageNum, int pageSize);

    /** 单个问题详情 */
    // 入参 qId：问题主键；返回：问题实体（含提问人、状态、指派专家等）；不存在时返回 null 或抛 BusinessException。
    ExpertQuestion getQuestion(Integer qId);

    /** 问题的回答列表 */
    // 入参 qId：问题主键；返回：该问题下全部专家回复（按时间正序），无回复时返回空列表。
    List<ExpertReply> listReplies(Integer qId);

    /** 用户发起提问 */
    // 入参 userId：提问人；title：问题标题；background：问题背景/图片说明；isPublic：true 表示公开（其他人可见），false 仅本人与专家可见。
    // 返回：新建的问题（状态初始为待指派）；异常：标题或背景为空时抛 BusinessException。
    ExpertQuestion createQuestion(Integer userId, String title, String background, boolean isPublic);

    /**
     * 修改问题的公开/私密属性。
     * @param question 含 questionId 与目标可见性字段的问题实体
     * @throws com.senzhi.common.result.BusinessException 问题不存在或已关闭时抛出
     */
    void updateQuestionVisibility(ExpertQuestion question);

    // ========== 专家复核 ==========

    /** 专家查看待复核的识别/观察记录（合并返回） —— 任务清单 */
    // 入参 expertId：专家资料主键；返回：待复核条目列表，每项含目标类型（识别结果/观察记录）、目标主键与摘要信息。
    List<Map<String, Object>> getPendingVerifications(Integer expertId);

    /** 专家提交一次复核结论 —— 任务清单 */
    // 入参 expertId：专家资料主键；targetType：复核对象类型；targetId：对象主键；conclusion：结论（如 CONFIRMED/CORRECTED）；opinion：复核意见。
    // 返回：新建的复核记录；副作用：按结论回写对应识别/观察记录的状态。
    BizVerification verify(Integer expertId, String targetType, Integer targetId,
                            String conclusion, String opinion);
}
