package com.senzhi.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** 课程基础练习：不经过 Spring/MyBatis 的 Servlet + JDBC 本人观察查询与新增。 */
/**
 * 课程基础练习：不经过 Spring/MyBatis 的 Servlet + JDBC 本人观察查询与新增。
 *
 * <p>解决的问题（教学意义）：对照“原生 JavaWeb 写法”与项目主干的 SSM 写法——
 * 这里没有 DispatcherServlet 分发、没有 MyBatis 映射、没有事务与统一异常处理，
 * 所有事情（建连接、拼 SQL、关资源、写 JSON、判登录）都手写在 Servlet 里。
 * 两个类放在同一个项目里，便于说明框架到底替我们做了什么。</p>
 *
 * <p>链路位置：Tomcat → WebSecurityFilter → AuthFilter → <b>本 Servlet</b>。
 * 它<b>不经过 Spring MVC</b>，因此在 web.xml 中直接以 &lt;servlet&gt;/&lt;servlet-mapping&gt;
 * 注册（映射到观察记录相关的 URL），请求不会进入 DispatcherServlet，
 * 也就不会经过 AuthInterceptor，更不会被 GlobalExceptionHandler 捕获，
 * 所以本类必须自己判断登录态、自己返回 JSON 错误。</p>
 *
 * <p>配置来源：web.xml 的 servlet 声明；数据库连接参数来自
 * classpath 下的 db.properties（jdbc.url / jdbc.username / jdbc.password / jdbc.driver），
 * 在 init() 中一次性读取，后续每次请求各自新建连接（不使用连接池）。</p>
 *
 * <p>注意：本类仅用于教学演示，未使用连接池、未使用参数化以外的动态 SQL，
 * 生产代码应改用 Mapper 与声明式事务。</p>
 *
 * @author 森知团队
 */
public class JdbcObservationServlet extends HttpServlet {
    /** 复用同一个 ObjectMapper，把结果 Map 序列化成 JSON 交给响应流 */
    private final ObjectMapper objectMapper = new ObjectMapper();
    /** 数据库连接串，init() 中从 db.properties 读取 */
    private String jdbcUrl;
    /** 数据库用户名，init() 中从 db.properties 读取 */
    private String jdbcUser;
    /** 数据库密码，init() 中从 db.properties 读取；仅保存在本 Servlet 实例上，不对外输出 */
    private String jdbcPassword;

    /**
     * Servlet 初始化：加载 db.properties 并注册 JDBC 驱动。
     *
     * <p>本方法只读配置、不做连接，因此启动成本低；真正建连接发生在每次 doGet/doPost 中。</p>
     *
     * @throws ServletException 配置文件缺失、读取失败或驱动类加载失败时抛出，
     *                          会导致本 Servlet 初始化失败（fail-fast，避免运行期才暴露）
     */
    @Override
    public void init() throws ServletException {
        Properties properties = new Properties();
        try (InputStream input = getServletContext().getResourceAsStream("/WEB-INF/classes/db.properties")) {
            if (input == null) throw new ServletException("数据库配置文件不存在");
            properties.load(input);
            jdbcUrl = properties.getProperty("jdbc.url");
            jdbcUser = properties.getProperty("jdbc.username");
            jdbcPassword = properties.getProperty("jdbc.password");
            Class.forName(properties.getProperty("jdbc.driver"));
        } catch (Exception e) {
            throw new ServletException("JDBC 示例初始化失败", e);
        }
    }

    /**
     * 查询“我”的观察记录列表（GET）。
     *
     * <p>步骤：① 从 Session 取登录用户，未登录直接返回 code=401 JSON（本类不经 AuthInterceptor，
     * 必须自己判）；② 准备带占位符的 SQL，条件为 observer_id = 当前用户、deleted_flag = 0，
     * 按 obs_id 倒序最多 50 条；③ DriverManager 新建连接并 prepareStatement，
     * 用 setInt 绑定用户 id（参数化，防 SQL 注入）；④ executeQuery 遍历 ResultSet，
     * 逐行放入 Map（下划线列名转驼峰 key）；⑤ try-with-resources 自动关闭
     * ResultSet/Statement/Connection；⑥ 统一以 JSON 输出 code=0 与数据。</p>
     *
     * <p>异常处理：任何 SQL 异常都返回 code=500 的通用提示，不回显堆栈，避免泄露库结构。</p>
     *
     * @param request  当前请求，用于读取 Session 登录用户
     * @param response 响应，直接写出 JSON（HTTP 状态固定 200，业务码在 code 字段）
     * @throws IOException 写响应失败
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SysUser user = SessionUtil.getUser(request);
        if (user == null) { write(response, 401, "请先登录", null); return; }
        String sql = "SELECT obs_id, obs_date, species_id, tentative_name, habitat, lng, lat, audit_status "
                + "FROM biz_observation WHERE observer_id = ? AND deleted_flag = 0 ORDER BY obs_id DESC LIMIT 50";
        List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();
        try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, user.getUserId());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Map<String, Object> row = new HashMap<String, Object>();
                    row.put("obsId", result.getInt("obs_id"));
                    row.put("obsDate", result.getDate("obs_date"));
                    row.put("speciesId", result.getObject("species_id"));
                    row.put("tentativeName", result.getString("tentative_name"));
                    row.put("habitat", result.getString("habitat"));
                    row.put("lng", result.getBigDecimal("lng"));
                    row.put("lat", result.getBigDecimal("lat"));
                    row.put("auditStatus", result.getInt("audit_status"));
                    records.add(row);
                }
            }
            write(response, 0, "success", records);
        } catch (Exception e) {
            write(response, 500, "观察记录查询失败", null);
        }
    }

    /**
     * 新增一条本人的观察记录（POST）。
     *
     * <p>步骤：① 判登录，未登录返回 401；② 解析并校验经纬度，
     * 经度绝对值须 ≤180、纬度绝对值须 ≤90，越界返回 400；
     * ③ 组装 INSERT 语句，observer_id 取当前登录用户（不信任前端传值），
     * obs_date 用 CURRENT_DATE，loc_source 固定 MANUAL，audit_status/deleted_flag 置 0；
     * ④ 参数化绑定各字段并对文本做 trim + 长度截断，产物 id 通过
     * RETURN_GENERATED_KEYS 取回；⑤ 成功返回 code=0 与新增记录 id。</p>
     *
     * <p>与 SSM 版本的差异：这里没有事务、没有统一校验框架、没有全局异常处理，
     * 所有错误分支都靠 if + write 手工返回。</p>
     *
     * @param request  当前请求，表单参数含 lng/lat/speciesId/tentativeName/habitat/description
     * @param response 响应，直接写出 JSON
     * @throws IOException 写响应失败
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SysUser user = SessionUtil.getUser(request);
        if (user == null) { write(response, 401, "请先登录", null); return; }
        try {
            BigDecimal lng = new BigDecimal(request.getParameter("lng"));
            BigDecimal lat = new BigDecimal(request.getParameter("lat"));
            if (lng.abs().compareTo(BigDecimal.valueOf(180)) > 0 || lat.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
                write(response, 400, "经纬度超出有效范围", null); return;
            }
            String sql = "INSERT INTO biz_observation "
                    + "(observer_id, species_id, tentative_name, obs_date, habitat, lng, lat, loc_source, description, audit_status, deleted_flag) "
                    + "VALUES (?, ?, ?, CURRENT_DATE, ?, ?, ?, 'MANUAL', ?, 0, 0)";
            try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
                 PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, user.getUserId());
                statement.setObject(2, parseNullableInt(request.getParameter("speciesId")));
                statement.setString(3, trim(request.getParameter("tentativeName"), 100));
                statement.setString(4, trim(request.getParameter("habitat"), 120));
                statement.setBigDecimal(5, lng);
                statement.setBigDecimal(6, lat);
                statement.setString(7, trim(request.getParameter("description"), 2000));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    write(response, 0, "观察记录已新增", keys.getInt(1));
                }
            }
        } catch (NumberFormatException e) {
            write(response, 400, "经纬度或物种编号格式不正确", null);
        } catch (Exception e) {
            write(response, 500, "观察记录新增失败", null);
        }
    }

    /**
     * 解析可空的整型参数（物种编号允许不填）。
     *
     * @param value 原始字符串参数
     * @return 解析后的整数；null 或空白返回 null
     * @throws NumberFormatException 非数字字符串时由 Integer.valueOf 抛出，
     *                               由 doPost 统一捕获并返回 400
     */
    private Integer parseNullableInt(String value) {
        return value == null || value.trim().isEmpty() ? null : Integer.valueOf(value.trim());
    }

    /**
     * 去除首尾空白并校验最大长度，防止超长文本撑破数据库字段。
     *
     * @param value 原始文本，可为 null
     * @param max   允许的最大字符数
     * @return 清理后的文本；入参为 null 时返回 null
     * @throws IllegalArgumentException 清理后长度超过 max 时抛出（由 doPost 捕获转 500）
     */
    private String trim(String value, int max) {
        if (value == null) return null;
        String clean = value.trim();
        if (clean.length() > max) throw new IllegalArgumentException("字段过长");
        return clean;
    }

    /**
     * 统一输出 JSON 响应（替代 Spring 的 Result + Jackson 自动序列化）。
     *
     * <p>结构固定为 {code, msg, data}，与项目其它接口保持一致，便于前端复用同一套解析逻辑。
     * 注意这里不设置 HTTP 状态码，业务成败以 code 为准。</p>
     *
     * @param response 响应对象
     * @param code     业务码：0 成功、400 参数错误、401 未登录、500 服务端异常
     * @param message  提示文案
     * @param data     数据载荷，失败时传 null
     * @throws IOException 写响应流失败
     */
    private void write(HttpServletResponse response, int code, String message, Object data) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("code", code);
        result.put("msg", message);
        result.put("data", data);
        objectMapper.writeValue(response.getWriter(), result);
    }
}
