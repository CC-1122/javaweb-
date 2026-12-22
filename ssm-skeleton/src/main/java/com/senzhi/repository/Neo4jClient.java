package com.senzhi.repository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.senzhi.common.result.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.logging.Logger;

/** Java 8 通过本机 Query API 执行单条参数化 Cypher，每次请求是一个事务。 */
@Component
public class Neo4jClient {
    private static final Logger LOG = Logger.getLogger(Neo4jClient.class.getName());
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    @Value("${graph.url}") private String url;
    @Value("${graph.user}") private String user;

    private String password() throws IOException {
        String password = System.getenv("SENZHI_NEO4J_PASSWORD");
        if (password != null && !password.isEmpty()) return password;
        String home = System.getenv("LOCALAPPDATA");
        if (home == null) throw new IOException("Missing graph credentials");
        Path path = Paths.get(home, "SenzhiGraphLocal", "neo4j-password.txt");
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8).trim();
    }

    public <T> T convert(JsonNode node, Class<T> type) {
        return json.convertValue(node, type);
    }

    public JsonNode query(String statement, Map<String, Object> parameters) {
        HttpURLConnection http = null;
        try {
            URL endpoint = new URL(url);
            if (!"127.0.0.1".equals(endpoint.getHost())) throw new IOException("Local only");
            http = (HttpURLConnection) endpoint.openConnection(Proxy.NO_PROXY);
            http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(2000);
            http.setReadTimeout(20000);
            http.setRequestMethod("POST");
            http.setDoOutput(true);
            http.setRequestProperty("Content-Type","application/json");
            http.setRequestProperty("Accept","application/json");
            String auth = user + ":" + password();
            http.setRequestProperty("Authorization","Basic " +
                Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8)));
            Map<String,Object> body = new HashMap<>();
            body.put("statement", statement);
            body.put("parameters", parameters);
            byte[] bytes = json.writeValueAsBytes(body);
            http.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream out = http.getOutputStream()) { out.write(bytes); }
            int status = http.getResponseCode();
            try (InputStream in = status >= 400 ? http.getErrorStream() : http.getInputStream()) {
                JsonNode reply = in == null ? null : json.readTree(in);
                if (status / 100 != 2 || reply == null || reply.path("errors").size() > 0 ||
                        !reply.path("data").path("values").isArray()) {
                    LOG.warning("Neo4j HTTP " + status + " " + (reply == null ? "" :
                        reply.path("errors").path(0).path("code").asText()));
                    throw new BusinessException(503, "图谱查询失败，请检查本机 Neo4j 配置");
                }
                return reply.get("data").get("values");
            }
        } catch (IOException ex) {
            LOG.warning("Neo4j: " + ex.getClass().getSimpleName());
            throw new BusinessException(503, "知识图谱暂不可用，请检查本机 Neo4j 是否启动");
        } finally {
            if (http != null) http.disconnect();
        }
    }
}
