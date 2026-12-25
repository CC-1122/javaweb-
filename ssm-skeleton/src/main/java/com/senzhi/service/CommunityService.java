package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.CommunityComment;
import com.senzhi.entity.CommunityPost;
import com.senzhi.entity.CommunityReport;

import java.util.List;

/** 社区服务 —— 帖子/评论/点赞/举报 */
// 职责：自然观察社区的全部业务——发帖、审核发布、点赞评论、举报与违规处理。
// 调用方：CommunityController、CommunityAdminController；依赖：CommunityPost/Comment/Like/Report 相关 Mapper、NotificationService（审核结果通知）、附件服务。
// 关键规则：帖子有状态机 DRAFT(草稿)→PENDING(待审)→PUBLISHED(已发布)/REJECTED(驳回)，发布后还可 OFFLINE(下线)；写操作校验作者本人或管理员身份；点赞依赖唯一约束防重复。
// 作者：森知团队
public interface CommunityService {

    /** 创建帖子，状态 DRAFT */
    // 入参 authorId：作者用户主键；category：帖子分类；title/content：标题与正文；imageFileId：配图附件主键，可为空。
    // 返回：新建的帖子（status=DRAFT，需再提交审核）；异常：标题或正文为空时抛 BusinessException。
    CommunityPost createPost(Integer authorId, String category, String title, String content, Integer imageFileId);

    /** 更新帖子（草稿或退回可改） */
    // 入参 postId：帖子主键；authorId：当前用户，必须是作者本人；title/content/imageFileId：新的标题、正文与配图。
    // 异常：帖子不存在、非本人操作、当前状态不允许编辑时抛 BusinessException。
    void updatePost(Integer postId, Integer authorId, String title, String content, Integer imageFileId);

    /** 提交审核：DRAFT → PENDING */
    // 入参 postId：帖子主键；authorId：作者本人；异常：非本人、状态不是草稿（或驳回后重提场景不满足）时抛 BusinessException。
    void submitForReview(Integer postId, Integer authorId);

    /** 帖子列表分页（游客不传 status 时默认仅 PUBLISHED） */
    // 入参 category：分类过滤；status：状态过滤，null 时只返回已发布；keyword：标题/正文模糊匹配；pageNum/pageSize：分页参数。
    // 返回：分页帖子列表（附带作者昵称、点赞数等展示字段）。
    PageInfo<CommunityPost> listPosts(String category, String status, String keyword, int pageNum, int pageSize);

    /**
     * 我的帖子分页列表（含草稿、待审、驳回等全部状态）。
     * @param authorId 当前用户主键（作者）
     * @param status 状态过滤，null 表示全部状态
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的帖子列表
     */
    PageInfo<CommunityPost> listMyPosts(Integer authorId, String status, int pageNum, int pageSize);

    /** 获取帖子详情 */
    // 入参 postId：帖子主键；返回：帖子实体（含作者、图片、点赞数等）；不存在时抛 BusinessException。
    CommunityPost getPost(Integer postId);

    /** 审核帖子：auditStatus 1=通过(PUBLISHED) / 2=驳回(REJECTED) */
    // 入参 postId：帖子主键；operatorId：审核人（管理员）；auditStatus：1 通过、2 驳回；auditComment：审核意见（驳回时必填）。
    // 副作用：状态流转并给作者发送站内通知；异常：帖子不存在、状态不允许审核、无审核权限时抛 BusinessException。
    void auditPost(Integer postId, Integer operatorId, Integer auditStatus, String auditComment);

    /** 发布：PENDING → PUBLISHED */
    // 入参 postId：帖子主键；operatorId：操作人（管理员）；异常：当前状态不是待审、无权限时抛 BusinessException。
    void publishPost(Integer postId, Integer operatorId);

    /** 下线帖子：→ OFFLINE */
    // 入参 postId：帖子主键；operatorId：操作人（管理员）；效果：帖子从前台消失但数据保留，可追溯；异常：无权限或状态不允许时抛出。
    void offlinePost(Integer postId, Integer operatorId);

    /** 删除帖子（作者本人或管理员） */
    // 入参 postId：帖子主键；authorOrAdminId：当前用户，需为作者本人或管理员；异常：帖子不存在或无权限时抛 BusinessException。
    void deletePost(Integer postId, Integer authorOrAdminId);

    /** 新增评论 */
    // 入参 postId：被评论的帖子；userId：评论人；content：评论内容；返回：新建的评论；异常：帖子不存在/未发布、内容为空时抛出。
    CommunityComment addComment(Integer postId, Integer userId, String content);

    /** 删除评论（评论作者） */
    // 入参 commentId：评论主键；userId：当前用户，必须是评论作者；异常：评论不存在或非本人操作时抛 BusinessException。
    void deleteComment(Integer commentId, Integer userId);

    /** 按帖子查评论列表（游客可见，仅正常状态） */
    // 入参 postId：帖子主键；返回：该帖子的正常状态评论（按时间排序），不含已删除/隐藏评论。
    List<CommunityComment> listCommentsByPost(Integer postId);

    /** 点赞（重复点赞因唯一约束抛 BusinessException） */
    // 入参 postId：帖子主键；userId：点赞人；副作用：写入点赞记录并累加帖子的点赞计数；异常：重复点赞、帖子不存在时抛出。
    void likePost(Integer postId, Integer userId);

    /** 取消点赞 */
    // 入参 postId：帖子主键；userId：点赞人；副作用：删除点赞记录并递减点赞计数；未点赞时静默成功。
    void unlikePost(Integer postId, Integer userId);

    /** 当前用户是否已点赞该帖子（用于详情页按钮态回显） */
    // 入参 postId：帖子主键；userId：当前用户（可为空表示游客）；返回：true 已点赞、false 未点赞/未登录。
    boolean isLiked(Integer postId, Integer userId);

    /** 举报帖子或评论：targetType = POST / COMMENT */
    // 入参 targetType：举报对象类型；targetId：对象主键；userId：举报人；reason：举报理由。
    // 返回：新建的举报记录（初始待处理）；异常：对象不存在或重复举报时抛 BusinessException。
    CommunityReport report(String targetType, Integer targetId, Integer userId, String reason);

    /**
     * 举报列表分页查询（管理后台）。
     * @param status 举报处理状态过滤（如 0 待处理 / 1 已处理），null 表示全部
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页后的举报记录列表
     */
    PageInfo<CommunityReport> listReports(Integer status, int pageNum, int pageSize);

    /**
     * 处理举报：写入处理结果，可选择同时把被举报内容下线。
     * @param reportId 举报记录主键
     * @param operatorId 处理人（管理员）
     * @param status 处理结论状态（如 1 有效 / 2 无效）
     * @param result 处理说明，会展示给举报人
     * @param offline true 表示同时把被举报的帖子/评论下线
     * @throws com.senzhi.common.result.BusinessException 举报记录不存在或状态已处理时抛出
     */
    void handleReport(Integer reportId, Integer operatorId, Integer status, String result, boolean offline);
}
