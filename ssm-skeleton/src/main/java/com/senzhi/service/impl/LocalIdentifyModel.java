package com.senzhi.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.BizFile;
import com.senzhi.entity.IdentifyResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 本机推理服务只接收文件内容和本次允许返回的物种。 */
@Component
public class LocalIdentifyModel {
    private final ObjectMapper json = new ObjectMapper();

    @Value("${upload.store.path:D:/senzhi/uploads/}")
    private String uploadPath;

    @Value("${SENZHI_MODEL_PORT:18765}")
    private int port;

    private Resource media(BizFile file) {
        if (file == null || file.getStoredPath() == null) throw new BusinessException("识别附件不存在");
        String stored = file.getStoredPath();
        if (stored.startsWith("classpath:static/media/") && !stored.contains("..")) {
            return new ClassPathResource(stored.substring("classpath:".length()));
        }
        Path base = Paths.get(uploadPath).toAbsolutePath().normalize();
        Path path = base.resolve(stored).normalize();
        if (!path.startsWith(base)) throw new BusinessException("识别附件超出上传目录");
        return new FileSystemResource(path.toFile());
    }

    public List<IdentifyResult> infer(String type, BizFile file, Map<Integer, String> species) {
        Resource resource = media(file);
        if (!resource.exists()) throw new BusinessException("识别附件不存在");
        HttpURLConnection connection = null;
        try {
            byte[] header = json.writeValueAsBytes(species);
            connection = (HttpURLConnection) new URL("http", "127.0.0.1", port, "/" + type).openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(180000);
            connection.setRequestProperty("Content-Type", "application/octet-stream");
            connection.setFixedLengthStreamingMode(header.length + 1L + resource.contentLength());
            try (InputStream input = resource.getInputStream(); OutputStream out = connection.getOutputStream()) {
                out.write(header);
                out.write(10);
                StreamUtils.copy(input, out);
            }
            try (InputStream in = connection.getInputStream()) {
                return results(type, json.readTree(in), species);
            }
        } catch (IOException e) {
            throw new BusinessException("无法完成模型调用，请检查本机推理服务是否已启动或超时");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private List<IdentifyResult> results(String type, JsonNode body, Map<Integer, String> species) {
        if (body.hasNonNull("error")) throw new BusinessException(body.path("error").asText());
        JsonNode rows = body.path("results");
        if (!rows.isArray() || rows.size() == 0 || !body.hasNonNull("model")) {
            throw new BusinessException("模型未返回有效结果");
        }
        List<IdentifyResult> results = new ArrayList<>();
        for (JsonNode row : rows) {
            if ("DRONE_COUNT".equals(type)) validateDetection(row.path("annotation"));
            IdentifyResult result = new IdentifyResult();
            if (row.hasNonNull("speciesId")) {
                int id = row.get("speciesId").asInt();
                if (!species.containsKey(id)) throw new BusinessException("候选物种超出当前图鉴范围");
                result.setSpeciesId(id);
            }
            if (row.hasNonNull("score")) result.setScore(row.get("score").decimalValue());
            if (row.hasNonNull("individualId")) result.setIndividualId(row.get("individualId").asText());
            if (row.hasNonNull("annotation")) result.setAnnotJson(row.get("annotation").toString());
            result.setRankNum(results.size() + 1);
            result.setSource(body.get("model").asText());
            results.add(result);
        }
        return results;
    }

    private void validateDetection(JsonNode annotation) {
        JsonNode count = annotation.path("count");
        JsonNode boxes = annotation.path("boxes");
        if (!count.isIntegralNumber() || !count.canConvertToInt() || !boxes.isArray() || boxes.size() != count.intValue()) {
            throw new BusinessException("计数结果缺少数量或矩形框数量不一致");
        }
        for (JsonNode box : boxes) {
            double x = box.path("x").asDouble(-1), y = box.path("y").asDouble(-1);
            double width = box.path("width").asDouble(-1), height = box.path("height").asDouble(-1);
            if (!(box.path("x").isNumber() && box.path("y").isNumber() && box.path("width").isNumber()
                    && box.path("height").isNumber() && x >= 0 && y >= 0 && width > 0 && height > 0
                    && x + width <= 1.000001 && y + height <= 1.000001)) {
                throw new BusinessException("目标矩形框超出原图范围或格式有误");
            }
        }
    }
}
