(function () {
    'use strict';
    var context = window.APP_CONTEXT || '';
    var toastTimer;

    function esc(value) {
        return String(value == null ? '' : value)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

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

    function form(data) {
        var params = new URLSearchParams();
        Object.keys(data || {}).forEach(function (key) {
            if (data[key] !== undefined && data[key] !== null) params.append(key, data[key]);
        });
        return params.toString();
    }

    function api(url, options) {
        var opts = options || {};
        opts.headers = opts.headers || {};
        opts.headers['X-Requested-With'] = 'XMLHttpRequest';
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
            if (result.code === 401) {
                toast('登录已过期，请重新登录', 'error');
                setTimeout(function () {
                    location.href = context + '/page/login?returnUrl=' + encodeURIComponent(location.pathname + location.search);
                }, 700);
                throw new Error(result.msg || '请先登录');
            }
            if (result.code !== 0) throw new Error(result.msg || '操作失败');
            return result.data;
        });
    }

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

    function logout() {
        fetch(context + '/api/auth/logout', { method: 'POST', headers: { 'X-Requested-With': 'XMLHttpRequest' } })
            .then(function () { location.replace(context + '/page/login'); })
            .catch(function () { location.replace(context + '/page/login'); });
    }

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
    }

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
        initBackToTop();
        initScrollReveal();
        initHeaderScroll();
        initScrollProgress();
        initCardSpotlight();
        initMobileNavActive();
        initImageFade();
    }

    window.Senzhi = { ctx: context, esc: esc, toast: toast, form: form, api: api, dateText: dateText, pagination: pagination, logout: logout };
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
    else init();
})();
