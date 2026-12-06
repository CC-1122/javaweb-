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
public class JdbcObservationServlet extends HttpServlet {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private String jdbcUrl;
    private String jdbcUser;
    private String jdbcPassword;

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

    private Integer parseNullableInt(String value) {
        return value == null || value.trim().isEmpty() ? null : Integer.valueOf(value.trim());
    }

    private String trim(String value, int max) {
        if (value == null) return null;
        String clean = value.trim();
        if (clean.length() > max) throw new IllegalArgumentException("字段过长");
        return clean;
    }

    private void write(HttpServletResponse response, int code, String message, Object data) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("code", code);
        result.put("msg", message);
        result.put("data", data);
        objectMapper.writeValue(response.getWriter(), result);
    }
}
