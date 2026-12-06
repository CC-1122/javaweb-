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
@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired private SysNotificationMapper notifMapper;

    @Override
    @Transactional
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
    public SysNotification sendToUser(Integer userId, String content) {
        return send(userId, content, null, null);
    }

    @Override
    public PageInfo<SysNotification> listByUser(Integer userId, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<SysNotification> list = notifMapper.selectList(userId, null, null);
        return new PageInfo<>(list);
    }

    @Override
    public int countUnread(Integer userId) {
        return notifMapper.count(userId, 0);
    }

    @Override
    @Transactional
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
