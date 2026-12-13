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

/**
 * 文件管理控制器（管理端）—— 列出上传过的文件、统计被业务引用的次数、删除没被引用的文件。
 * <p>调用链：管理端文件管理页 → 本类 → BizFileMapper / JdbcTemplate → biz_file 表（引用计数还会读 biz_sample、identify_task）。</p>
 * <p>权限：整类标注 @RequireRole({"ADMIN", "SUPER_ADMIN"})，只有管理员可见；游客和其他角色 403。</p>
 * <p>作者：森知团队</p>
 */
/** 文件管理（管理端）：列表、引用检查、删除 */
@RestController
@RequestMapping("/api/admin/file")
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class FileAdminController extends BaseController {

    @Autowired private BizFileMapper fileMapper;
    @Autowired private JdbcTemplate jdbc;

    /**
     * GET /api/admin/file/list 分页查询文件列表。
     * @param keyword 文件名称关键字，可选，模糊匹配
     * @param fileType 文件类型，可选（例如 image / document），用于筛选
     * @param uploaderId 上传人用户 ID，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 20；非法值（≤0 或 &gt;100）会被纠正为 10
     * @return Result.data 为 PageInfo，list 是 BizFile 列表（文件名、类型、大小、上传人、存储路径、上传时间等）
     */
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

    /**
     * GET /api/admin/file/{fileId}/refs 查询某个文件被业务引用的总次数。
     * @param fileId 文件 ID（路径参数）
     * @return Result.data 为引用次数（biz_sample 中未删除的样本数 + identify_task 中的识别任务数），0 表示可以安全删除
     */
    /** 引用数：样本 / 识别任务 */
    @GetMapping("/{fileId}/refs")
    public Result<Integer> refs(@PathVariable Integer fileId) {
        return Result.ok(countRefs(fileId));
    }

    /**
     * DELETE /api/admin/file/{fileId} 删除文件：先判断有没有被业务引用，没被引用才删库记录并尽力删除磁盘文件。
     * @param fileId 文件 ID（路径参数）
     * @param req 当前请求（保留给后续记录操作日志使用，本方法内未直接使用）
     * @return Result.data 为提示文案“文件已删除”
     * @throws BusinessException 404 文件不存在；400 文件已被 N 处业务引用，不能删除
     */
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

    /** 私有辅助：统计文件的引用数 = 未删除样本数 + 识别任务数。 */
    private int countRefs(Integer fileId) {
        Integer n = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM biz_sample WHERE file_id = ? AND deleted_flag = 0) " +
                "+ (SELECT COUNT(*) FROM identify_task WHERE file_id = ?)",
                Integer.class, fileId, fileId);
        return n == null ? 0 : n;
    }
}
