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

/**
 * 系统通知控制器 —— 当前登录用户查看自己的站内通知、未读数，并把通知标记为已读。
 * <p>调用链：页面顶部小铃铛 / 通知中心 → 本类 → NotificationService → SysNotificationMapper → sys_notification 表。</p>
 * <p>权限：未加 @RequireRole，任何已登录用户（采集员、专家、管理员均可）都能访问；但每个接口内部都用 SessionUtil.requireUser(req) 取当前用户，
 * 游客（未登录）访问会由该方法抛出未登录业务异常。</p>
 * <p>作者：森知团队</p>
 */
/** 系统通知 Controller */
@RestController
@RequestMapping("/api/notification")
public class NotificationController extends BaseController {

    @Autowired private NotificationService notificationService;

    /**
     * GET /api/notification/my 分页查询“我”的通知。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 20
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageInfo，list 是 SysNotification 列表（通知标题、内容、类型、是否已读、时间等）
     */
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

    /**
     * GET /api/notification/unread-count 查询未读通知条数，用于页面红点角标。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 Map，键 unreadCount 的值是未读数量
     */
    /** 未读数量 */
    @GetMapping("/unread-count")
    public Result<Map<String, Integer>> unreadCount(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        int count = notificationService.countUnread(user.getUserId());
        Map<String, Integer> data = new java.util.HashMap<>();
        data.put("unreadCount", count);
        return Result.ok(data);
    }

    /**
     * POST /api/notification/{id}/read 把指定的一条通知标记为已读。
     * @param id 通知 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户；服务层会校验这条通知是否属于该用户
     * @return Result.data 为空，仅表示操作成功
     */
    /** 单条标记已读 */
    @PostMapping("/{id}/read")
    public Result<?> markRead(@PathVariable Integer id, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        notificationService.markRead(id, user.getUserId());
        return Result.ok();
    }

    /**
     * POST /api/notification/read-all 把我的所有未读通知一次性标记为已读。
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“已全部标记为已读”
     */
    /** 全部标记已读 */
    @PostMapping("/read-all")
    public Result<?> markAllRead(HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        notificationService.markAllRead(user.getUserId());
        return Result.ok("已全部标记为已读");
    }
}
