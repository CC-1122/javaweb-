package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysNotification;
import com.senzhi.entity.SysUser;
import com.senzhi.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 系统通知 Controller */
@RestController
@RequestMapping("/api/notification")
public class NotificationController extends BaseController {

    @Autowired private NotificationService notificationService;

    /** 我的通知列表（分页） */
    @GetMapping("/my")
    public Result<PageInfo<SysNotification>> my(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        PageInfo<SysNotification> info = notificationService.listByUser(
            user.getUserId(), pageNum, pageSize);
        return Result.ok(info);
    }

    /** 未读数量 */
    @GetMapping("/unread-count")
    public Result<Map<String, Integer>> unreadCount(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        int count = notificationService.countUnread(user.getUserId());
        Map<String, Integer> data = new java.util.HashMap<>();
        data.put("unreadCount", count);
        return Result.ok(data);
    }

    /** 单条标记已读 */
    @PostMapping("/{id}/read")
    public Result<?> markRead(@PathVariable Integer id, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        notificationService.markRead(id, user.getUserId());
        return Result.ok();
    }

    /** 全部标记已读 */
    @PostMapping("/read-all")
    public Result<?> markAllRead(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        notificationService.markAllRead(user.getUserId());
        return Result.ok("已全部标记为已读");
    }
}
