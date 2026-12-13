package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.SysNotification;

/** 系统通知服务 */
// 职责：站内消息（sys_notification）的发送、列表、未读数与已读标记，是审核结果、任务分派等事件的触达通道。
// 调用方：CommunityService/ExpertService/TaskService 等业务模块（发通知）、NotificationController（用户查看与已读）。
// 关键规则：通知只读不删；标记已读必须校验通知归属，防止越权把他人通知置为已读。
// 作者：森知团队
public interface NotificationService {

    /** 发送通知（带业务关联 targetType + targetId） */
    // 入参 receiverId：接收人用户主键；content：通知正文；targetType/targetId：业务类型与业务主键，供前端点击跳转（如 POST/123）。
    // 返回：落库后的通知实体（带 notifId，默认未读）；接收人为空时返回 null 而不抛异常。
    SysNotification send(Integer receiverId, String content, String targetType, Integer targetId);

    /** 简单发送：仅接收人 + 内容 */
    // 入参 userId：接收人；content：通知正文；返回：落库后的通知实体（targetType/targetId 为空，表示普通系统公告类消息）。
    SysNotification sendToUser(Integer userId, String content);

    /** 按用户分页查询通知列表 */
    // 入参 userId：接收人；pageNum/pageSize：页码与每页条数；返回：按创建时间倒序的分页通知列表。
    PageInfo<SysNotification> listByUser(Integer userId, int pageNum, int pageSize);

    /** 查询未读数量 */
    // 入参 userId：接收人；返回：该用户未读通知条数，用于顶部红点角标。
    int countUnread(Integer userId);

    /** 标记单条通知已读 */
    // 入参 notifId：通知主键；userId：当前用户，用于校验"这条通知是不是我的"；非本人通知不生效。
    void markRead(Integer notifId, Integer userId);

    /** 全部标记为已读 */
    // 入参 userId：当前用户；效果：把该用户所有未读通知批量置为已读。
    void markAllRead(Integer userId);
}
