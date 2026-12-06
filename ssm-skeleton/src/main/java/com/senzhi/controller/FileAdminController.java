package com.senzhi.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.entity.BizFile;
import com.senzhi.mapper.BizFileMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.List;

/** 文件管理（管理端）：列表、引用检查、删除 */
@RestController
@RequestMapping("/api/admin/file")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class FileAdminController extends BaseController {

    @Autowired private BizFileMapper fileMapper;
    @Autowired private JdbcTemplate jdbc;

    /** 文件列表：名称模糊 + 类型筛选 */
    @GetMapping("/list")
    public Result<PageInfo<BizFile>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) Integer uploaderId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<BizFile> list = fileMapper.selectList(keyword, fileType, uploaderId);
        return Result.ok(new PageInfo<BizFile>(list));
    }

    /** 引用数：样本 / 识别任务 */
    @GetMapping("/{fileId}/refs")
    public Result<Integer> refs(@PathVariable Integer fileId) {
        return Result.ok(countRefs(fileId));
    }

    /** 删除：被业务引用时拒绝，同时删除磁盘文件 */
    @DeleteMapping("/{fileId}")
    public Result<?> delete(@PathVariable Integer fileId, HttpServletRequest req) {
        BizFile f = fileMapper.selectById(fileId);
        if (f == null) throw new BusinessException(404, "文件不存在");
        int refs = countRefs(fileId);
        if (refs > 0) {
            throw new BusinessException(400, "文件已被 " + refs + " 处业务引用，不能删除");
        }
        fileMapper.deleteById(fileId);
        try {
            if (f.getStoredPath() != null) {
                new File(f.getStoredPath()).delete();
            }
        } catch (Exception ignore) {
            // 磁盘删除失败不影响数据库记录删除
        }
        return Result.ok("文件已删除");
    }

    private int countRefs(Integer fileId) {
        Integer n = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM biz_sample WHERE file_id = ? AND deleted_flag = 0) " +
                "+ (SELECT COUNT(*) FROM identify_task WHERE file_id = ?)",
                Integer.class, fileId, fileId);
        return n == null ? 0 : n;
    }
}
