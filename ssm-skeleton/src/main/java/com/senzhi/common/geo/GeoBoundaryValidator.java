package com.senzhi.common.geo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.senzhi.common.result.BusinessException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** WGS84 坐标及作业区边界的服务端校验。 */
/**
 * WGS84 坐标及作业区边界的服务端校验。
 *
 * <p>解决的问题：前端地图画的边界（矩形/多边形/圆形）不可信——可能是脚本伪造，
 * 也可能出现经纬度越界、多边形未闭合、自交、面积为零等脏数据，直接入库会让
 * 后续的物种分布统计与空间查询出错。这里在服务端做一次强校验。</p>
 *
 * <p>链路位置：由 Service 层在保存作业区/观察点之前调用（Controller 收到参数后
 * 立刻校验也可），属于“入参校验”环节；校验失败抛 BusinessException，
 * 由 GlobalExceptionHandler 转成 code=400/… 的 JSON。本类不落库、不读库。</p>
 *
 * <p>坐标约定：经纬度均为 WGS84 十进制度，顺序是 (lng, lat)，
 * 经度 -180~180，纬度 -90~90，与前端 GeoJSON 的 coordinates 顺序一致。</p>
 *
 * <p>配置来源：无外部配置，全部阈值以常量形式写在方法内（如半径上限 1000 公里）。</p>
 *
 * @author 森知团队
 */
public final class GeoBoundaryValidator {
    /** 复用同一个 ObjectMapper 实例解析边界 JSON（线程安全，避免每次 new 的开销） */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 私有构造：本类是纯静态工具，禁止实例化。
     */
    private GeoBoundaryValidator() { }

    /**
     * 校验作业区边界 JSON，按类型分派到圆形或多边形校验分支。
     *
     * <p>校验项：边界不能为空 → JSON 必须可解析 →
     * CIRCLE 需有 center[2] 且半径在 (0, 1000km] 内；
     * POLYGON/RECT 需有 coordinates 数组、每个顶点是 [lng, lat]、
     * 至少 4 个点、首尾必须重合（闭合）、面积不为 0、不能自交。
     * 其余类型直接判为不合法。</p>
     *
     * @param boundaryType 边界类型，取值 CIRCLE / POLYGON / RECT
     * @param boundaryJson 边界 JSON 字符串，结构由前端地图组件生成
     * @throws BusinessException 任一校验不通过时抛出，message 即面向用户的具体原因
     */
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

    /**
     * 校验单个坐标点（BigDecimal 版本，供实体字段直接传入）。
     *
     * @param lng 经度，-180 至 180
     * @param lat 纬度，-90 至 90
     * @throws BusinessException 任一项为 null 或超出取值范围时抛出
     */
    public static void coordinate(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) throw new BusinessException("中心经纬度不能为空");
        coordinate(lng.doubleValue(), lat.doubleValue());
    }

    /**
     * 坐标范围校验的 double 重载（内部实现）。
     *
     * <p>除范围外还排除 NaN / Infinity，防止前端传 "NaN" 之类的特殊值绕过比较。</p>
     *
     * @param lng 经度
     * @param lat 纬度
     * @throws BusinessException 非有限数或超出经纬度范围时抛出
     */
    private static void coordinate(double lng, double lat) {
        if (!Double.isFinite(lng) || !Double.isFinite(lat) || lng < -180 || lng > 180 || lat < -90 || lat > 90) {
            throw new BusinessException("经度须为 -180 至 180，纬度须为 -90 至 90");
        }
    }

    /**
     * 鞋带公式（Shoelace）计算多边形有向面积的两倍的一半，即实际面积。
     *
     * <p>只用于判断“面积是否为 0”——结果带符号（顺时针为负），
     * 所以调用方取绝对值比较，不用于真实面积展示。</p>
     *
     * @param p 已闭合的顶点列表（首尾相同）
     * @return 有向面积的绝对值语义由调用方处理，此处返回带符号值
     */
    private static double area(List<Point> p) {
        double sum = 0;
        for (int i = 0; i < p.size() - 1; i++) sum += p.get(i).x * p.get(i + 1).y - p.get(i + 1).x * p.get(i).y;
        return sum / 2;
    }

    /**
     * 判断闭合多边形是否自交（“8”字形、交叉边等非法形状）。
     *
     * <p>两两比较所有边，跳过相邻边（共享顶点必然相交）与首尾相邻边；
     * 只要有一对非相邻边相交就判为自交。复杂度 O(n²)，边界顶点数很少，够用。</p>
     *
     * @param p 已闭合的顶点列表（首尾相同）
     * @return true 表示存在自交
     */
    private static boolean selfIntersects(List<Point> p) {
        for (int i = 0; i < p.size() - 1; i++) {
            for (int j = i + 1; j < p.size() - 1; j++) {
                if (Math.abs(i - j) <= 1 || (i == 0 && j == p.size() - 2)) continue;
                if (intersects(p.get(i), p.get(i + 1), p.get(j), p.get(j + 1))) return true;
            }
        }
        return false;
    }

    /**
     * 判断线段 ab 与线段 cd 是否严格相交（跨立法，端点共线不算相交）。
     *
     * @param a 线段 1 起点
     * @param b 线段 1 终点
     * @param c 线段 2 起点
     * @param d 线段 2 终点
     * @return true 表示两线段交叉
     */
    private static boolean intersects(Point a, Point b, Point c, Point d) {
        return orientation(a, b, c) * orientation(a, b, d) < 0
                && orientation(c, d, a) * orientation(c, d, b) < 0;
    }

    /**
     * 叉积定方向：返回值符号表示 c 在直线 ab 的哪一侧（用于跨立判断）。
     *
     * @param a 直线起点
     * @param b 直线终点
     * @param c 待判断点
     * @return 叉积值，正/负表示两侧，0 表示三点共线
     */
    private static double orientation(Point a, Point b, Point c) {
        return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
    }

    /**
     * 内部不可变坐标点：构造时即做经纬度范围校验，非法值无法创建，因此
     * 后续的几何计算不必再重复校验。相等性按经纬度精确比较（用于判断多边形首尾是否闭合）。
     */
    private static final class Point {
        /** 经度（x 轴） */
        private final double x;
        /** 纬度（y 轴） */
        private final double y;
        /**
         * 构造时立即校验经纬度范围。
         *
         * @param lng 经度
         * @param lat 纬度
         * @throws BusinessException 超出范围时抛出
         */
        private Point(double lng, double lat) { coordinate(lng, lat); this.x = lng; this.y = lat; }
        /**
         * 按经纬度精确比较两点是否重合，用于判定多边形首尾是否闭合。
         *
         * @param other 待比较对象
         * @return true 表示经纬度完全相等
         */
        @Override public boolean equals(Object other) {
            if (!(other instanceof Point)) return false;
            Point p = (Point) other;
            return Double.compare(x, p.x) == 0 && Double.compare(y, p.y) == 0;
        }
        /**
         * 与 equals 保持一致：经纬度相同则哈希值相同。
         *
         * @return 基于 x、y 计算的哈希值
         */
        @Override public int hashCode() { return Double.hashCode(x) * 31 + Double.hashCode(y); }
    }
}
