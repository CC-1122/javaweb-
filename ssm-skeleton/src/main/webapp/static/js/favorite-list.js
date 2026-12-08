document.addEventListener('DOMContentLoaded', function () {
    var grid = document.getElementById('grid');
    var checkAll = document.getElementById('checkAll');
    var batchButton = document.getElementById('btnBatchDel');
    var countInfo = document.getElementById('countInfo');
    var selectedCount = document.getElementById('selectedCount');
    var context = window.APP_CONTEXT || '';
    var removing = false;

    function checks() {
        return Array.from(grid.querySelectorAll('.row-check'));
    }

    function updateSelection() {
        var inputs = checks();
        var count = inputs.filter(function (input) { return input.checked; }).length;
        selectedCount.textContent = count;
        checkAll.checked = inputs.length > 0 && count === inputs.length;
        checkAll.indeterminate = count > 0 && count < inputs.length;
        checkAll.disabled = removing || inputs.length === 0;
        batchButton.disabled = removing || count === 0;
        inputs.forEach(function (input) { input.disabled = removing; });
        grid.querySelectorAll('.btn-unfav').forEach(function (button) { button.disabled = removing; });
    }

    function imageUrl(path) {
        if (!path) return '';
        if (/^https?:\/\//i.test(path)) return path;
        if (/^(?:\/\/|[a-z][a-z\d+.-]*:)/i.test(path)) return '';
        return context + '/' + path.replace(/^\/+/, '');
    }

    function createCard(favorite) {
        var speciesId = Number(favorite.speciesId);
        var detailsUrl = favorite.cnName && context + '/page/species/detail?speciesId=' + speciesId;
        var card = document.createElement('article');
        card.className = 'sp-card';

        var selection = document.createElement('label');
        selection.className = 'card-check';
        var checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.className = 'row-check';
        checkbox.value = speciesId;
        checkbox.setAttribute('aria-label', '选择' + (favorite.cnName || '已不可查看的物种'));
        checkbox.addEventListener('change', updateSelection);
        selection.appendChild(checkbox);
        card.appendChild(selection);

        var cover = document.createElement(detailsUrl ? 'a' : 'div');
        cover.className = 'cover';
        if (detailsUrl) cover.href = detailsUrl;
        cover.textContent = '🌿';
        cover.setAttribute('aria-label', favorite.cnName || '物种档案不可查看');
        var url = imageUrl(favorite.imageUrl);
        if (url) {
            var image = document.createElement('img');
            image.src = url;
            image.alt = '';
            image.loading = 'lazy';
            image.addEventListener('error', function () { cover.textContent = '🌿'; });
            cover.textContent = '';
            cover.appendChild(image);
        }
        card.appendChild(cover);

        var info = document.createElement('div');
        info.className = 'info';
        var name = document.createElement('div');
        name.className = 'cn';
        name.textContent = favorite.cnName || '物种档案暂不可查看';
        info.appendChild(name);
        if (favorite.latinName) {
            var scientificName = document.createElement('div');
            scientificName.className = 'la';
            scientificName.textContent = favorite.latinName;
            info.appendChild(scientificName);
        }
        card.appendChild(info);

        var actions = document.createElement('div');
        actions.className = 'actions';
        if (detailsUrl) {
            var detail = document.createElement('a');
            detail.className = 'btn btn-detail';
            detail.href = detailsUrl;
            detail.textContent = '查看详情';
            actions.appendChild(detail);
        }
        var remove = document.createElement('button');
        remove.type = 'button';
        remove.className = 'btn btn-unfav';
        remove.textContent = '取消收藏';
        remove.addEventListener('click', function () {
            if (confirm('确定要取消收藏这个物种吗？')) removeFavorites([speciesId]);
        });
        actions.appendChild(remove);
        card.appendChild(actions);
        return card;
    }

    function showState(title, message, showCatalog) {
        var state = document.createElement('div');
        state.className = 'empty';
        var heading = document.createElement('h3');
        heading.textContent = title;
        state.appendChild(heading);
        if (message) {
            var detail = document.createElement('p');
            detail.textContent = message;
            state.appendChild(detail);
        }
        if (showCatalog) {
            var catalog = document.createElement('a');
            catalog.href = context + '/page/species/list';
            catalog.textContent = '浏览物种图鉴';
            state.appendChild(catalog);
        }
        grid.textContent = '';
        grid.appendChild(state);
    }

    function loadFavorites() {
        return Senzhi.api('/api/favorite/my').then(function (favorites) {
            favorites = favorites || [];
            countInfo.textContent = '共收藏 ' + favorites.length + ' 种物种';
            if (favorites.length) {
                grid.textContent = '';
                favorites.forEach(function (favorite) { grid.appendChild(createCard(favorite)); });
            } else {
                showState('暂无收藏', '在物种图鉴里收藏喜欢的物种吧。', true);
            }
        }).catch(function (error) {
            countInfo.textContent = '收藏加载失败';
            showState('加载失败', error.message, false);
        }).finally(updateSelection);
    }

    function removeFavorites(speciesIds) {
        if (removing) return;
        removing = true;
        updateSelection();
        Promise.all(speciesIds.map(function (speciesId) {
            return Senzhi.api('/api/favorite/' + speciesId, { method: 'DELETE' })
                .then(function () { return null; }, function (error) { return error; });
        })).then(function (results) {
            var failed = results.filter(function (error) { return error != null; });
            if (speciesIds.length === 1) {
                Senzhi.toast(failed.length ? failed[0].message : '已取消收藏', failed.length ? 'error' : 'success');
            } else {
                var succeeded = speciesIds.length - failed.length;
                Senzhi.toast('已取消收藏 ' + succeeded + ' 项，失败 ' + failed.length + ' 项', failed.length ? 'error' : 'success');
            }
            return loadFavorites();
        }).finally(function () {
            removing = false;
            updateSelection();
        });
    }

    checkAll.addEventListener('change', function () {
        checks().forEach(function (checkbox) { checkbox.checked = checkAll.checked; });
        updateSelection();
    });
    batchButton.addEventListener('click', function () {
        var ids = checks().filter(function (checkbox) { return checkbox.checked; })
            .map(function (checkbox) { return Number(checkbox.value); });
        if (ids.length && confirm('确认取消收藏选中的 ' + ids.length + ' 个物种？')) removeFavorites(ids);
    });
    loadFavorites();
});
