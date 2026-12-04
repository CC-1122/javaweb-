/* global window */
(function (global) {
    'use strict';

    var PI = Math.PI;
    var A = 6378245.0;
    var EE = 0.00669342162296594323;

    var DEFAULTS = {
        tileUrl: 'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}',
        subdomains: ['1', '2', '3', '4'],
        minZoom: 3,
        maxZoom: 18,
        attribution: '© 高德地图',
        coordSystem: 'GCJ02',
        detectRetina: false
    };

    function hasOwn(obj, key) {
        return Object.prototype.hasOwnProperty.call(obj, key);
    }

    function trim(value) {
        return String(value == null ? '' : value).replace(/^\s+|\s+$/g, '');
    }

    function toNumber(value, fallback) {
        var number = Number(value);
        return isFinite(number) ? number : fallback;
    }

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

    var config = normalizeConfig(global.SENZHI_MAP_CONFIG || {});

    function getConfig() {
        return cloneConfig(config);
    }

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

    function toLatLng(lng, lat) {
        return toDisplay(lng, lat);
    }

    function fromLatLng(lat, lng) {
        return fromDisplay(lat, lng);
    }

    /**
     * 绑定瓦片失败回调，只触发第一次，避免刷屏。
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
