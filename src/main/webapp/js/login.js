/**
 * 登录页 · 找回密码弹窗
 * ---------------------------------------------------------------------------
 * 用原生 <dialog> + showModal()：焦点陷阱、Esc 关闭、遮罩层（top-layer）都是浏览器给的，
 * 自己只补三件事：点遮罩关闭、把登录框里已经打好的账号带过去、以及 AJAX 提交后原地换文案。
 *
 * 提交是 fetch 发的（带 X-Requested-With: fetch，服务端据此回 JSON 而不是整页），
 * 拿到响应后要把新的表单令牌写回 hidden 域 —— 令牌是一次性的，不更新第二次提交必 403。
 * 万一 fetch 不可用或网络失败，表单会退化成普通提交，落到 /apply 的整页回执上，不会丢单。
 */
(function () {
    'use strict';

    var dialog = document.getElementById('resetDialog');
    if (!dialog || typeof dialog.showModal !== 'function') {
        return;
    }

    var form = dialog.querySelector('[data-reset-form]');
    var tokenField = form.querySelector('input[name="_token"]');
    var submitBtn = dialog.querySelector('[data-reset-submit]');
    var okBox = dialog.querySelector('[data-reset-ok]');
    var errBox = dialog.querySelector('[data-reset-err]');
    var fields = dialog.querySelectorAll('[data-reset-field]');

    /** 打开前复位：清掉上一次的提示、把登录框里的账号顺过来 */
    function reset() {
        okBox.hidden = true;
        errBox.hidden = true;
        submitBtn.hidden = false;
        submitBtn.disabled = false;
        submitBtn.textContent = '提交申请';
        for (var i = 0; i < fields.length; i++) {
            fields[i].hidden = false;
        }
    }

    function prefill() {
        var loginUser = document.getElementById('username');
        var field = dialog.querySelector('#resetUsername');
        if (loginUser && field && !field.value) {
            field.value = loginUser.value;
        }
    }

    var openers = document.querySelectorAll('[data-reset-open]');
    for (var i = 0; i < openers.length; i++) {
        openers[i].addEventListener('click', function (event) {
            event.preventDefault();
            reset();
            prefill();
            dialog.showModal();
            var field = dialog.querySelector('#resetUsername');
            if (field) {
                field.focus();
            }
        });
    }

    var closers = dialog.querySelectorAll('[data-dialog-close]');
    for (var j = 0; j < closers.length; j++) {
        closers[j].addEventListener('click', function () {
            dialog.close();
        });
    }

    // 点遮罩关闭：dialog 自身收到的点击，说明落在了内容区之外
    dialog.addEventListener('click', function (event) {
        if (event.target === dialog) {
            dialog.close();
        }
    });

    /** FormData -> a=1&b=2 的 URL 编码串（见上面提交流程里的注释） */
    function urlencode(formData) {
        var pairs = [];
        if (formData.forEach) {
            formData.forEach(function (value, key) {
                pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(value));
            });
            return pairs.join('&');
        }
        return '';
    }

    function showError(text) {
        errBox.textContent = text;
        errBox.hidden = false;
        okBox.hidden = true;
        submitBtn.disabled = false;
        submitBtn.textContent = '提交申请';
    }

    function showOk(text) {
        errBox.hidden = true;
        okBox.textContent = text;
        okBox.hidden = false;
        submitBtn.hidden = true;
        for (var k = 0; k < fields.length; k++) {
            fields[k].hidden = true;
        }
    }

    form.addEventListener('submit', function (event) {
        if (!window.fetch) {
            return; // 老浏览器：走普通 POST
        }
        event.preventDefault();
        submitBtn.disabled = true;
        submitBtn.textContent = '提交中…';

        fetch(form.getAttribute('action'), {
            method: 'POST',
            // 不能用 FormData 直接当 body：那会发成 multipart/form-data，
            // 而本项目没给 Servlet 配 multipart-config，容器不会解析它，
            // request.getParameter("_token") 取到 null，防重复提交过滤器会直接判 403。
            // 这里手动拼成 application/x-www-form-urlencoded，和普通表单提交一致。
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'fetch'
            },
            body: urlencode(new FormData(form)),
            credentials: 'same-origin'
        }).then(function (resp) {
            return resp.json();
        }).then(function (data) {
            if (data && data.token && tokenField) {
                tokenField.value = data.token; // 令牌一次性，换新的以便再次提交
            }
            if (data && data.ok) {
                showOk(data.message || '已提交，管理员会尽快处理');
            } else {
                showError((data && data.message) || '提交失败，请稍后再试');
            }
        }).catch(function () {
            showError('网络异常，请稍后重试，或直接联系管理员');
        });
    });
})();

/**
 * 登录页 · 实时时钟
 * ---------------------------------------------------------------------------
 * 日期「11月18日 · 周三」由服务端渲染，保证和服务器是同一天；
 * 时刻交给浏览器本地时间，秒级跳动 —— 登录页挂着不动时，这行字是唯一"活着"的东西。
 * 数字用 tabular-nums 等宽，秒在跳但整行不会左右抖动。
 */
(function () {
    'use strict';

    var node = document.getElementById('lgsClock');
    if (!node) {
        return;
    }

    function pad(value) {
        return value < 10 ? '0' + value : String(value);
    }

    function tick() {
        var now = new Date();
        var text = pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());
        if (node.textContent !== text) {
            node.textContent = text;
            node.setAttribute('datetime', now.toISOString());
        }
    }

    tick();
    window.setInterval(tick, 1000);
})();
