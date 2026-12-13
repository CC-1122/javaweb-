package com.senzhi.controller;

import com.senzhi.entity.BizFile;
import com.senzhi.entity.BizSample;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.BizFileMapper;
import com.senzhi.mapper.CommunityPostMapper;
import com.senzhi.mapper.SampleQueryMapper;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * 文件内容读取控制器 —— 按 fileId 受控地把图片/音频/文档内容返回给浏览器，支持 HTTP Range（可拖动进度条、断点续播）。
 * <p>调用链：页面/播放器 &lt;img src&gt; / &lt;audio src&gt; → 本类 → BizFileMapper / SampleQueryMapper / CommunityPostMapper
 * → biz_file（另查 biz_sample、社区帖子判断能否公开）→ 读 classpath 演示素材或 upload.store.path 下的磁盘文件。</p>
 * <p>权限：无 @RequireRole，但 canRead 逐次判断——打包的演示素材和已发布社区帖子里的图片游客可看；
 * 本人上传的、管理员/超管/专家可看全部；其余登录用户仅能看已进入有效样本库且不涉及受限观察的文件。都不满足则返回 403。</p>
 * <p>作者：森知团队</p>
 */
/**
 * 文件内容读取接口（受控访问 + Range 支持）。
 * 支持两类存储位置：
 *   1) classpath:static/media/...  —— 随工程打包的演示素材；
 *   2) 磁盘绝对路径 / 相对 upload.store.path —— 用户上传的文件。
 */
@RestController
@RequestMapping("/api/file")
public class FileContentController {

    private static final int BUFFER_SIZE = 8192;
    private static final String CLASSPATH_PREFIX = "classpath:";

    @Autowired private BizFileMapper fileMapper;
    @Autowired private CommunityPostMapper communityPostMapper;
    @Autowired private SampleQueryMapper sampleQueryMapper;
    @Autowired private SysUserRoleService userRoleService;

    @Value("${upload.store.path:/opt/senzhi/uploads/}")
    private String uploadPath;

    /**
     * GET /api/file/{fileId}/content 输出文件二进制流（图片/音频/文档预览与播放的统一出口）。
     * <p>流程：查 biz_file → 权限判断 → 定位存储（classpath 演示素材或磁盘文件）→ 解析 Range 头 → 返回 200 全量或 206 分段。</p>
     * @param fileId 文件 ID（路径参数，对应 biz_file.file_id）
     * @param request 当前请求，用于取登录用户判断权限、读取 Range 头
     * @param response 响应对象，直接写状态码、Content-Type、Content-Range 与文件字节流
     * @throws IOException 读文件或写响应流出错
     */
    @GetMapping("/{fileId}/content")
    public void content(@PathVariable Integer fileId,
                        HttpServletRequest request,
                        HttpServletResponse response) throws IOException {
        BizFile bizFile = fileMapper.selectById(fileId);
        if (bizFile == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "文件不存在");
            return;
        }
        if (!canRead(bizFile, request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "无权访问该文件");
            return;
        }

        String storedPath = bizFile.getStoredPath();
        byte[] data = null;      // classpath 资源直接读入内存（演示素材体积小）
        File file = null;        // 磁盘文件走流式读取

        if (storedPath != null && storedPath.startsWith(CLASSPATH_PREFIX)) {
            String location = storedPath.substring(CLASSPATH_PREFIX.length());
            ClassPathResource resource = new ClassPathResource(location);
            if (!resource.exists()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "内置素材不存在");
                return;
            }
            InputStream in = resource.getInputStream();
            try {
                data = readAll(in);
            } finally {
                in.close();
            }
        } else {
            file = resolve(storedPath);
            if (!file.exists() || !file.isFile()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "文件未落盘");
                return;
            }
        }

        long length = data != null ? data.length : file.length();
        String mime = bizFile.getMimeType();
        response.setContentType(mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
        response.setHeader("Accept-Ranges", "bytes");
        response.setHeader("Cache-Control", "private, max-age=600");
        response.setHeader("Content-Disposition", "inline");

        long start = 0L;
        long end = length - 1L;
        boolean partial = false;

        String range = request.getHeader("Range");
        if (range != null && range.startsWith("bytes=")) {
            String spec = range.substring("bytes=".length()).trim();
            int comma = spec.indexOf(',');
            if (comma > 0) spec = spec.substring(0, comma);
            int dash = spec.indexOf('-');
            if (dash >= 0) {
                String from = spec.substring(0, dash).trim();
                String to = spec.substring(dash + 1).trim();
                try {
                    if (from.isEmpty()) {
                        long suffix = Long.parseLong(to);
                        if (suffix > 0) {
                            start = Math.max(0L, length - suffix);
                            end = length - 1L;
                            partial = true;
                        }
                    } else {
                        start = Long.parseLong(from);
                        if (!to.isEmpty()) end = Long.parseLong(to);
                        if (end >= length) end = length - 1L;
                        partial = (start >= 0 && start <= end);
                    }
                } catch (NumberFormatException ignore) {
                    partial = false;
                    start = 0L;
                    end = length - 1L;
                }
            }
        }

        if (partial) {
            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
            response.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + length);
            response.setContentLengthLong(end - start + 1L);
        } else {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentLengthLong(length);
            start = 0L;
            end = length - 1L;
        }

        if (data != null) {
            OutputStream out = response.getOutputStream();
            out.write(data, (int) start, (int) (end - start + 1L));
            out.flush();
            return;
        }

        InputStream in = new FileInputStream(file);
        try {
            OutputStream out = response.getOutputStream();
            long skipped = 0L;
            while (skipped < start) {
                long n = in.skip(start - skipped);
                if (n <= 0) break;
                skipped += n;
            }
            byte[] buf = new byte[BUFFER_SIZE];
            long remaining = end - start + 1L;
            while (remaining > 0) {
                int want = (int) Math.min((long) BUFFER_SIZE, remaining);
                int n = in.read(buf, 0, want);
                if (n == -1) break;
                out.write(buf, 0, n);
                remaining -= n;
            }
            out.flush();
        } finally {
            in.close();
        }
    }

    /** 私有辅助：判断当前访问者能否读这个文件（演示素材公开、本人可读、专家/管理员可读、有效样本库文件可读、已发布帖子图片可读）。 */
    private boolean canRead(BizFile file, HttpServletRequest request) {
        // 随应用发布的教育演示素材可公开访问，不包含用户精确位置或私密附件。
        if (file.getStoredPath() != null && file.getStoredPath().startsWith(CLASSPATH_PREFIX)) {
            return true;
        }
        SysUser user = SessionUtil.getUser(request);
        if (user != null && user.getUserId().equals(file.getUploaderId())) return true;
        if (user == null) return publishedImage(file);

        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN")
                || roles.contains("EXPERT"))) {
            return true;
        }
        // 已进入有效样本库的媒体允许登录用户在样本详情中预览。
        BizSample sample = sampleQueryMapper.selectByFileId(file.getFileId());
        return (sample != null && (sample.getDeletedFlag() == null || sample.getDeletedFlag() == 0)
                && sampleQueryMapper.countRestrictedObservations(file.getFileId()) == 0)
                || publishedImage(file);
    }

    /** 私有辅助：该图片是否已被用于某篇已发布社区帖子（是则可匿名访问）；表结构不含该字段时按不可访问处理。 */
    private boolean publishedImage(BizFile file) {
        try {
            return communityPostMapper.countPublishedByImage(file.getFileId()) > 0;
        } catch (org.springframework.jdbc.BadSqlGrammarException e) {
            String state = e.getSQLException().getSQLState();
            if ("42S22".equals(state) || "42122".equals(state)) return false;
            throw e;
        }
    }

    /** 私有辅助：把输入流一次性读进内存（仅用于体积小的 classpath 演示素材）。 */
    private byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[BUFFER_SIZE];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    /** 私有辅助：把 storedPath 解析成磁盘 File，并做目录穿越校验，越界时返回一个不存在的占位文件。 */
    /** 优先按绝对路径读取；否则拼到上传根目录 */
    private File resolve(String storedPath) {
        if (storedPath == null || storedPath.isEmpty()) {
            return new File(uploadPath, "__missing__");
        }
        File f = new File(storedPath);
        if (f.isAbsolute() && f.exists()) return f;
        File resolved = new File(uploadPath, storedPath);
        try {
            String base = new File(uploadPath).getCanonicalPath();
            String candidate = resolved.getCanonicalPath();
            if (!candidate.equals(base) && !candidate.startsWith(base + File.separator)) {
                return new File(uploadPath, "__missing__");
            }
        } catch (IOException e) {
            return new File(uploadPath, "__missing__");
        }
        return resolved;
    }
}
