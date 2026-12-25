package com.senzhi.mapper;

import com.senzhi.entity.SysNotification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 系统通知 Mapper */
/**
 * SysNotificationMapper —— 对应数据库 sys_notification 表（站内通知表）。
 * <p>SQL 实现位于 resources/mapper/SysNotificationMapper.xml。</p>
 * <p>主要用途：通知中心模块，负责系统通知的写入、已读状态维护与消息列表查询。</p>
 * <p>作者：森知团队</p>
 */
public interface SysNotificationMapper {
    /**
     * 按接收人、已读标记、关联业务类型查询通知。
     *
     * @param receiverId 接收人 ID（sys_user.user_id），null 表示不限
     * @param isRead 已读标记：0 未读 / 1 已读，null 表示不限
     * @param targetType 关联业务类型（如 TASK、REPORT、QUESTION），null 表示不限
     * @return 通知列表
     */
    List<SysNotification> selectList(@Param("receiverId") Integer receiverId,
                                     @Param("isRead") Integer isRead,
                                     @Param("targetType") String targetType);

    /**
     * 按主键查询通知详情。
     *
     * @param notifId 通知主键（sys_notification.notif_id）
     * @return 通知实体；不存在时返回 null
     */
    SysNotification selectById(@Param("notifId") Integer notifId);

    /**
     * 新增通知（业务事件触发时写入）。
     *
     * @param entity 通知实体，含接收人、标题、内容、关联业务与已读标记
     * @return 影响行数，1 表示成功
     */
    int insert(SysNotification entity);
    /**
     * 按主键更新通知（主要是标记已读）。
     *
     * @param entity 通知实体，按 notifId 定位
     * @return 影响行数
     */
    int update(SysNotification entity);
    /**
     * 按主键删除通知。
     *
     * @param notifId 通知主键
     * @return 影响行数
     */
    int deleteById(@Param("notifId") Integer notifId);
    /**
     * 统计通知条数（指定 isRead = 0 时即未读数，用于小红点）。
     *
     * @param receiverId 接收人 ID，null 表示不限
     * @param isRead 已读标记：0 未读 / 1 已读，null 表示不限
     * @return 通知条数
     */
    int count(@Param("receiverId") Integer receiverId,
              @Param("isRead") Integer isRead);
}
