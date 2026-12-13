/**
 * identify-view.js —— 识别页（上传/识别）与历史详情页共用的“模型输出”渲染工具。
 * 对外暴露 window.IdentifyView，两个方法都只负责往传入的父节点里追加 DOM：
 *   - appendMedia(parent, task)：渲染任务上传的原始附件（图片或音频播放器）
 *   - appendResult(parent, task, result)：按任务子类型渲染识别结论（个体匹配、声纹信息、无人机计数框）
 * 依赖：Senzhi.ctx（项目上下文路径，来自 app.js），用于拼附件和参考照片的地址。
 * 使用方：识别相关 JSP 页面的内联脚本。
 */
/* 识别页和历史详情共用的模型输出。 */
window.IdentifyView = {
    /**
     * 渲染任务的原始附件：图片直接展示，音频用 <audio> 播放器。
     * @param {Element} parent 结果要追加到的父节点
     * @param {Object} task 识别任务对象，用到 fileId（附件 id）和 subType（任务子类型）
     * @returns {void}
     * 副作用：向 parent 追加 img/audio 节点；图片或音频加载失败时用一行文字替换掉该节点
     */
    appendMedia: function (parent, task) {
        // 没有附件就什么都不渲染；无人机计数任务的原图在 appendResult 的检测框里展示，这里跳过避免重复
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
    /**
     * 按任务子类型渲染识别结果。
     * INDIVIDUAL：个体识别，显示匹配结论，若有参考照片则一并展示；
     * 带 annotation.audio：声纹识别，显示格式/时长/大小/采样率/声道；
     * DRONE_COUNT：无人机计数，显示目标数量、在原图上叠加矩形框，并可展开坐标明细。
     * @param {Element} parent 结果要追加到的父节点
     * @param {Object} task 识别任务对象，用到 subType、fileId
     * @param {Object} result 识别结果对象，用到 annotJson（结构化附加信息，JSON 串）、
     *                        individualId、source（SHA-256/MOCK 等来源）、speciesId
     * @returns {void}
     * 副作用：向 parent 追加 DOM；原图或参考照片加载失败时显示提示文字；
     *          完全没有内容时不追加任何节点
     */
    appendResult: function (parent, task, result) {
        var note = document.createElement('div');
        var annotation = {};
        // 附加信息都存在 annotJson 里，历史数据可能不是合法 JSON，解析失败就当作空对象继续渲染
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
            var label = result.source === 'MOCK' ? '模拟计数：' : '检测到 ';
            total.textContent = count == null ? '目标数量未知' : label + count + ' 个目标';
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
        }
        // 通用说明文字；声纹结果已经识别出物种时不再重复显示，避免和上方信息打架
        if (annotation.message && !(annotation.audio && result.speciesId)) {
            var explanation = document.createElement('p');
            explanation.textContent = annotation.message;
            note.appendChild(explanation);
        }
        if (note.textContent) parent.appendChild(note);
    }
};
