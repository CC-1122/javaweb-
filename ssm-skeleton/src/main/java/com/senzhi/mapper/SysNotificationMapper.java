package com.senzhi.mapper;

import com.senzhi.entity.SysNotification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 系统通知 Mapper */
public interface SysNotificationMapper {
    List<SysNotification> selectList(@Param("receiverId") Integer receiverId,
                                     @Param("isRead") Integer isRead,
                                     @Param("targetType") String targetType);

    SysNotification selectById(@Param("notifId") Integer notifId);

    int insert(SysNotification entity);
    int update(SysNotification entity);
    int deleteById(@Param("notifId") Integer notifId);
    int count(@Param("receiverId") Integer receiverId,
              @Param("isRead") Integer isRead);
}
