/**
 * app.js —— 全站公共脚本，统一挂在 window.Senzhi 上供各 JSP 页面内联脚本调用。
 * 提供：api() 统一请求封装（自动补 X-Requested-With、表单序列化、401 跳登录）、
 *       toast() 轻提示、esc() HTML 转义、form() 表单序列化、dateText() 日期格式化、
 *       pagination() 分页条渲染、logout() 退出登录、skeleton()/clearSkeleton() 骨架屏、
 *       countUp() 数字滚动动画。
 * 另外负责一批“无需页面调用”的页面增强（回到顶部、滚动进度条、滚动淡入、卡片光斑、
 * 列表入场动画、弹窗关闭动画、命令面板等），统一在文件末尾的 init() 里初始化。
 * 注意：整段代码包在 IIFE 中，内部变量不会污染全局，对外只暴露 window.Senzhi。
 */
(function () {
    'use strict';
    var context = window.APP_CONTEXT || '';
    var toastTimer;
    var pendingControl = null;
    var pendingControlTimer;

    /**
     * 判断用户系统是否开启了“减少动效”偏好（无障碍设置）。
     * 所有动画类初始化都会先问一下这个函数，为 true 时不播放动画或直接跳到终态。
     * @returns {boolean} true 表示应当减少动画
     */
    function reducedMotion() {
        return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    }

    /**
     * 给按钮等控件切换“加载中”状态。
     * busy=true 时记下原来的 disabled 状态并禁用按钮；busy=false 时还原，避免把原本就禁用的按钮误启用。
     * @param {Element|null} control 目标控件（通常是 button），为空则什么都不做
     * @param {boolean} busy true=进入加载中，false=退出加载中
     * @returns {void}
     * 副作用：增删 class="is-loading"、data-sz-busy、aria-busy，并切换 button.disabled
     */
    function setBusy(control, busy) {
        if (!control) return;
        if (busy) {
            if (control.getAttribute('data-sz-busy') === 'true') return;
            control.setAttribute('data-sz-busy', 'true');
            // 记住原来的 disabled 状态，恢复时据此决定是否要重新启用
            control.setAttribute('data-sz-was-disabled', control.disabled ? 'true' : 'false');
            control.classList.add('is-loading');
            control.setAttribute('aria-busy', 'true');
            if (control.tagName === 'BUTTON') control.disabled = true;
            return;
        }
        if (control.getAttribute('data-sz-busy') !== 'true') return;
        control.classList.remove('is-loading');
        control.removeAttribute('aria-busy');
        if (control.tagName === 'BUTTON' && control.getAttribute('data-sz-was-disabled') !== 'true') control.disabled = false;
        control.removeAttribute('data-sz-busy');
        control.removeAttribute('data-sz-was-disabled');
    }

    /**
     * 记住用户刚刚点击/提交的控件，供紧接着发生的请求领取并显示 loading。
     * 用 setTimeout(0) 在一轮事件循环后自动清空，避免后续无关请求错认按钮。
     * @param {Element|null} control 被点击或提交的控件
     * @returns {void}
     * 副作用：写入模块内变量 pendingControl / pendingControlTimer
     */
    function rememberControl(control) {
        if (!control || control.disabled) return;
        pendingControl = control;
        clearTimeout(pendingControlTimer);
        pendingControlTimer = setTimeout(function () { pendingControl = null; }, 0);
    }

    /**
     * 取走并清空 rememberControl 记下的控件（一次性消费，防止被重复使用）。
     * @returns {Element|null} 取到的控件；控件已从文档中移除时返回 null
     */
    function claimPendingControl() {
        var control = pendingControl;
        pendingControl = null;
        clearTimeout(pendingControlTimer);
        return control && document.contains(control) ? control : null;
    }

    /**
     * 把任意值转成可安全插入 innerHTML 的字符串（HTML 转义）。
     * 拼接用户输入/接口数据到 HTML 前必须调用，防止 XSS。
     * @param {*} value 原始值，null/undefined 视为空串
     * @returns {string} 转义后的字符串
     */
    function esc(value) {
        return String(value == null ? '' : value)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    /**
     * 弹出轻提示（toast）。页面里没有提示容器时会自动创建一个 #appToast。
     * @param {string} message 提示文案，空则显示“操作完成”
     * @param {string} [type] 样式类型：success（默认）/ error / info
     * @returns {void}
     * 副作用：写入 DOM、3.2 秒后自动隐藏；重复调用会重置计时器
     */
    function toast(message, type) {
        var box = document.getElementById('appToast');
        if (!box) {
            box = document.createElement('div');
            box.id = 'appToast';
            box.className = 'app-toast';
            document.body.appendChild(box);
        }
        box.textContent = message || '操作完成';
        box.className = 'app-toast show ' + (type || 'success');
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () { box.className = 'app-toast'; }, 3200);
    }

    /**
     * 把普通对象序列化成 application/x-www-form-urlencoded 字符串，作为请求体使用。
     * 值为 undefined / null 的字段会被丢弃（后端因此能区分“没传”和“传了空串”）。
     * @param {Object} data 待序列化的键值对
     * @returns {string} 形如 a=1&b=2 的字符串
     */
    function form(data) {
        var params = new URLSearchParams();
        Object.keys(data || {}).forEach(function (key) {
            if (data[key] !== undefined && data[key] !== null) params.append(key, data[key]);
        });
        return params.toString();
    }

    /**
     * 全站统一的后端接口请求封装（基于 fetch）。
     * 约定后端返回 { code, msg, data }：code === 0 表示成功，其它值表示业务失败。
     * @param {string} url 接口路径，会自动拼接 window.APP_CONTEXT 前缀
     * @param {Object} [options] fetch 原生配置项，另外支持 data（对象，会被 form() 序列化后作为 body）
     * @returns {Promise<*>} 成功时 resolve 后端 result.data；失败时 reject Error
     * 副作用：显示/还原触发按钮的 loading；401 时弹 toast 并跳转登录页（带 returnUrl）；
     *         业务失败时只 reject，不自动弹提示，由调用方决定是否提示
     */
    function api(url, options) {
        var opts = options || {};
        var control = claimPendingControl();
        setBusy(control, true);
        opts.headers = opts.headers || {};
        opts.headers['X-Requested-With'] = 'XMLHttpRequest';
        // 传了 data 就用表单编码作为请求体（后端 @RequestParam 能直接接），不是 JSON
        if (opts.data) {
            opts.body = form(opts.data);
            opts.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
            delete opts.data;
        }
        return fetch(context + url, opts).then(function (response) {
            return response.json().catch(function () {
                throw new Error('服务器返回了无法识别的内容');
            });
        }).then(function (result) {
            // 401：登录态已失效，先提示，再带着当前页面地址跳到登录页，登录后可回原页
            if (result.code === 401) {
                toast('登录已过期，请重新登录', 'error');
                setTimeout(function () {
                    location.href = context + '/page/login?returnUrl=' + encodeURIComponent(location.pathname + location.search);
                }, 700);
                throw new Error(result.msg || '请先登录');
            }
            // 非 0 一律视为业务失败，抛出后端给的 msg 供调用方 catch
            if (result.code !== 0) throw new Error(result.msg || '操作失败');
            return result.data;
        }).then(function (data) {
            setBusy(control, false);
            return data;
        }, function (error) {
            setBusy(control, false);
            throw error;
        });
    }

    /**
     * 把后端返回的日期显示成“YYYY-MM-DD HH:mm”。
     * 兼容两种格式：Jackson 默认的数组 [年,月,日,时,分,秒] 和 ISO 字符串（带 T）。
     * @param {Array|string|Date} value 后端日期值
     * @returns {string} 格式化后的文本；空值返回 '-'
     */
    function dateText(value) {
        if (!value) return '-';
        if (Array.isArray(value)) {
            var parts = value.slice(0, 6);
            var y = parts[0], m = String(parts[1]).padStart(2, '0'), d = String(parts[2]).padStart(2, '0');
            if (parts.length < 4) return y + '-' + m + '-' + d;
            return y + '-' + m + '-' + d + ' ' + String(parts[3]).padStart(2, '0') + ':' + String(parts[4]).padStart(2, '0');
        }
        return String(value).replace('T', ' ').replace(/\.\d+$/, '').slice(0, 16);
    }

    /**
     * 在指定容器里渲染一套分页条（总条数文案 + 上一页 + 页码 + 下一页 + 每页条数下拉框）。
     * @param {string|Element} container 容器选择器或 DOM 节点
     * @param {Object} data 后端分页对象，使用 total / pageNum / pages / pageSize 四个字段
     * @param {function(number): void} onPage 点击页码时回调，参数为目标页码（从 1 开始）
     * @param {function(number): void} [onSize] 切换每页条数时回调，参数为 10/20/50；不传则不显示下拉框
     * @returns {void}
     * 副作用：清空容器原有内容并替换为分页控件
     */
    function pagination(container, data, onPage, onSize) {
        var el = typeof container === 'string' ? document.querySelector(container) : container;
        if (!el) return;
        el.innerHTML = '';
        el.classList.add('app-pagination');
        var total = Number(data.total || 0), current = Number(data.pageNum || 1), pages = Number(data.pages || 0);
        var info = document.createElement('span');
        info.className = 'pagination-info';
        info.textContent = '共 ' + total + ' 条，第 ' + current + '/' + Math.max(pages, 1) + ' 页';
        el.appendChild(info);
        function button(label, page, disabled, active, title) {
            var b = document.createElement('button');
            b.type = 'button';
            b.textContent = label;
            b.disabled = !!disabled;
            if (active) b.className = 'active';
            if (title) b.title = title;
            b.addEventListener('click', function () { onPage(page); });
            el.appendChild(b);
        }
        button('上一页', current - 1, current <= 1, false, '上一页');
        // 页码窗口：以当前页为中心最多显示 5 个页码，并保证窗口不越界
        var start = Math.max(1, current - 2), end = Math.min(pages, start + 4);
        start = Math.max(1, end - 4);
        for (var i = start; i <= end; i++) button(String(i), i, false, i === current);
        button('下一页', current + 1, current >= pages || pages === 0, false, '下一页');
        if (onSize) {
            var select = document.createElement('select');
            select.setAttribute('aria-label', '每页条数');
            [10, 20, 50].forEach(function (size) {
                var option = document.createElement('option');
                option.value = size;
                option.textContent = size + ' 条/页';
                option.selected = Number(data.pageSize || 10) === size;
                select.appendChild(option);
            });
            select.addEventListener('change', function () { onSize(Number(select.value)); });
            el.appendChild(select);
        }
    }

    /**
     * 退出登录：调用登出接口后整页跳到登录页。
     * @returns {void}
     * 副作用：POST /api/auth/logout；无论成功或失败都会 location.replace 到 /page/login
     *          （用 replace 是为了让浏览器后退键回不到已登出的页面）
     */
    function logout() {
        var control = claimPendingControl();
        setBusy(control, true);
        fetch(context + '/api/auth/logout', { method: 'POST', headers: { 'X-Requested-With': 'XMLHttpRequest' } })
            .then(function () { location.replace(context + '/page/login'); })
            .catch(function () { location.replace(context + '/page/login'); });
    }

    /**
     * 注入右下角“回到顶部”浮动按钮（页面已有 .back-to-top 时跳过）。
     * @returns {void}
     * 副作用：向 body 插入按钮、监听 scroll（用 requestAnimationFrame 节流）、
     *          滚动超过 600px 才显示；点击后平滑滚回顶部（用户开启减少动效时直接跳转）
     */
    function initBackToTop() {
        if (document.querySelector('.back-to-top')) return;
        var button = document.createElement('button');
        button.type = 'button';
        button.className = 'back-to-top';
        button.setAttribute('aria-label', '回到顶部');
        button.title = '回到顶部';
        button.innerHTML = '<i data-lucide="arrow-up"></i>';
        document.body.appendChild(button);
        if (window.lucide) window.lucide.createIcons({ attrs: { 'stroke-width': 1.8 } });
        var ticking = false;
        function sync() {
            button.classList.toggle('show', window.scrollY > 600);
            ticking = false;
        }
        window.addEventListener('scroll', function () {
            if (!ticking) {
                ticking = true;
                window.requestAnimationFrame(sync);
            }
        }, { passive: true });
        button.addEventListener('click', function () {
            var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
            window.scrollTo({ top: 0, behavior: reduce ? 'auto' : 'smooth' });
        });
        sync();
    }

    /**
     * 滚动淡入：元素第一次进入视口时加上 .sz-in 播放淡入动画，之后不再观察。
     * 不支持 IntersectionObserver 或用户要求减少动效时直接跳过（元素保持默认可见）。
     * @returns {void}
     * 副作用：给命中的元素加 .sz-reveal、设置 transition-delay、创建 IntersectionObserver
     */
    function initScrollReveal() {
        if (!window.IntersectionObserver) return;
        if (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
        var nodes = [].slice.call(document.querySelectorAll(
            '.core-entry, .home-species, .section-heading, .page-heading, .filter-bar, ' +
            '.data-panel, .species-card, .detail-section, .sample-item, .home-grid > *'
        ));
        if (!nodes.length) return;
        var observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (!entry.isIntersecting) return;
                entry.target.classList.add('sz-in');
                observer.unobserve(entry.target);
            });
        }, { threshold: 0.08, rootMargin: '0px 0px -6% 0px' });
        nodes.forEach(function (node, index) {
            if (node.closest('.chat-layout, .app-modal, .app-header, .mobile-bottom-nav')) return;
            node.classList.add('sz-reveal');
            node.style.transitionDelay = (Math.min(index, 8) % 5) * 55 + 'ms';
            observer.observe(node);
        });
    }

    /**
     * 顶栏滚动状态：页面往下滚超过 6px 时给 .app-header 加 .scrolled（用于收缩/加阴影）。
     * @returns {void}
     * 副作用：监听 scroll（rAF 节流）并切换 class
     */
    function initHeaderScroll() {
        var header = document.querySelector('.app-header');
        if (!header) return;
        var ticking = false;
        function sync() {
            header.classList.toggle('scrolled', window.scrollY > 6);
            ticking = false;
        }
        window.addEventListener('scroll', function () {
            if (!ticking) {
                ticking = true;
                window.requestAnimationFrame(sync);
            }
        }, { passive: true });
        sync();
    }

    /**
     * 移动端底部导航高亮：根据当前 pathname 给对应链接加 .active 与 aria-current。
     * 首页做了特殊处理：/index.jsp 与 / 视为同一页。
     * @returns {void}
     * 副作用：修改链接的 class 与 aria-current
     */
    function initMobileNavActive() {
        var links = document.querySelectorAll('.mobile-bottom-nav a');
        if (!links.length) return;
        var path = window.location.pathname;
        links.forEach(function (link) {
            var target = link.pathname || '';
            if (target === path) {
                link.classList.add('active');
                return;
            }
            if (/\/index\.jsp$/.test(target) && path === target.replace(/index\.jsp$/, '')) {
                link.classList.add('active');
            }
        });
        document.querySelectorAll('.mobile-bottom-nav a.active').forEach(function (link) {
            link.setAttribute('aria-current', 'page');
        });
    }

    /**
     * 页面顶部滚动进度条：把已滚动比例写进 transform: scaleX()，纯 CSS 绘制，不改布局。
     * @returns {void}
     * 副作用：向 body 插入 .scroll-progress 节点，监听 scroll 与 resize
     */
    function initScrollProgress() {
        var bar = document.createElement('div');
        bar.className = 'scroll-progress';
        bar.setAttribute('aria-hidden', 'true');
        document.body.appendChild(bar);
        var ticking = false;
        function sync() {
            var doc = document.documentElement;
            var max = doc.scrollHeight - window.innerHeight;
            var ratio = max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
            bar.style.transform = 'scaleX(' + ratio + ')';
            ticking = false;
        }
        window.addEventListener('scroll', function () {
            if (!ticking) {
                ticking = true;
                window.requestAnimationFrame(sync);
            }
        }, { passive: true });
        window.addEventListener('resize', sync, { passive: true });
        sync();
    }

    /**
     * 卡片光斑效果：鼠标在卡片上移动时，把指针相对位置写进 CSS 变量 --spot-x/--spot-y。
     * 仅在支持 hover 的精确指针设备（鼠标/触控笔）上启用，触屏设备直接跳过。
     * @returns {void}
     * 副作用：监听 pointermove（passive）、给卡片设置内联 CSS 变量；
     *          用 rAF 合并高频移动事件，避免卡顿
     */
    function initCardSpotlight() {
        if (!window.matchMedia) return;
        if (!window.matchMedia('(hover: hover) and (pointer: fine)').matches) return;
        var pending = null, ticking = false;
        document.addEventListener('pointermove', function (event) {
            var card = event.target && event.target.closest
                ? event.target.closest('.core-entry, .species-card, .home-species') : null;
            if (!card) return;
            pending = { card: card, x: event.clientX, y: event.clientY };
            if (ticking) return;
            ticking = true;
            window.requestAnimationFrame(function () {
                ticking = false;
                if (!pending) return;
                var rect = pending.card.getBoundingClientRect();
                pending.card.style.setProperty('--spot-x', (pending.x - rect.left) + 'px');
                pending.card.style.setProperty('--spot-y', (pending.y - rect.top) + 'px');
            });
        }, { passive: true });
    }

    /**
     * 图片淡入：给尚未加载完的 img 加 .img-fade，加载完成（或失败）后换成 .img-loaded。
     * 用 MutationObserver 监听后插入的图片（如接口渲染出来的列表），无需页面手动调用。
     * @returns {void}
     * 副作用：给 img 增删 class、绑定 load/error 监听、观察 body 子树变化
     */
    function initImageFade() {
        if (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

        function prepare(img) {
            if (img.classList.contains('img-fade') || img.classList.contains('img-loaded')) return;
            if (img.complete && img.naturalWidth > 0) return;
            img.classList.add('img-fade');
            function done() {
                img.classList.add('img-loaded');
                img.removeEventListener('load', done);
                img.removeEventListener('error', done);
            }
            img.addEventListener('load', done);
            img.addEventListener('error', done);
        }

        function collect(root) {
            if (!root) return;
            if (root.nodeType === 1 && root.tagName === 'IMG') prepare(root);
            var images = root.querySelectorAll ? root.querySelectorAll('img') : [];
            for (var i = 0; i < images.length; i++) prepare(images[i]);
        }

        collect(document.body);
        if (!window.MutationObserver) return;
        var observer = new window.MutationObserver(function (mutations) {
            for (var i = 0; i < mutations.length; i++) {
                var added = mutations[i].addedNodes;
                for (var j = 0; j < added.length; j++) collect(added[j]);
            }
        });
        observer.observe(document.body, { childList: true, subtree: true });
    }

    /**
     * 全局操作反馈：让任意按钮/链接/表单提交都能自动出现 loading 状态。
     * 手段：捕获阶段记录被点击的控件 -> 包装 window.fetch，请求期间对该控件 setBusy。
     * @returns {void}
     * 副作用：重写 window.fetch（打上 _szBusy 标记防止重复包装）、绑定 click/submit 监听、
     *          pageshow 时清理残留的 loading 状态（防止浏览器前进/后退缓存留下禁用按钮）
     */
    function initActionFeedback() {
        document.addEventListener('click', function (event) {
            var target = event.target;
            var control = target && target.closest
                ? target.closest('button, a.btn, a.btn-app, [role="button"]') : null;
            if (control) rememberControl(control);
        }, true);
        document.addEventListener('submit', function (event) {
            var form = event.target;
            rememberControl(event.submitter || form.querySelector('button[type="submit"], button:not([type])'));
        }, true);
        document.addEventListener('submit', function (event) {
            if (event.defaultPrevented) return;
            var form = event.target;
            if (form.hasAttribute('data-no-loading') || (form.target && form.target.toLowerCase() !== '_self')) return;
            var submitter = event.submitter || form.querySelector('button[type="submit"], button:not([type])');
            setTimeout(function () { setBusy(submitter, true); }, 0);
        });
        // 包装原生 fetch：请求期间给刚才点击的控件加 loading，完成/失败后还原
        // _szBusy 标记用于防止脚本重复加载时把 fetch 反复包装
        if (window.fetch && !window.fetch._szBusy) {
            var nativeFetch = window.fetch;
            var trackedFetch = function () {
                var control = claimPendingControl();
                setBusy(control, true);
                return nativeFetch.apply(window, arguments).then(function (response) {
                    setBusy(control, false);
                    return response;
                }, function (error) {
                    setBusy(control, false);
                    throw error;
                });
            };
            trackedFetch._szBusy = true;
            window.fetch = trackedFetch;
        }
        window.addEventListener('pageshow', function () {
            document.querySelectorAll('[data-sz-busy="true"]').forEach(function (control) { setBusy(control, false); });
        });
    }

    /**
     * 站内跳转时的顶部进度条：点击同源普通链接后显示 .route-progress，新页面加载后自动消失。
     * @returns {void}
     * 副作用：向 body 插入 .route-progress 节点；点击时给 html 加 .sz-navigating；
     *          pageshow 时复位（含浏览器后退缓存的场景）
     */
    function initPageTransitions() {
        var progress = document.createElement('div');
        progress.className = 'route-progress';
        progress.setAttribute('aria-hidden', 'true');
        progress.innerHTML = '<span></span>';
        document.body.appendChild(progress);

        function reset() {
            document.documentElement.classList.remove('sz-navigating');
            progress.classList.remove('show');
        }

        document.addEventListener('click', function (event) {
            // 下列情况都不算普通跳转，不显示进度条：已阻止默认行为、按了功能键、非左键
            if (event.defaultPrevented || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
            if (event.button !== undefined && event.button !== 0) return;
            var target = event.target;
            var link = target && target.closest ? target.closest('a[href]') : null;
            if (!link || link.hasAttribute('download') || link.hasAttribute('data-no-transition')) return;
            var frame = (link.getAttribute('target') || '_self').toLowerCase();
            if (frame !== '_self') return;
            var raw = (link.getAttribute('href') || '').trim();
            if (!raw || raw.charAt(0) === '#' || /^(javascript|mailto|tel):/i.test(raw)) return;
            var url;
            try { url = new URL(link.href, window.location.href); } catch (ignore) { return; }
            if (url.origin !== window.location.origin || !/^https?:$/.test(url.protocol)) return;
            if (url.pathname === window.location.pathname && url.search === window.location.search && url.hash) return;
            document.documentElement.classList.add('sz-navigating');
            progress.classList.add('show');
        });
        window.addEventListener('pageshow', reset);
    }

    /**
     * 导航栏当前页标记：给与当前 pathname 匹配的导航链接补上 aria-current="page"，方便读屏软件。
     * @returns {void}
     * 副作用：修改导航链接的 class 与 aria-current
     */
    function initNavigationState() {
        var path = window.location.pathname;
        document.querySelectorAll('.app-links > a.active').forEach(function (link) {
            link.setAttribute('aria-current', 'page');
        });
        document.querySelectorAll('.nav-popover a').forEach(function (link) {
            if (link.pathname !== path) return;
            link.classList.add('active');
            link.setAttribute('aria-current', 'page');
        });
    }

    /**
     * 导航里 details.nav-work 折叠菜单的动效与可访问性。
     * 关闭时先播 150ms 的 .closing 动画再真正收起；开启减少动效时直接收起。
     * @returns {void}
     * 副作用：绑定 click / toggle / keydown（Esc 收起）监听，设置 aria-label、aria-expanded，
     *          点击菜单外部自动收起
     */
    function initDisclosureMotion() {
        var disclosures = [].slice.call(document.querySelectorAll('details.nav-work'));
        if (!disclosures.length) return;

        function close(detail, focus) {
            clearTimeout(detail._szCloseTimer);
            if (!detail.open) return;
            if (reducedMotion()) {
                detail.open = false;
            } else {
                detail.classList.add('closing');
                detail._szCloseTimer = setTimeout(function () {
                    detail.open = false;
                    detail.classList.remove('closing');
                }, 150);
            }
            if (focus) {
                var summary = detail.querySelector('summary');
                if (summary) summary.focus();
            }
        }

        disclosures.forEach(function (detail) {
            var summary = detail.querySelector('summary');
            if (!summary) return;
            summary.setAttribute('aria-label', summary.textContent.trim());
            summary.addEventListener('click', function (event) {
                if (!detail.open) {
                    clearTimeout(detail._szCloseTimer);
                    detail.classList.remove('closing');
                    return;
                }
                event.preventDefault();
                close(detail, false);
            });
            detail.addEventListener('toggle', function () {
                if (!detail.open) return;
                clearTimeout(detail._szCloseTimer);
                detail.classList.remove('closing');
                summary.setAttribute('aria-expanded', 'true');
            });
            summary.setAttribute('aria-expanded', detail.open ? 'true' : 'false');
            detail.addEventListener('toggle', function () {
                if (!detail.open) summary.setAttribute('aria-expanded', 'false');
            });
        });
        document.addEventListener('click', function (event) {
            disclosures.forEach(function (detail) {
                if (detail.open && !detail.contains(event.target)) close(detail, false);
            });
        });
        document.addEventListener('keydown', function (event) {
            if (event.key !== 'Escape') return;
            disclosures.forEach(function (detail) { close(detail, detail.contains(document.activeElement)); });
        });
    }

    /**
     * 分段控件（.task-types / .taxon-tabs）的滑动指示块与键盘操作。
     * 会插入 .segmented-indicator，随选中按钮的位置/尺寸移动；支持左右键、Home、End 切换。
     * @returns {void}
     * 副作用：修改容器与按钮的 DOM/属性（role、aria-selected/aria-pressed、tabIndex），
     *           监听 keydown、resize，并用 MutationObserver/ResizeObserver 跟随布局变化
     */
    function initSegmentedControls() {
        var groups = [].slice.call(document.querySelectorAll('.task-types, .taxon-tabs'));
        if (!groups.length) return;

        function setup(group) {
            var buttons = [].slice.call(group.querySelectorAll('button'));
            if (!buttons.length) return;
            var indicator = document.createElement('span');
            indicator.className = 'segmented-indicator';
            indicator.setAttribute('aria-hidden', 'true');
            group.insertBefore(indicator, group.firstChild);
            group.classList.add('segmented');
            var tablist = group.getAttribute('role') === 'tablist';

            function activeButton() {
                return group.querySelector('button.active') || buttons[0];
            }

            function update() {
                var active = activeButton();
                if (!active) return;
                indicator.style.left = active.offsetLeft + 'px';
                indicator.style.top = active.offsetTop + 'px';
                indicator.style.width = active.offsetWidth + 'px';
                indicator.style.height = active.offsetHeight + 'px';
                buttons.forEach(function (button) {
                    var selected = button === active;
                    button.tabIndex = selected ? 0 : -1;
                    button.setAttribute(tablist ? 'aria-selected' : 'aria-pressed', selected ? 'true' : 'false');
                    if (tablist) button.setAttribute('role', 'tab');
                });
            }

            group.addEventListener('keydown', function (event) {
                var keys = ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'Home', 'End'];
                if (keys.indexOf(event.key) < 0) return;
                event.preventDefault();
                var current = buttons.indexOf(document.activeElement);
                if (current < 0) current = buttons.indexOf(activeButton());
                var next = current;
                if (event.key === 'Home') next = 0;
                else if (event.key === 'End') next = buttons.length - 1;
                else if (event.key === 'ArrowRight' || event.key === 'ArrowDown') next = (current + 1) % buttons.length;
                else next = (current - 1 + buttons.length) % buttons.length;
                buttons[next].focus();
                buttons[next].click();
            });
            update();
            window.requestAnimationFrame(function () { group.classList.add('segmented-ready'); });
            if (window.MutationObserver) {
                var observer = new MutationObserver(update);
                observer.observe(group, { attributes: true, attributeFilter: ['class'], subtree: true });
            }
            if (window.ResizeObserver) {
                var resizeObserver = new ResizeObserver(update);
                resizeObserver.observe(group);
            }
        }

        groups.forEach(setup);
        var ticking = false;
        window.addEventListener('resize', function () {
            if (ticking) return;
            ticking = true;
            window.requestAnimationFrame(function () {
                groups.forEach(function (group) {
                    var active = group.querySelector('button.active');
                    var indicator = group.querySelector('.segmented-indicator');
                    if (!active || !indicator) return;
                    indicator.style.left = active.offsetLeft + 'px';
                    indicator.style.top = active.offsetTop + 'px';
                    indicator.style.width = active.offsetWidth + 'px';
                    indicator.style.height = active.offsetHeight + 'px';
                });
                ticking = false;
            });
        }, { passive: true });
    }

    /**
     * 列表入场动画：给表格行/卡片/列表项加上依次淡入的 class 与 animation-delay。
     * 同样用 MutationObserver 处理接口动态渲染出来的节点；已处理过的元素打 data-sz-motion 标记避免重复。
     * @returns {void}
     * 副作用：给元素加 class、写入内联 animationDelay、观察 body 子树变化
     */
    function initListMotion() {
        var selector = '.data-panel tbody tr, .table tbody tr, .activity-list li, .species-card, .home-species, .candidate, .sample-item, .message, .prompt-examples button';

        function animate(element) {
            if (!element || element.nodeType !== 1 || element.hasAttribute('data-sz-motion')) return;
            if (element.classList.contains('sz-reveal')) return;
            element.setAttribute('data-sz-motion', 'done');
            if (reducedMotion()) return;
            var order = 0;
            var sibling = element.previousElementSibling;
            while (sibling) {
                if (sibling.hasAttribute('data-sz-motion')) order++;
                sibling = sibling.previousElementSibling;
            }
            if (order > 9) order = 0;
            element.classList.add(element.tagName === 'TR' ? 'sz-row-enter' : 'sz-list-enter');
            element.style.animationDelay = Math.min(order, 7) * 35 + 'ms';
        }

        function collect(root) {
            if (!root || root.nodeType !== 1) return;
            if (root.matches(selector)) animate(root);
            var elements = root.querySelectorAll ? root.querySelectorAll(selector) : [];
            for (var i = 0; i < elements.length; i++) animate(elements[i]);
        }

        collect(document.body);
        if (!window.MutationObserver) return;
        var observer = new MutationObserver(function (mutations) {
            mutations.forEach(function (mutation) {
                for (var i = 0; i < mutation.addedNodes.length; i++) collect(mutation.addedNodes[i]);
            });
        });
        observer.observe(document.body, { childList: true, subtree: true });
    }

    /**
     * 弹窗开关动效与页面滚动锁定：监听 .app-modal-mask 的 class 变化，
     * 关闭时补 180ms 的 .is-closing 动画；任一模态框可见时给 body 加 .sz-modal-open 锁滚动。
     * @returns {void}
     * 副作用：修改 mask/body 的 class，创建 MutationObserver
     */
    function initModalMotion() {
        var masks = [].slice.call(document.querySelectorAll('.app-modal-mask'));
        if (!masks.length) return;

        function syncBody() {
            var visible = document.querySelector('.app-modal-mask.show, .app-modal-mask.is-closing');
            document.body.classList.toggle('sz-modal-open', !!visible);
        }

        masks.forEach(function (mask) {
            var wasOpen = mask.classList.contains('show');
            var closeTimer;
            if (!window.MutationObserver) return;
            var observer = new MutationObserver(function () {
                var open = mask.classList.contains('show');
                if (open) {
                    clearTimeout(closeTimer);
                    if (mask.classList.contains('is-closing')) mask.classList.remove('is-closing');
                } else if (wasOpen && !reducedMotion()) {
                    clearTimeout(closeTimer);
                    mask.classList.add('is-closing');
                    closeTimer = setTimeout(function () {
                        mask.classList.remove('is-closing');
                        syncBody();
                    }, 180);
                }
                wasOpen = open;
                syncBody();
            });
            observer.observe(mask, { attributes: true, attributeFilter: ['class'] });
        });
        syncBody();
    }

    /**
     * 数字滚动动画：从 0 递增到元素文本里原有的数字，保留原有的前缀、后缀、小数位和千分位。
     * @param {Element} el 目标元素，其 textContent 里必须含数字（如“共 1,234 条”）
     * @param {number} [duration=900] 动画时长（毫秒），传 0 表示不播放、直接显示结果
     * @returns {void}
     * 副作用：反复修改 el.textContent；用 requestAnimationFrame 驱动（三次缓出曲线）；
     *          开启减少动效时直接跳到终值
     */
    function countUp(el, duration) {
        duration = duration || 900;
        var text = el.textContent || '';
        var hit = /-?\d[\d,]*(?:\.\d+)?/.exec(text);
        if (!hit) return;
        var raw = hit[0];
        var target = parseFloat(raw.replace(/,/g, ''));
        if (!isFinite(target)) return;
        var dot = raw.indexOf('.');
        var decimals = dot > -1 ? raw.length - dot - 1 : 0;
        var grouping = raw.indexOf(',') > -1;
        var prefix = text.slice(0, hit.index);
        var suffix = text.slice(hit.index + raw.length);
        function fmt(v) {
            var s = decimals > 0 ? v.toFixed(decimals) : String(Math.round(v));
            if (grouping) { var seg = s.split('.'); seg[0] = seg[0].replace(/\B(?=(\d{3})+(?!\d))/g, ','); s = seg.join('.'); }
            return prefix + s + suffix;
        }
        if (reducedMotion()) { el.textContent = fmt(target); return; }
        var start = null;
        function step(ts) {
            if (start === null) start = ts;
            var p = Math.min(1, (ts - start) / duration);
            el.textContent = fmt(target * (1 - Math.pow(1 - p, 3)));
            if (p < 1) window.requestAnimationFrame(step);
            else el.textContent = fmt(target);
        }
        el.textContent = fmt(0);
        window.requestAnimationFrame(step);
    }

    /**
     * 初始化所有 [data-countup] 数字：进入视口 40% 时才播放一次滚动动画。
     * @returns {void}
     * 副作用：创建 IntersectionObserver；不支持观察器或要求减少动效时直接渲染终值
     */
    function initCountUp() {
        var nodes = [].slice.call(document.querySelectorAll('[data-countup]'));
        if (!nodes.length || reducedMotion()) {
            nodes.forEach(function (n) { countUp(n, 0); });
            return;
        }
        if (!window.IntersectionObserver) { nodes.forEach(function (n) { countUp(n); }); return; }
        var seen = new WeakSet();
        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (!entry.isIntersecting) return;
                var el = entry.target;
                if (seen.has(el)) return;
                seen.add(el);
                countUp(el);
                io.unobserve(el);
            });
        }, { threshold: 0.4 });
        nodes.forEach(function (n) { io.observe(n); });
    }

    // 哪些容器算“列表区域”：骨架屏与空状态只会作用在这些容器内部，避免误伤页面其它地方
    var LIST_CONTEXT = '.data-panel, .species-grid, .card-grid, .post-list, .notice-list, .session-list, .activity-list, .comment-list, .app-list, #taskList, #questionList, #postList, #postArea, #cmtList, #speciesGrid, #grid, #list, #detailContent, #taskDetail, #questionDetail, #taxonTree';

    /**
     * 判断节点是否位于列表区域内（骨架屏/空状态只在列表区域生效）。
     * @param {Element} node 待判断的节点
     * @returns {boolean} 在列表区域内返回 true
     */
    function inListContext(node) {
        return !!(node && node.closest && node.closest(LIST_CONTEXT));
    }

    /**
     * 根据节点所在容器推断骨架屏样式：卡片网格 / 表格 / 列表 / 纯文本条。
     * @param {Element} node 任意节点
     * @returns {string} 'card-grid' | 'table' | 'list' | 'bars'
     */
    function presetFor(node) {
        if (node.closest('.species-grid, .card-grid')) return 'card-grid';
        if (node.closest('tbody')) return 'table';
        if (node.closest('.post-list, .notice-list, .session-list, .comment-list, .activity-list')) return 'list';
        return 'bars';
    }

    /**
     * 各骨架样式默认的占位条数（避免骨架屏过高或过矮，造成页面跳动）。
     * @param {string} preset 骨架样式，见 presetFor()
     * @returns {number} 占位条/行/卡片数量
     */
    function countFor(preset) {
        return preset === 'card-grid' ? 8 : preset === 'table' ? 6 : preset === 'list' ? 5 : 4;
    }

    /**
     * 生成骨架屏的 HTML 字符串（纯静态占位，不含真实数据）。
     * @param {string} preset 骨架样式：'card-grid' | 'table' | 'list' | 'bars'
     * @param {number} [count] 占位数量，默认取 countFor(preset)
     * @returns {string} 可直接赋给 innerHTML 的 HTML
     */
    function skeletonHTML(preset, count) {
        count = count || countFor(preset);
        var i, html = [];
        if (preset === 'card-grid') {
            for (i = 0; i < count; i++) html.push('<div class="sz-skel-card"><span class="sk-img"></span><span class="sk-line w70"></span><span class="sk-line"></span><span class="sk-line w40"></span></div>');
            return '<div class="sz-skel-grid">' + html.join('') + '</div>';
        }
        if (preset === 'table') {
            for (i = 0; i < count; i++) html.push('<tr class="sz-skel-row"><td><span class="sk-line w80"></span></td><td><span class="sk-line w60"></span></td><td><span class="sk-line w40"></span></td></tr>');
            return '<table class="table sz-skel-table"><tbody>' + html.join('') + '</tbody></table>';
        }
        if (preset === 'list') {
            for (i = 0; i < count; i++) html.push('<div class="sz-skel-row"><span class="sk-dot"></span><span class="sk-col"><span class="sk-line w70"></span><span class="sk-line w50"></span></span></div>');
            return '<div class="sz-skel-list">' + html.join('') + '</div>';
        }
        for (i = 0; i < count; i++) html.push('<span class="sk-line ' + (i % 3 === 0 ? 'w70' : i % 3 === 1 ? '' : 'w40') + '"></span>');
        return '<div class="sz-skel-list">' + html.join('') + '</div>';
    }

    /**
     * 在指定容器里显示骨架屏（会覆盖容器原有内容）。页面加载数据前调用，数据回来后再 clearSkeleton。
     * @param {string|Element} host 容器选择器或 DOM 节点
     * @param {string} [preset] 骨架样式，不传则按容器结构自动推断
     * @param {number} [count] 占位数量
     * @returns {void}
     * 副作用：清空容器内容、加 .sz-skeleton-host class
     */
    function skeleton(host, preset, count) {
        var el = typeof host === 'string' ? document.querySelector(host) : host;
        if (!el) return;
        el.classList.add('sz-skeleton-host');
        el.innerHTML = skeletonHTML(preset || presetFor(el), count);
    }

    /**
     * 移除容器里的骨架屏节点并去掉 .sz-skeleton-host（真实数据已渲染时调用）。
     * @param {string|Element} host 容器选择器或 DOM 节点
     * @returns {void}
     * 副作用：删除容器内 .sz-skel-* 节点、移除 class
     */
    function clearSkeleton(host) {
        var el = typeof host === 'string' ? document.querySelector(host) : host;
        if (!el) return;
        el.querySelectorAll('.sz-skel-grid, .sz-skel-list, .sz-skel-table').forEach(function (s) { s.remove(); });
        el.classList.remove('sz-skeleton-host');
    }

    /**
     * 自动骨架屏：把老页面里手写的“加载中”占位（.loading-state / .loading / 单行“加载中”表格）
     * 自动替换成统一风格的骨架屏，并监听后续插入的节点。
     * 真实数据插入后，自动移除骨架屏（见内部 MutationObserver 的 host 判断）。
     * @returns {void}
     * 副作用：改写命中的占位节点内容与 class、创建 MutationObserver
     */
    function initAutoSkeleton() {
        function process(node) {
            if (!node || node.nodeType !== 1) return;
            if (/(^|\s)(loading-state|loading)(\s|$)/.test(node.className || '') && inListContext(node) && !node.dataset.szDone) {
                node.dataset.szDone = '1';
                node.classList.remove('loading-state', 'loading');
                node.classList.add('sz-skeleton-host');
                node.innerHTML = skeletonHTML(presetFor(node));
                return;
            }
            if (node.tagName === 'TR') {
                var tb = node.closest('tbody');
                if (tb && tb.querySelectorAll('tr').length === 1 && /加载中|正在读取|读取中|正在加载/.test((node.textContent || '').trim())) {
                    var td = node.querySelector('td');
                    if (td) { td.classList.add('sz-skel-td'); td.innerHTML = '<span class="sk-line w70"></span><span class="sk-line w40"></span>'; }
                }
            }
        }
        document.querySelectorAll('.loading-state, .loading').forEach(process);
        document.querySelectorAll('tbody').forEach(function (tb) { if (tb.rows && tb.rows.length === 1) process(tb.rows[0]); });
        if (!window.MutationObserver) return;
        var ob = new MutationObserver(function (muts) {
            muts.forEach(function (m) {
                for (var i = 0; i < m.addedNodes.length; i++) {
                    var n = m.addedNodes[i];
                    if (n.nodeType !== 1) continue;
                    process(n);
                    var host = n.closest && n.closest('.sz-skeleton-host');
                    if (host && host !== n) {
                        var skelSel = '.sz-skel-grid, .sz-skel-list, .sz-skel-table';
                        var internal = n.matches && (n.matches(skelSel) || !!n.closest(skelSel));
                        if (!internal) {
                            host.querySelectorAll(skelSel).forEach(function (s) { s.remove(); });
                            host.classList.remove('sz-skeleton-host');
                        }
                    }
                }
            });
        });
        ob.observe(document.body, { childList: true, subtree: true });
    }

    /**
     * 自动空状态：.data-panel 里的表格没有任何数据行时，补一行“暂无数据”提示。
     * @returns {void}
     * 副作用：向 tbody 追加 .sz-empty-row、调用 lucide 重新渲染图标、创建 MutationObserver
     */
    function initAutoEmpty() {
        function ensure() {
            document.querySelectorAll('.data-panel tbody').forEach(function (tb) {
                if (tb.dataset.szSkipEmpty) return;
                if (tb.querySelector('tr:not(.sz-skel-row):not(.sz-empty-row)')) return;
                if (tb.querySelector('.sz-empty-row')) return;
                var table = tb.closest('table');
                var cols = table ? (table.querySelectorAll('thead th').length || table.querySelectorAll('tr th').length || 1) : 1;
                var tr = document.createElement('tr'); tr.className = 'sz-empty-row';
                var td = document.createElement('td'); td.colSpan = cols;
                td.innerHTML = '<div class="empty-state empty-inline"><i data-lucide="inbox"></i><h3>暂无数据</h3><p>换个筛选条件再试试</p></div>';
                tr.appendChild(td); tb.appendChild(tr);
                if (window.lucide) window.lucide.createIcons({ attrs: { 'stroke-width': 1.8 } });
            });
        }
        ensure();
        if (!window.MutationObserver) return;
        var ob = new MutationObserver(ensure);
        document.querySelectorAll('.data-panel').forEach(function (panel) {
            ob.observe(panel, { childList: true, subtree: true });
        });
    }

    /**
     * 插入背景氛围层 .app-ambient（纯装饰，aria-hidden，不接收鼠标事件）。
     * @returns {void}
     * 副作用：向 body 最前面插入一个 div；已存在则跳过
     */
    function initAmbient() {
        if (document.querySelector('.app-ambient')) return;
        var layer = document.createElement('div');
        layer.className = 'app-ambient';
        layer.setAttribute('aria-hidden', 'true');
        document.body.insertBefore(layer, document.body.firstChild);
    }

    /**
     * 命令面板（Ctrl/⌘+K 或 / 唤起）：搜索导航链接与常用操作，回车执行、Esc 关闭。
     * 命令项在每次打开时重新收集（buildCommands），因此导航变化后无需刷新页面。
     * @returns {void}
     * 副作用：向 body 插入 .cmd-palette 面板、在账号区插入搜索按钮、绑定键盘监听、
     *           暴露 Senzhi.commandPalette = { open, close }、
     *           切换列表密度时写 cookie senzhi_density
     */
    function initCommandPalette() {
        if (document.querySelector('.cmd-palette')) return;
        var wrap = document.createElement('div');
        wrap.className = 'cmd-palette';
        wrap.setAttribute('hidden', '');
        wrap.innerHTML = '<div class="cmd-mask" data-close></div>'
            + '<div class="cmd-panel" role="dialog" aria-modal="true" aria-label="命令面板">'
            + '<div class="cmd-input-row"><i data-lucide="search"></i>'
            + '<input type="text" class="cmd-input" placeholder="搜索页面或操作，支持中文名称" autocomplete="off" spellcheck="false"/></div>'
            + '<ul class="cmd-list"></ul>'
            + '<div class="cmd-footer"><span>↑↓ 选择</span><span>↵ 执行</span><span>Esc 关闭</span><span style="margin-left:auto">Ctrl/⌘ + K</span></div>'
            + '</div>';
        document.body.appendChild(wrap);

        var input = wrap.querySelector('.cmd-input');
        var list = wrap.querySelector('.cmd-list');
        var active = -1;
        var lastFocus = null;

        function buildCommands() {
            var cmds = [];
            var seen = {};
            document.querySelectorAll('.app-links a, .nav-popover a').forEach(function (a) {
                var label = (a.textContent || '').trim();
                if (!label) return;
                var href = a.getAttribute('href') || '';
                var key = label + '|' + href;
                if (seen[key]) return;
                seen[key] = 1;
                cmds.push({ label: label, hint: href, kind: 'nav', run: function () { location.href = a.href; } });
            });
            if (document.querySelector('[data-logout]')) cmds.push({ label: '退出登录', hint: '账号', kind: 'action', run: function () { Senzhi.logout(); } });
            cmds.push({ label: '回到顶部', hint: '导航', kind: 'action', run: function () { window.scrollTo({ top: 0, behavior: reducedMotion() ? 'auto' : 'smooth' }); } });
            cmds.push({ label: '切换列表密度', hint: '显示', kind: 'action', run: function () {
                var compact = document.body.classList.toggle('density-compact');
                document.cookie = 'senzhi_density=' + (compact ? 'compact' : 'comfortable') + ';path=' + (context || '/') + ';max-age=2592000;samesite=lax';
                Senzhi.toast(compact ? '已切换为紧凑密度' : '已切换为舒适密度', 'info');
            } });
            cmds.push({ label: '返回首页', hint: '导航', kind: 'action', run: function () { location.href = context + '/index.jsp'; } });
            return cmds;
        }
        var commands = buildCommands();

        function score(label, q) {
            var l = label.toLowerCase(), k = q.toLowerCase();
            if (l.indexOf(k) === 0) return 3;
            if (l.indexOf(k) > -1) return 2;
            return 0;
        }

        function highlight(label, q) {
            if (!q) return esc(label);
            var idx = label.toLowerCase().indexOf(q.toLowerCase());
            if (idx < 0) return esc(label);
            return esc(label.slice(0, idx)) + '<mark>' + esc(label.slice(idx, idx + q.length)) + '</mark>' + esc(label.slice(idx + q.length));
        }

        function render() {
            var q = input.value.trim();
            var matches = commands.filter(function (c) { return !q || score(c.label, q); });
            if (q) matches.sort(function (a, b) { return score(b.label, q) - score(a.label, q); });
            list.innerHTML = '';
            if (!matches.length) {
                list.innerHTML = '<li class="cmd-empty">没有匹配的页面或操作，试试其它关键词</li>';
                active = -1;
                return;
            }
            matches.slice(0, 8).forEach(function (c, i) {
                var li = document.createElement('li');
                li.className = 'cmd-item' + (i === active ? ' active' : '');
                li.innerHTML = '<i class="cmd-icon" data-lucide="' + (c.kind === 'action' ? 'zap' : 'compass') + '"></i>'
                    + '<span class="cmd-label">' + highlight(c.label, q) + '</span>'
                    + '<span class="cmd-hint">' + esc(c.hint || '') + '</span>';
                li.addEventListener('click', function () { c.run(); close(); });
                li.addEventListener('mouseenter', function () {
                    active = i;
                    [].slice.call(list.children).forEach(function (x, j) { x.classList.toggle('active', j === i); });
                });
                list.appendChild(li);
            });
            if (window.lucide) window.lucide.createIcons({ attrs: { 'stroke-width': 1.8 } });
            if (active >= list.children.length) active = 0;
            if (active >= 0) { var cur = list.children[active]; if (cur) cur.classList.add('active'); }
        }

        function open() {
            if (!wrap.hasAttribute('hidden')) return;
            lastFocus = document.activeElement;
            commands = buildCommands();
            active = 0;
            input.value = '';
            wrap.removeAttribute('hidden');
            document.body.classList.add('cmd-open');
            setTimeout(function () { input.focus(); }, 0);
            render();
        }

        function close() {
            if (wrap.hasAttribute('hidden')) return;
            wrap.setAttribute('hidden', '');
            document.body.classList.remove('cmd-open');
            if (lastFocus && lastFocus.focus) lastFocus.focus();
        }

        input.addEventListener('input', function () { active = 0; render(); });
        wrap.addEventListener('click', function (e) { if (e.target.hasAttribute('data-close')) close(); });
        input.addEventListener('keydown', function (e) {
            var items = [].slice.call(list.querySelectorAll('.cmd-item'));
            if (e.key === 'ArrowDown') { e.preventDefault(); active = (active + 1) % Math.max(items.length, 1); items.forEach(function (x, i) { x.classList.toggle('active', i === active); }); if (items[active]) items[active].scrollIntoView({ block: 'nearest' }); }
            else if (e.key === 'ArrowUp') { e.preventDefault(); active = (active - 1 + items.length) % Math.max(items.length, 1); items.forEach(function (x, i) { x.classList.toggle('active', i === active); }); if (items[active]) items[active].scrollIntoView({ block: 'nearest' }); }
            else if (e.key === 'Enter') { e.preventDefault(); if (items[active]) items[active].click(); }
            else if (e.key === 'Escape') { e.preventDefault(); close(); }
        });

        document.addEventListener('keydown', function (e) {
            // Ctrl/⌘ + K 随时打开命令面板；单独的 “/” 只在焦点不在输入框时作为快捷搜索
            if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); open(); return; }
            if (e.key !== '/' || !wrap.hasAttribute('hidden')) return;
            var el = document.activeElement;
            if (el && (/^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName) || el.isContentEditable)) return;
            e.preventDefault(); open();
        });

        var acct = document.querySelector('.app-account');
        if (acct && !acct.querySelector('.cmd-trigger')) {
            var btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'cmd-trigger icon-btn';
            btn.title = '搜索（Ctrl/⌘+K）';
            btn.setAttribute('aria-label', '打开命令面板');
            btn.innerHTML = '<i data-lucide="search"></i><span class="kbd">⌘K</span>';
            btn.addEventListener('click', open);
            acct.insertBefore(btn, acct.firstChild);
        }
        if (window.lucide) window.lucide.createIcons({ attrs: { 'stroke-width': 1.8 } });

        window.Senzhi = window.Senzhi || {};
        Senzhi.commandPalette = { open: open, close: close };
    }

    /**
     * 全站初始化入口，DOM 就绪后调用一次（见文件末尾）。
     * 先处理通用交互（lucide 图标、退出登录、移动端菜单、列表密度），
     * 再依次启动各个自动增强模块；这些模块内部都会自行判断“页面上有没有对应元素”，
     * 没有就直接返回，所以所有页面都可以安全地统一调用。
     * @returns {void}
     * 副作用：绑定大量事件监听、向页面插入若干全局节点、按 cookie 恢复紧凑密度
     */
    function init() {
        if (window.lucide) window.lucide.createIcons({ attrs: { 'stroke-width': 1.8 } });
        document.querySelectorAll('[data-logout]').forEach(function (button) {
            button.addEventListener('click', logout);
        });

        function setMenu(open) {
            document.body.classList.toggle('mobile-nav-open', open);
            document.querySelectorAll('.mobile-menu-btn').forEach(function (button) {
                button.setAttribute('aria-expanded', open ? 'true' : 'false');
                button.setAttribute('aria-label', open ? '关闭导航' : '打开导航');
            });
        }

        document.querySelectorAll('[data-menu-toggle]').forEach(function (button) {
            button.addEventListener('click', function () {
                setMenu(!document.body.classList.contains('mobile-nav-open'));
            });
        });
        document.querySelectorAll('.app-links a').forEach(function (link) {
            link.addEventListener('click', function () { setMenu(false); });
        });
        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') setMenu(false);
        });
        document.querySelectorAll('[data-density]').forEach(function (button) {
            button.addEventListener('click', function () {
                var compact = document.body.classList.toggle('density-compact');
                document.cookie = 'senzhi_density=' + (compact ? 'compact' : 'comfortable')
                    + ';path=' + (context || '/') + ';max-age=2592000;samesite=lax';
            });
        });
        if (/senzhi_density=compact/.test(document.cookie)) document.body.classList.add('density-compact');
        initActionFeedback();
        initPageTransitions();
        initBackToTop();
        initScrollReveal();
        initHeaderScroll();
        initScrollProgress();
        initCardSpotlight();
        initMobileNavActive();
        initNavigationState();
        initDisclosureMotion();
        initSegmentedControls();
        initListMotion();
        initModalMotion();
        initImageFade();
        initAmbient();
        initCountUp();
        initAutoSkeleton();
        initAutoEmpty();
        initCommandPalette();
    }

    // 对外导出的公共 API：页面里用 Senzhi.api() / Senzhi.toast() / Senzhi.esc() 等调用
    window.Senzhi = { ctx: context, esc: esc, toast: toast, form: form, api: api, dateText: dateText, pagination: pagination, logout: logout, skeleton: skeleton, clearSkeleton: clearSkeleton, countUp: countUp };
    // DOM 尚未解析完就等 DOMContentLoaded，否则（脚本位于 body 末尾时）立即初始化
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
    else init();
})();
