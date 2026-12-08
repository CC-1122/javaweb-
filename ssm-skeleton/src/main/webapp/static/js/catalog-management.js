(function () {
    'use strict';

    var base = '/api/catalog-admin';
    var taxonForm = document.getElementById('taxonForm');
    var speciesForm = document.getElementById('speciesForm');
    var revisionForm = document.getElementById('revisionForm');
    var reviewList = document.getElementById('reviewList');
    var myRevisionList = document.getElementById('myRevisionList');
    var reviewStatus = document.getElementById('reviewStatus');
    var taxonRows = [];
    var speciesRows = [];
    var speciesFields = ['habitat', 'morphology', 'description', 'protection', 'source'];
    var taxonFields = ['cnName', 'latinName', 'rank', 'category', 'parentId', 'source', 'sortOrder'];
    var labels = { habitat: '生境', morphology: '形态特征', description: '简介', protection: '保护等级', source: '来源' };
    var ranks = { KINGDOM: '界', PHYLUM: '门', CLASS: '纲', ORDER: '目', FAMILY: '科', GENUS: '属', SPECIES: '种' };
    var statuses = { PENDING: '待审', APPROVED: '已通过', REJECTED: '已驳回' };

    function api(path, method, data) {
        var options = { method: method || 'GET' };
        if (data) {
            options.body = JSON.stringify(data);
            options.headers = { 'Content-Type': 'application/json;charset=UTF-8' };
        }
        return Senzhi.api(base + path, options);
    }

    function textNode(parent, tag, text) {
        var node = document.createElement(tag);
        node.textContent = text;
        parent.appendChild(node);
        return node;
    }

    function message(error) {
        Senzhi.toast(error.message || '操作失败', 'error');
    }

    function listOptions(select, rows, idKey, label, empty) {
        var selected = select.value;
        select.replaceChildren(new Option(empty, ''));
        rows.forEach(function (row) { select.add(new Option(label(row), row[idKey])); });
        if (Array.prototype.some.call(select.options, function (item) { return item.value === selected; })) {
            select.value = selected;
        }
    }

    function selectedRow(form, rows, key) {
        var id = Number(form.elements.entry.value);
        return rows.find(function (row) { return row[key] === id; });
    }

    function readFields(form, names) {
        var data = {};
        names.forEach(function (name) { data[name] = form.elements[name].value; });
        return data;
    }

    function fillFields(form, names, values) {
        names.forEach(function (name) {
            if (values[name] != null) form.elements[name].value = values[name];
        });
    }

    function showForm(form, names, row) {
        var selection = form.elements.entry.value;
        form.reset();
        form.elements.entry.value = selection;
        if (row) fillFields(form, names, row);
        form.elements.remove.disabled = !row;
    }

    function taxonLabel(row) {
        return row.cnName + '（' + (ranks[row.rank] || row.rank) + '，#' + row.taxonId + '）';
    }

    function speciesLabel(row) {
        return row.cnName + '（#' + row.speciesId + (row.latinName ? '，' + row.latinName : '') + '）';
    }

    function showExpertSpecies() {
        var row = selectedRow(revisionForm, speciesRows, 'speciesId');
        var current = document.getElementById('revisionCurrent');
        current.replaceChildren();
        if (!row) return;
        textNode(current, 'p', '当前档案版本 ' + row.catalogVersion);
        speciesFields.forEach(function (field) {
            if (row[field]) textNode(current, 'p', labels[field] + '：' + row[field]);
        });
    }

    function refreshCatalog() {
        var tasks = [api('/species').then(function (rows) {
            speciesRows = rows;
            if (speciesForm) {
                listOptions(speciesForm.elements.entry, rows, 'speciesId', speciesLabel, '新增档案');
            }
            if (revisionForm) {
                listOptions(revisionForm.elements.entry, rows, 'speciesId', speciesLabel, '请选择');
                showExpertSpecies();
            }
        })];
        if (taxonForm) tasks.push(api('/taxa').then(function (rows) {
            taxonRows = rows;
            listOptions(taxonForm.elements.entry, rows, 'taxonId', taxonLabel, '新增节点');
            listOptions(taxonForm.elements.parentId, rows, 'taxonId', taxonLabel, '无父分类（界）');
            listOptions(speciesForm.elements.taxonId, rows.filter(function (row) { return row.rank === 'SPECIES'; }),
                'taxonId', taxonLabel, '请选择');
        }));
        return Promise.all(tasks).then(function () {
            if (taxonForm) {
                showForm(taxonForm, taxonFields, selectedRow(taxonForm, taxonRows, 'taxonId'));
                showForm(speciesForm, speciesFields.concat(['taxonId']), selectedRow(speciesForm, speciesRows, 'speciesId'));
            }
            [taxonForm, speciesForm, revisionForm].forEach(function (form) {
                if (form) form.querySelector('button[type="submit"]').disabled = false;
            });
        });
    }

    function run(button, task, success) {
        button.disabled = true;
        Promise.resolve().then(task).then(success).catch(message).then(function () {
            if (button.isConnected) {
                button.disabled = button.name === 'remove' && !button.form.elements.entry.value;
            }
        });
    }

    function bindEditor(form, key, save, remove, rows, fields, resourceName) {
        if (!form) return;
        form.elements.entry.addEventListener('change', function () {
            showForm(form, fields, selectedRow(form, rows(), key));
        });
        form.addEventListener('submit', function (event) {
            event.preventDefault();
            var row = selectedRow(form, rows(), key);
            run(form.querySelector('button[type="submit"]'), function () { return save(row); }, function () {
                Senzhi.toast(resourceName + '已保存');
                return refreshCatalog();
            });
        });
        form.elements.remove.addEventListener('click', function () {
            var row = selectedRow(form, rows(), key);
            if (!row || !window.confirm('确认' + form.elements.remove.textContent + '？')) return;
            run(form.elements.remove, function () { return remove(row); }, function () {
                Senzhi.toast(resourceName + '已处理');
                form.elements.entry.value = '';
                return refreshCatalog();
            });
        });
    }

    bindEditor(taxonForm, 'taxonId', function (row) {
        var data = readFields(taxonForm, taxonFields);
        data.parentId = data.parentId ? Number(data.parentId) : null;
        data.sortOrder = Number(data.sortOrder);
        return api('/taxa' + (row ? '/' + row.taxonId : ''), row ? 'PUT' : 'POST', data);
    }, function (row) {
        return api('/taxa/' + row.taxonId, 'DELETE');
    }, function () { return taxonRows; }, taxonFields, '分类');

    bindEditor(speciesForm, 'speciesId', function (row) {
        var data = readFields(speciesForm, speciesFields);
        data.taxonId = Number(speciesForm.elements.taxonId.value);
        if (row) data.catalogVersion = row.catalogVersion;
        return api('/species' + (row ? '/' + row.speciesId : ''), row ? 'PUT' : 'POST', data);
    }, function (row) {
        return api('/species/' + row.speciesId + '?version=' + row.catalogVersion, 'DELETE');
    }, function () { return speciesRows; }, speciesFields.concat(['taxonId']), '档案');

    function drawRevisions(container, rows, canReview) {
        container.replaceChildren();
        if (!rows.length) textNode(container, 'p', '暂无修订建议');
        rows.forEach(function (row) {
            var entry = textNode(container, 'details', '');
            entry.className = 'revision-entry';
            textNode(entry, 'summary', '#' + row.revisionId + ' ' + (row.speciesName || '物种 #' + row.speciesId)
                + ' · ' + (statuses[row.status] || row.status));
            textNode(entry, 'p', '提交人 #' + row.proposerId + ' · 原档案版本 ' + row.baseVersion
                + ' · ' + Senzhi.dateText(row.submittedAt));
            var current = speciesRows.find(function (species) { return species.speciesId === row.speciesId; });
            speciesFields.forEach(function (field) {
                if (!row[field]) return;
                if (current && canReview && row.status === 'PENDING') {
                    textNode(entry, 'p', '当前' + labels[field] + '：' + (current[field] || '未记录'));
                }
                textNode(entry, 'p', '建议' + labels[field] + '：' + row[field]);
            });
            if (row.reviewerId) {
                textNode(entry, 'p', '审核人 #' + row.reviewerId + ' · ' + Senzhi.dateText(row.decidedAt));
                if (row.decisionNote) textNode(entry, 'p', '审核意见：' + row.decisionNote);
            }
            if (canReview && row.status === 'PENDING') addReviewActions(entry, row);
        });
    }

    function addReviewActions(entry, row) {
        var note = textNode(entry, 'textarea', '');
        note.className = 'form-control';
        note.maxLength = 500;
        note.rows = 2;
        note.placeholder = '审核意见（驳回必填）';
        note.setAttribute('aria-label', '审核意见');
        var actions = textNode(entry, 'div', '');
        actions.className = 'actions';
        [true, false].forEach(function (approve) {
            var button = textNode(actions, 'button', approve ? '通过并发布' : '驳回');
            button.type = 'button';
            button.className = approve ? 'btn-app' : 'btn-app secondary';
            button.addEventListener('click', function () {
                if (!approve && !note.value.trim()) {
                    note.focus();
                    Senzhi.toast('请填写驳回理由', 'error');
                    return;
                }
                run(button, function () {
                    return Senzhi.api(base + '/revisions/' + row.revisionId + '/review', {
                        method: 'POST', data: { approve: approve, note: note.value }
                    });
                }, function () {
                    Senzhi.toast(approve ? '修订已发布' : '修订已驳回');
                    return refreshCatalog().then(refreshRevisions);
                });
            });
        });
    }

    function refreshRevisions() {
        if (reviewList) api('/revisions?status=' + encodeURIComponent(reviewStatus.value)).then(function (rows) {
            drawRevisions(reviewList, rows, true);
        }).catch(function (error) { reviewList.textContent = error.message; });
        if (myRevisionList) api('/revisions/mine').then(function (rows) {
            drawRevisions(myRevisionList, rows, false);
        }).catch(function (error) { myRevisionList.textContent = error.message; });
    }

    if (reviewStatus) reviewStatus.addEventListener('change', refreshRevisions);
    if (revisionForm) {
        revisionForm.elements.entry.addEventListener('change', showExpertSpecies);
        revisionForm.addEventListener('submit', function (event) {
            event.preventDefault();
            var row = selectedRow(revisionForm, speciesRows, 'speciesId');
            if (!row) return;
            var data = readFields(revisionForm, speciesFields);
            data.speciesId = row.speciesId;
            data.baseVersion = row.catalogVersion;
            run(revisionForm.querySelector('button[type="submit"]'), function () {
                return api('/revisions', 'POST', data);
            }, function () {
                revisionForm.reset();
                showExpertSpecies();
                refreshRevisions();
                Senzhi.toast('修订建议已提交');
            });
        });
    }

    refreshCatalog().then(refreshRevisions).catch(message);
}());
