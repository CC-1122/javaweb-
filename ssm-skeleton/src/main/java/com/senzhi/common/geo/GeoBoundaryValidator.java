package com.senzhi.common.geo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senzhi.common.result.BusinessException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** WGS84 坐标及作业区边界的服务端校验。 */
public final class GeoBoundaryValidator {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private GeoBoundaryValidator() { }

    public static void validate(String boundaryType, String boundaryJson) {
        if (boundaryJson == null || boundaryJson.trim().isEmpty()) {
            throw new BusinessException("作业区边界不能为空");
        }
        try {
            JsonNode root = MAPPER.readTree(boundaryJson);
            if ("CIRCLE".equals(boundaryType)) {
                JsonNode center = root.get("center");
                if (center == null || center.size() != 2) throw new BusinessException("圆形边界缺少圆心");
                coordinate(center.get(0).asDouble(), center.get(1).asDouble());
                double radius = root.path("radiusM").asDouble(0);
                if (radius <= 0 || radius > 1000000) throw new BusinessException("圆形半径须大于 0 且不超过 1000 公里");
                return;
            }
            if (!"POLYGON".equals(boundaryType) && !"RECT".equals(boundaryType)) {
                throw new BusinessException("边界类型只能是 POLYGON、RECT 或 CIRCLE");
            }
            JsonNode coordinates = root.get("coordinates");
            if (coordinates == null || !coordinates.isArray()) throw new BusinessException("边界缺少坐标顶点");
            List<Point> points = new ArrayList<Point>();
            for (JsonNode coordinate : coordinates) {
                if (!coordinate.isArray() || coordinate.size() != 2) throw new BusinessException("边界顶点格式不正确");
                points.add(new Point(coordinate.get(0).asDouble(), coordinate.get(1).asDouble()));
            }
            if (points.size() < 4) throw new BusinessException("闭合多边形至少需要 4 个顶点（含重复起点）");
            if (!points.get(0).equals(points.get(points.size() - 1))) throw new BusinessException("多边形边界必须闭合");
            if (Math.abs(area(points)) < 0.000000000001) throw new BusinessException("边界面积必须大于 0");
            if (selfIntersects(points)) throw new BusinessException("多边形边界不能自交");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("边界 JSON 格式不正确");
        }
    }

    public static void coordinate(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) throw new BusinessException("中心经纬度不能为空");
        coordinate(lng.doubleValue(), lat.doubleValue());
    }

    private static void coordinate(double lng, double lat) {
        if (!Double.isFinite(lng) || !Double.isFinite(lat) || lng < -180 || lng > 180 || lat < -90 || lat > 90) {
            throw new BusinessException("经度须为 -180 至 180，纬度须为 -90 至 90");
        }
    }

    private static double area(List<Point> p) {
        double sum = 0;
        for (int i = 0; i < p.size() - 1; i++) sum += p.get(i).x * p.get(i + 1).y - p.get(i + 1).x * p.get(i).y;
        return sum / 2;
    }

    private static boolean selfIntersects(List<Point> p) {
        for (int i = 0; i < p.size() - 1; i++) {
            for (int j = i + 1; j < p.size() - 1; j++) {
                if (Math.abs(i - j) <= 1 || (i == 0 && j == p.size() - 2)) continue;
                if (intersects(p.get(i), p.get(i + 1), p.get(j), p.get(j + 1))) return true;
            }
        }
        return false;
    }

    private static boolean intersects(Point a, Point b, Point c, Point d) {
        return orientation(a, b, c) * orientation(a, b, d) < 0
                && orientation(c, d, a) * orientation(c, d, b) < 0;
    }

    private static double orientation(Point a, Point b, Point c) {
        return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
    }

    private static final class Point {
        private final double x;
        private final double y;
        private Point(double lng, double lat) { coordinate(lng, lat); this.x = lng; this.y = lat; }
        @Override public boolean equals(Object other) {
            if (!(other instanceof Point)) return false;
            Point p = (Point) other;
            return Double.compare(x, p.x) == 0 && Double.compare(y, p.y) == 0;
        }
        @Override public int hashCode() { return Double.hashCode(x) * 31 + Double.hashCode(y); }
    }
}
