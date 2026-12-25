package com.senzhi.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.entity.SysOperationLog;
import com.senzhi.mapper.SysOperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 操作日志查询控制器 —— 管理端按操作人、操作名、结果分页检索系统操作日志。
 * <p>调用链：管理端日志页面 → 本类 → SysOperationLogMapper.selectList → sys_operation_log 表。</p>
 * <p>权限：整类标注 @RequireRole({"ADMIN", "SUPER_ADMIN"})，只有管理员可查；游客和其他角色 403。</p>
 * <p>作者：森知团队</p>
 */
/** 操作日志查询（任务书 8(2)） */
@RestController
@RequestMapping("/api/admin/log")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OperationLogController extends BaseController {

    @Autowired private SysOperationLogMapper logMapper;

    /**
     * GET /api/admin/log/list 分页查询操作日志。
     * @param operatorId 操作人用户 ID，可选，传了就只看该用户的操作
     * @param operation 操作名称关键字，可选，用于模糊匹配操作描述
     * @param result 操作结果，可选，例如成功/失败
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 20；非法值（≤0 或 &gt;100）会被纠正为 10
     * @return Result.data 为 PageInfo，其中 list 是 SysOperationLog 列表（含操作人、操作内容、IP、时间、结果等），并带 total/pages 等分页信息
     */
    @GetMapping("/list")
    public Result<PageInfo<SysOperationLog>> list(
            @RequestParam(required = false) Integer operatorId,
            @RequestParam(required = false) String operation,
            @RequestParam(required = false) String result,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<SysOperationLog> list = logMapper.selectList(operatorId, operation, result);
        return Result.ok(new PageInfo<SysOperationLog>(list));
    }
}
