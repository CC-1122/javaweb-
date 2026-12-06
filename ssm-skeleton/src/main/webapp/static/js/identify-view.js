/* 识别提交页与历史详情共用的结果说明。 */
window.IdentifyView = {
    appendResult: function (parent, task, result) {
        var note = document.createElement('p');
        if (task.subType === 'INDIVIDUAL') {
            note.textContent = '个体编号：' + (result.individualId || '旧记录未保存编号');
        } else if (task.subType === 'DRONE_COUNT') {
            var annotation = {};
            try { annotation = JSON.parse(result.annotJson || '{}') || {}; } catch (ignore) { /* 旧数据 */ }
            note.textContent = '目标数量：' + (annotation.count != null ? annotation.count : result.individualId || '未知');
            (annotation.boxes || []).forEach(function (box, index) {
                var line = document.createElement('div');
                line.textContent = '框 ' + (index + 1) + '（相对坐标 x, y, 宽, 高）：'
                    + [box.x, box.y, box.width, box.height].join(', ');
                note.appendChild(line);
            });
        } else if (task.mediaType === 'AUDIO') {
            note.textContent = '辨识说明：根据声音演示样例返回候选动物和模拟分值。';
        }
        if (note.textContent) parent.appendChild(note);
        if (result.observationId) {
            var observation = document.createElement('p');
            observation.textContent = '关联观察 #' + result.observationId;
            parent.appendChild(observation);
        }
    },
    questionButton: function (resultId, ctx) {
        var button = document.createElement('button');
        button.type = 'button'; button.className = 'btn-app secondary'; button.textContent = '携附件向专家提问';
        button.onclick = function () {
            var background = window.prompt('补充给受理专家的观察背景');
            if (background === null) return;
            button.disabled = true;
            Senzhi.api('/api/identify/result/' + resultId + '/question', {method:'POST', data:{background:background}})
                .then(function (id) { location.href = ctx + '/page/expert/question/detail?questionId=' + id; })
                .catch(function (error) { button.disabled = false; Senzhi.toast(error.message, 'error'); });
        };
        return button;
    }
};
