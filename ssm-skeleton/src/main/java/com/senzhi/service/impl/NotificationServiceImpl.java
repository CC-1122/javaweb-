package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.SysNotification;
import com.senzhi.mapper.SysNotificationMapper;
import com.senzhi.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 系统通知 Service 实现 */
// 职责：NotificationService 的实现。负责通知落库、按用户分页查询、未读数统计与已读状态更新。
// 调用方：各业务 Service（发通知）、NotificationController（查看与已读）；依赖：SysNotificationMapper。
// 关键规则：发送时强制 isRead=0；标记已读前必须比对 receiverId，防止越权操作他人通知；重复标记已读直接返回，保证幂等。
// 作者：森知团队
@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired private SysNotificationMapper notifMapper;

    @Override
    @Transactional
    // 关键步骤：1. 校验接收人与内容非空；2. 组装通知实体（isRead=0、创建时间为当前时间）；3. 插入并回填主键后返回。
    public SysNotification send(Integer receiverId, String content, String targetType, Integer targetId) {
        if (receiverId == null) throw new BusinessException("接收人不能为空");
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("通知内容不能为空");
        }
        SysNotification notif = new SysNotification();
        notif.setReceiverId(receiverId);
        notif.setContent(content);
        notif.setTargetType(targetType);
        notif.setTargetId(targetId);
        notif.setIsRead(0);
        notif.setCreatedAt(LocalDateTime.now());
        notifMapper.insert(notif);
        return notif;
    }

    @Override
    @Transactional
    // 简单委托：复用 send，业务关联字段（targetType/targetId）传 null。
    public SysNotification sendToUser(Integer userId, String content) {
        return send(userId, content, null, null);
    }

    @Override
    // 关键步骤：1. 纠正非法的每页条数；2. PageHelper 分页；3. 按接收人查询（是否已读不过滤，前台自行区分样式）。
    public PageInfo<SysNotification> listByUser(Integer userId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<SysNotification> list = notifMapper.selectList(userId, null, null);
        return new PageInfo<>(list);
    }

    @Override
    // 委托 Mapper 做 count，isRead=0 表示只统计未读。
    public int countUnread(Integer userId) {
        return notifMapper.count(userId, 0);
    }

    @Override
    @Transactional
    // 关键步骤：1. 查通知，不存在抛异常；2. 比对 receiverId，不是本人则抛"无权操作该通知"；3. 已读则直接返回（幂等）；4. 只更新 isRead 字段。
    public void markRead(Integer notifId, Integer userId) {
        SysNotification notif = notifMapper.selectById(notifId);
        if (notif == null) throw new BusinessException("通知不存在");
        if (!notif.getReceiverId().equals(userId)) {
            throw new BusinessException("无权操作该通知");
        }
        if (notif.getIsRead() != null && notif.getIsRead() == 1) {
            return; // 已读过，直接返回
        }
        SysNotification update = new SysNotification();
        update.setNotifId(notifId);
        update.setIsRead(1);
        notifMapper.update(update);
    }

    @Override
    @Transactional
    // 关键步骤：1. 查出该用户全部未读通知；2. 逐条把 isRead 置 1（在同一个事务内，避免只成功一半）。
    public void markAllRead(Integer userId) {
        List<SysNotification> unreadList = notifMapper.selectList(userId, 0, null);
        for (SysNotification notif : unreadList) {
            SysNotification update = new SysNotification();
            update.setNotifId(notif.getNotifId());
            update.setIsRead(1);
            notifMapper.update(update);
        }
    }
}
