package com.senzhi.service;

import com.github.pagehelper.PageInfo;
import com.senzhi.entity.SysNotification;

/** 系统通知服务 */
public interface NotificationService {

    /** 发送通知（带业务关联 targetType + targetId） */
    SysNotification send(Integer receiverId, String content, String targetType, Integer targetId);

    /** 简单发送：仅接收人 + 内容 */
    SysNotification sendToUser(Integer userId, String content);

    /** 按用户分页查询通知列表 */
    PageInfo<SysNotification> listByUser(Integer userId, int pageNum, int pageSize);

    /** 查询未读数量 */
    int countUnread(Integer userId);

    /** 标记单条通知已读 */
    void markRead(Integer notifId, Integer userId);

    /** 全部标记为已读 */
    void markAllRead(Integer userId);
}
