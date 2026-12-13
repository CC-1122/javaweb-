/**
 * map-utils.js —— 地图工具库，对外暴露为 window.SENZHI_MAP。
 * 提供：createTileLayer() 创建高德瓦片层、bindTileErrors() 绑定瓦片加载失败回调、
 *       wgs84ToGcj02() / gcj02ToWgs84() 坐标系互转（GCJ-02 即国内俗称的“火星坐标”）、
 *       toDisplay() / fromDisplay() 数据库坐标与 Leaflet 坐标互转。
 * 为什么需要转换：数据库统一存 WGS84 经纬度 [lng, lat]，高德瓦片却要求 GCJ-02，
 *               而 Leaflet 的坐标顺序是 [lat, lng]；所以显示前必须 toDisplay()，
 *               地图上取点入库前必须 fromDisplay()，直接混用会出现几十到几百米偏移。
 * 配置：页面可在引入本文件之前定义 window.SENZHI_MAP_CONFIG 覆盖默认配置
 *       （瓦片地址、子域名、缩放范围、坐标系等），运行时也可用 SENZHI_MAP.configure() 修改。
 */
/* global window */
(function (global) {
    'use strict';

    // GCJ-02 偏移公式所用的常量：PI 圆周率、A 克拉索夫斯基椭球长半轴、EE 第一偏心率平方
    var PI = Math.PI;
    var A = 6378245.0;
    var EE = 0.00669342162296594323;

    // 默认地图配置：高德标准瓦片、缩放 3~18 级、坐标系 GCJ-02（可被 SENZHI_MAP_CONFIG 覆盖）
    var DEFAULTS = {
        tileUrl: 'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}',
        subdomains: ['1', '2', '3', '4'],
        minZoom: 3,
        maxZoom: 18,
        attribution: '© 高德地图',
        coordSystem: 'GCJ02',
        detectRetina: false
    };

    /**
     * 安全判断对象自身是否拥有某属性（不查原型链，避免把 toString 之类误判成配置项）。
     * @param {Object} obj 目标对象
     * @param {string} key 属性名
     * @returns {boolean} 是自身属性返回 true
     */
    function hasOwn(obj, key) {
        return Object.prototype.hasOwnProperty.call(obj, key);
    }

    /**
     * 去掉字符串首尾空白，同时兼容 null / undefined（一律当空串处理）。
     * @param {*} value 任意值
     * @returns {string} 去空白后的字符串
     */
    function trim(value) {
        return String(value == null ? '' : value).replace(/^\s+|\s+$/g, '');
    }

    /**
     * 转数字并在非法值（NaN、Infinity）时退回默认值，避免配置项写错导致地图不显示。
     * @param {*} value 待转换的值
     * @param {number} fallback 转换失败时返回的默认值
     * @returns {number} 合法数字或 fallback
     */
    function toNumber(value, fallback) {
        var number = Number(value);
        return isFinite(number) ? number : fallback;
    }

    /**
     * 规整瓦片子域名配置，支持三种写法：数组 ['1','2']、逗号分隔 '1,2'、连续字符串 '1234'。
     * @param {Array|string} value 原始配置值
     * @returns {Array<string>} 去空后的子域名数组；无法解析时回退到默认值
     */
    function normalizeSubdomains(value) {
        if (Object.prototype.toString.call(value) === '[object Array]') {
            return value.map(function (item) {
                return trim(item);
            }).filter(function (item) {
                return item !== '';
            });
        }

        if (value == null || value === '') {
            return DEFAULTS.subdomains.slice();
        }

        var text = trim(value);
        var parts = text.indexOf(',') >= 0 ? text.split(',') : text.split('');
        parts = parts.map(function (item) {
            return trim(item);
        }).filter(function (item) {
            return item !== '';
        });

        return parts.length ? parts : DEFAULTS.subdomains.slice();
    }

    /**
     * 浅拷贝配置对象（数组字段会再复制一份），保证调用方拿到的副本与内部配置互不影响。
     * @param {Object} source 待拷贝的配置
     * @returns {Object} 新的配置副本
     */
    function cloneConfig(source) {
        var result = {};
        var key;

        for (key in source) {
            if (hasOwn(source, key)) {
                result[key] = Object.prototype.toString.call(source[key]) === '[object Array]'
                    ? source[key].slice()
                    : source[key];
            }
        }
        return result;
    }

    /**
     * 合并用户配置并做类型/边界校验，产出最终生效的配置。
     * 规则：先用 DEFAULTS 打底，再用 raw 里的非空值覆盖；子域名、缩放级别、布尔值、坐标系都会被规整。
     * @param {Object} [raw] 用户传入的原始配置（可为空）
     * @returns {Object} 规整后的完整配置对象
     */
    function normalizeConfig(raw) {
        var result = {};
        var key;

        for (key in DEFAULTS) {
            if (hasOwn(DEFAULTS, key)) {
                result[key] = DEFAULTS[key];
            }
        }

        if (raw) {
            for (key in raw) {
                if (hasOwn(raw, key) && raw[key] !== undefined && raw[key] !== null && raw[key] !== '') {
                    result[key] = raw[key];
                }
            }
        }

        result.subdomains = normalizeSubdomains(result.subdomains);
        result.minZoom = toNumber(result.minZoom, DEFAULTS.minZoom);
        result.maxZoom = toNumber(result.maxZoom, DEFAULTS.maxZoom);
        result.detectRetina = result.detectRetina === true ||
            String(result.detectRetina).toLowerCase() === 'true';
        result.coordSystem = String(result.coordSystem || 'GCJ02').toUpperCase() === 'WGS84'
            ? 'WGS84'
            : 'GCJ02';

        if (result.maxZoom < result.minZoom) {
            result.maxZoom = DEFAULTS.maxZoom;
        }

        return result;
    }

    // 初始化时就用页面配置（window.SENZHI_MAP_CONFIG）算出最终配置；之后可用 configure() 再改
    var config = normalizeConfig(global.SENZHI_MAP_CONFIG || {});

    /**
     * 读取当前生效的地图配置。
     * @returns {Object} 配置副本（修改返回值不会影响内部状态）
     */
    function getConfig() {
        return cloneConfig(config);
    }

    /**
     * 运行时修改地图配置（只覆盖传入的字段，其余保持不变）。
     * 注意：已创建的瓦片层不会自动更新，需要重新 createTileLayer。
     * @param {Object} overrides 需要覆盖的配置项
     * @returns {Object} 修改后的配置副本
     * 副作用：改写模块内的 config 变量
     */
    function configure(overrides) {
        var merged = cloneConfig(config);
        var key;

        if (overrides) {
            for (key in overrides) {
                if (hasOwn(overrides, key)) {
                    merged[key] = overrides[key];
                }
            }
        }

        config = normalizeConfig(merged);
        return getConfig();
    }

    /**
     * 粗略判断是否在中国范围内。
     * 境外数据不做 GCJ-02 偏移。
     * @param {number} lng 经度
     * @param {number} lat 纬度
     * @returns {boolean} 落在中国大致经纬度范围内返回 true（非数字一律 false）
     */
    function isInChina(lng, lat) {
        lng = Number(lng);
        lat = Number(lat);

        if (!isFinite(lng) || !isFinite(lat)) {
            return false;
        }

        return lng >= 72.004 && lng <= 137.8347 &&
            lat >= 0.8293 && lat <= 55.8271;
    }

    /**
     * GCJ-02 偏移算法中的纬度修正量（照抄公开的标准公式，x=经度-105，y=纬度-35）。
     * @param {number} x 相对经度偏移量
     * @param {number} y 相对纬度偏移量
     * @returns {number} 纬度方向上的修正量（未做弧度/椭球换算）
     */
    function transformLat(x, y) {
        var ret = -100.0 + 2.0 * x + 3.0 * y +
            0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x));

        ret += (20.0 * Math.sin(6.0 * x * PI) +
            20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(y * PI) +
            40.0 * Math.sin(y / 3.0 * PI)) * 2.0 / 3.0;
        ret += (160.0 * Math.sin(y / 12.0 * PI) +
            320.0 * Math.sin(y * PI / 30.0)) * 2.0 / 3.0;

        return ret;
    }

    /**
     * GCJ-02 偏移算法中的经度修正量（照抄公开的标准公式，x=经度-105，y=纬度-35）。
     * @param {number} x 相对经度偏移量
     * @param {number} y 相对纬度偏移量
     * @returns {number} 经度方向上的修正量（未做弧度/椭球换算）
     */
    function transformLng(x, y) {
        var ret = 300.0 + x + 2.0 * y +
            0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x));

        ret += (20.0 * Math.sin(6.0 * x * PI) +
            20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(x * PI) +
            40.0 * Math.sin(x / 3.0 * PI)) * 2.0 / 3.0;
        ret += (150.0 * Math.sin(x / 12.0 * PI) +
            300.0 * Math.sin(x / 30.0 * PI)) * 2.0 / 3.0;

        return ret;
    }

    /**
     * WGS84 -> GCJ-02
     * 输入输出均为 [lng, lat]
     * 境外坐标或非法数字原样返回。
     * @param {number} lng WGS84 经度
     * @param {number} lat WGS84 纬度
     * @returns {Array<number>} GCJ-02 坐标 [lng, lat]
     */
    function wgs84ToGcj02(lng, lat) {
        lng = Number(lng);
        lat = Number(lat);

        if (!isFinite(lng) || !isFinite(lat) || !isInChina(lng, lat)) {
            return [lng, lat];
        }

        var dLat = transformLat(lng - 105.0, lat - 35.0);
        var dLng = transformLng(lng - 105.0, lat - 35.0);
        var radLat = lat / 180.0 * PI;
        var magic = Math.sin(radLat);

        magic = 1 - EE * magic * magic;
        var sqrtMagic = Math.sqrt(magic);

        dLat = (dLat * 180.0) /
            ((A * (1 - EE)) / (magic * sqrtMagic) * PI);
        dLng = (dLng * 180.0) /
            (A / sqrtMagic * Math.cos(radLat) * PI);

        return [lng + dLng, lat + dLat];
    }

    /**
     * GCJ-02 -> WGS84
     * 使用迭代反算，地图点击取点时比单次近似更准确。
     * @param {number} lng GCJ-02 经度
     * @param {number} lat GCJ-02 纬度
     * @returns {Array<number>} WGS84 坐标 [lng, lat]；境外或不合法时原样返回
     */
    function gcj02ToWgs84(lng, lat) {
        lng = Number(lng);
        lat = Number(lat);

        if (!isFinite(lng) || !isFinite(lat) || !isInChina(lng, lat)) {
            return [lng, lat];
        }

        var wgsLng = lng;
        var wgsLat = lat;
        var i;

        for (i = 0; i < 5; i++) {
            var gcj = wgs84ToGcj02(wgsLng, wgsLat);
            var dLng = gcj[0] - lng;
            var dLat = gcj[1] - lat;

            if (Math.abs(dLng) < 1e-7 && Math.abs(dLat) < 1e-7) {
                break;
            }

            wgsLng -= dLng;
            wgsLat -= dLat;
        }

        return [wgsLng, wgsLat];
    }

    /**
     * 数据库 WGS84 -> Leaflet 显示坐标 [lat, lng]
     * 根据 coordSystem 自动决定是否转 GCJ-02。
     * @param {number} lng 数据库经度（WGS84）
     * @param {number} lat 数据库纬度（WGS84）
     * @returns {Array<number>} Leaflet 用的 [lat, lng]
     */
    function toDisplay(lng, lat) {
        lng = Number(lng);
        lat = Number(lat);

        if (!isFinite(lng) || !isFinite(lat)) {
            return [lat, lng];
        }

        if (config.coordSystem !== 'GCJ02') {
            return [lat, lng];
        }

        var gcj = wgs84ToGcj02(lng, lat);
        return [gcj[1], gcj[0]];
    }

    /**
     * Leaflet 坐标 [lat, lng] -> 数据库 WGS84 [lng, lat]
     * toDisplay 的逆运算，地图上取点后入库前必须调用。
     * @param {number} lat Leaflet 纬度
     * @param {number} lng Leaflet 经度
     * @returns {Array<number>} 可直接写库的 [lng, lat]
     */
    function fromDisplay(lat, lng) {
        lat = Number(lat);
        lng = Number(lng);

        if (!isFinite(lat) || !isFinite(lng)) {
            return [lng, lat];
        }

        if (config.coordSystem !== 'GCJ02') {
            return [lng, lat];
        }

        var wgs = gcj02ToWgs84(lng, lat);
        return [wgs[0], wgs[1]];
    }

    /**
     * toDisplay 的别名，语义更贴近“数据库坐标转 Leaflet LatLng”。
     * @param {number} lng 数据库经度
     * @param {number} lat 数据库纬度
     * @returns {Array<number>} Leaflet 的 [lat, lng]
     */
    function toLatLng(lng, lat) {
        return toDisplay(lng, lat);
    }

    /**
     * fromDisplay 的别名，语义更贴近“Leaflet LatLng 转数据库坐标”。
     * @param {number} lat Leaflet 纬度
     * @param {number} lng Leaflet 经度
     * @returns {Array<number>} 数据库的 [lng, lat]
     */
    function fromLatLng(lat, lng) {
        return fromDisplay(lat, lng);
    }

    /**
     * 绑定瓦片失败回调，只触发第一次，避免刷屏。
     * @param {Object} layer Leaflet 瓦片层
     * @param {function(Event, number): void} [onError] 首个瓦片加载失败时回调，参数为事件对象和累计失败数
     * @returns {Object} 原样返回传入的 layer，方便链式调用
     */
    function bindTileErrors(layer, onError) {
        var errors = 0;

        layer.on('tileerror', function (event) {
            errors++;
            if (errors === 1 && typeof onError === 'function') {
                onError(event, errors);
            }
        });

        return layer;
    }

    /**
     * 创建高德瓦片层。
     * options 可覆盖 url/subdomains/minZoom/maxZoom/attribution/detectRetina/onTileError。
     * @param {Object} [options] 覆盖项：url 瓦片地址、subdomains 子域名、minZoom/maxZoom 缩放范围、
     *                           attribution 版权文字、detectRetina 是否用高清瓦片、onTileError 加载失败回调
     * @returns {Object} Leaflet 瓦片层，需再 layer.addTo(map) 才会显示
     * @throws {Error} Leaflet（window.L）未加载时抛出
     */
    function createTileLayer(options) {
        var opts = options || {};
        var L = global.L;

        if (!L) {
            throw new Error('Leaflet 未加载，无法创建瓦片层');
        }

        var layer = L.tileLayer(opts.url || config.tileUrl, {
            subdomains: opts.subdomains
                ? normalizeSubdomains(opts.subdomains)
                : config.subdomains.slice(),
            minZoom: opts.minZoom != null
                ? toNumber(opts.minZoom, config.minZoom)
                : config.minZoom,
            maxZoom: opts.maxZoom != null
                ? toNumber(opts.maxZoom, config.maxZoom)
                : config.maxZoom,
            attribution: opts.attribution || config.attribution,
            detectRetina: opts.detectRetina != null
                ? (opts.detectRetina === true ||
                    String(opts.detectRetina).toLowerCase() === 'true')
                : config.detectRetina
        });

        if (typeof opts.onTileError === 'function') {
            bindTileErrors(layer, opts.onTileError);
        }

        return layer;
    }

    // 对外暴露的统一入口：页面统一通过 SENZHI_MAP.xxx 调用，避免直接依赖内部函数
    global.SENZHI_MAP = {
        version: '1.0.0',
        config: getConfig,
        configure: configure,
        createTileLayer: createTileLayer,
        bindTileErrors: bindTileErrors,
        toDisplay: toDisplay,
        fromDisplay: fromDisplay,
        toLatLng: toLatLng,
        fromLatLng: fromLatLng,
        wgs84ToGcj02: wgs84ToGcj02,
        gcj02ToWgs84: gcj02ToWgs84,
        isInChina: isInChina
    };
}(window));
