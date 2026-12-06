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

/** 操作日志查询（任务书 8(2)） */
@RestController
@RequestMapping("/api/admin/log")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class OperationLogController extends BaseController {

    @Autowired private SysOperationLogMapper logMapper;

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
