/* 识别页和历史详情共用的模型输出。 */
window.IdentifyView = {
    appendMedia: function (parent, task) {
        if (!task.fileId || task.subType === 'DRONE_COUNT') return;
        var audio = task.mediaType === 'AUDIO';
        var media = document.createElement(audio ? 'audio' : 'img');
        media.src = Senzhi.ctx + '/api/file/' + task.fileId + '/content';
        media.controls = true;
        media.alt = '原始识别附件';
        media.style.cssText = 'max-width:100%;max-height:320px;display:block;margin:10px auto';
        media.onerror = function () { media.replaceWith('原始附件暂时无法读取'); };
        parent.appendChild(media);
    },
    appendResult: function (parent, task, result) {
        var note = document.createElement('div');
        var annotation = {};
        try { annotation = JSON.parse(result.annotJson || '{}') || {}; } catch (ignore) { /* 旧数据 */ }
        if (task.subType === 'INDIVIDUAL') {
            var heading = document.createElement('strong');
            heading.textContent = !result.individualId ? '未匹配到个体' :
                result.source === 'SHA-256' ? '原图匹配' : result.source === 'MOCK' ? '模拟结果' : '疑似同一个体';
            if (result.individualId) heading.textContent += ' · 样本编号 ' + result.individualId;
            note.appendChild(heading);
            if (annotation.reference && /^ANIMAL\/[^/]+\/[^/]+$/.test(annotation.reference)) {
                var figure = document.createElement('figure');
                var reference = document.createElement('img');
                reference.alt = '匹配的参考照片';
                reference.style.cssText = 'display:block;max-width:100%;max-height:260px;margin:10px auto';
                reference.onerror = function () { figure.replaceWith('参考照片暂时无法加载'); };
                reference.src = Senzhi.ctx + '/media/reference-library/' +
                    annotation.reference.split('/').map(encodeURIComponent).join('/');
                var caption = document.createElement('figcaption');
                caption.textContent = '参考照片 · ' + annotation.reference.split('/').pop();
                figure.append(reference, caption);
                note.appendChild(figure);
            }
        } else if (annotation.audio) {
            var info = annotation.audio;
            note.textContent = [info.format, info.duration + ' 秒', Math.ceil(info.bytes / 1024) + ' KB',
                info.sampleRate + ' Hz', info.channels + ' 声道'].join(' · ');


        } else if (task.subType === 'DRONE_COUNT') {
            var count = annotation.count != null ? annotation.count : result.individualId;
            var total = document.createElement('h3');
            total.textContent = count == null ? '目标数量未知' : '检测到 ' + count + ' 个目标';
            note.appendChild(total);

            var boxes = Array.isArray(annotation.boxes) ? annotation.boxes : [];
            var overlay = document.createElement('div');
            overlay.className = 'identify-detections';
            var image = document.createElement('img');
            image.alt = '本次计数的原始影像';
            overlay.appendChild(image);
            note.appendChild(overlay);
            image.onload = function () {
                boxes.forEach(function (box, i) {
                    var mark = document.createElement('span');
                    mark.style.left = (100 * box.x) + '%';
                    mark.style.top = (100 * box.y) + '%';
                    mark.style.width = (100 * box.width) + '%';
                    mark.style.height = (100 * box.height) + '%';
                    var number = document.createElement('b');
                    number.textContent = i + 1;
                    mark.appendChild(number);
                    overlay.appendChild(mark);
                });
            };
            image.onerror = function () {
                overlay.textContent = '原图加载失败，可刷新后重试。';
            };
            image.src = Senzhi.ctx + '/api/file/' + task.fileId + '/content';
            if (boxes.length) {
                var details = document.createElement('details');
                var summary = document.createElement('summary');
                summary.textContent = '查看矩形框坐标（' + boxes.length + '）';
                details.appendChild(summary);
                var legend = document.createElement('p');
                legend.textContent = '以原图左上角为起点，依次为横坐标、纵坐标、宽度、高度（占图像宽高的百分比）。';
                details.appendChild(legend);
                var list = document.createElement('ol');
                boxes.forEach(function (box) {
                    var li = document.createElement('li');
                    li.textContent = [box.x, box.y, box.width, box.height].map(function (value) {
                        return (value * 100).toFixed(2) + '%';
                    }).join('，');
                    list.appendChild(li);
                });
                details.appendChild(list);
                note.appendChild(details);
            }
        } else if (task.mediaType === 'AUDIO' && result.source === 'MOCK') {
            note.textContent = '辨识说明：根据声音演示样例返回候选动物和模拟分值。';
        }
        if (annotation.message && !(annotation.audio && result.speciesId)) {
            var explanation = document.createElement('p');
            explanation.textContent = annotation.message;
            note.appendChild(explanation);
        }
        if (note.textContent) parent.appendChild(note);
    }
};
