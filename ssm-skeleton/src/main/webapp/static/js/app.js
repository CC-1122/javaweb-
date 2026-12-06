(function () {
    'use strict';
    var context = window.APP_CONTEXT || '';
    var toastTimer;
    var pendingControl = null;
    var pendingControlTimer;

    function reducedMotion() {
        return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    }

    function setBusy(control, busy) {
        if (!control) return;
        if (busy) {
            if (control.getAttribute('data-sz-busy') === 'true') return;
            control.setAttribute('data-sz-busy', 'true');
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

    function rememberControl(control) {
        if (!control || control.disabled) return;
        pendingControl = control;
        clearTimeout(pendingControlTimer);
        pendingControlTimer = setTimeout(function () { pendingControl = null; }, 0);
    }

    function claimPendingControl() {
        var control = pendingControl;
        pendingControl = null;
        clearTimeout(pendingControlTimer);
        return control && document.contains(control) ? control : null;
    }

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
        var control = claimPendingControl();
        setBusy(control, true);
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
        }).then(function (data) {
            setBusy(control, false);
            return data;
        }, function (error) {
            setBusy(control, false);
            throw error;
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
        var control = claimPendingControl();
        setBusy(control, true);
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
        document.querySelectorAll('.mobile-bottom-nav a.active').forEach(function (link) {
            link.setAttribute('aria-current', 'page');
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
    }

    window.Senzhi = { ctx: context, esc: esc, toast: toast, form: form, api: api, dateText: dateText, pagination: pagination, logout: logout };
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
    else init();
})();
