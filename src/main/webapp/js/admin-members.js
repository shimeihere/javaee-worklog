/**
 * 管理员花名册弹窗（部门 / 项目 -> 有哪些人）
 * ---------------------------------------------------------------------------
 * 用原生 <dialog>：showModal() 自带焦点陷阱、Esc 关闭与 top-layer，
 * 不需要手写遮罩和 z-index。事件统一委托到 document，页面不刷新也不会丢监听。
 *
 * 后端返回的是服务端渲染的 HTML 片段（姓名已经过 c:out 转义），
 * 这里只做 innerHTML 搬运，不拼任何用户数据。
 */
(function () {
  'use strict';

  var dialog = document.getElementById('membersDialog');
  if (!dialog || typeof dialog.showModal !== 'function') {
    return;
  }

  var slot = dialog.querySelector('[data-slot]');
  var url = dialog.getAttribute('data-url') || '';
  var loading = false;

  function show(html) {
    if (slot) {
      slot.innerHTML = html;
    }
  }

  function errorBox(message) {
    show('<div class="wl-dialog__head"><div class="wl-dialog__titles">' +
      '<h2>打不开</h2><p>请求没有成功</p></div></div>' +
      '<div class="wl-dialog__body"><p class="roster__empty" data-err></p></div>' +
      '<div class="wl-dialog__foot"><span class="wl-dialog__hint">可以刷新页面后重试</span>' +
      '<div class="wl-dialog__actions"><button class="btn btn-ghost" type="button" data-members-close>关闭</button></div></div>');
    var node = slot && slot.querySelector('[data-err]');
    if (node) {
      node.textContent = message;
    }
  }

  function load(kind, id) {
    if (loading) {
      return;
    }
    loading = true;
    show('<div class="wl-dialog__body"><p class="roster__empty">加载中…</p></div>');
    if (!dialog.open) {
      dialog.showModal();
    }

    fetch(url + '?kind=' + encodeURIComponent(kind) + '&id=' + encodeURIComponent(id), {
      headers: { 'X-Requested-With': 'XMLHttpRequest' },
      credentials: 'same-origin'
    }).then(function (res) {
      if (!res.ok) {
        return res.text().then(function (text) {
          throw new Error(text || ('HTTP ' + res.status));
        });
      }
      return res.text();
    }).then(function (html) {
      show(html);
    }).catch(function (err) {
      errorBox(err && err.message ? err.message : '网络异常，请重试');
    }).then(function () {
      loading = false;
    });
  }

  document.addEventListener('click', function (event) {
    var opener = event.target.closest('[data-members]');
    if (opener) {
      event.preventDefault();
      load(opener.getAttribute('data-kind') || 'dept', opener.getAttribute('data-id') || '');
      return;
    }
    if (event.target.closest('[data-members-close]')) {
      event.preventDefault();
      dialog.close();
    }
  });

  // 键盘可达：链接式触发器用 Enter / 空格也能打开
  document.addEventListener('keydown', function (event) {
    if (event.key !== 'Enter' && event.key !== ' ') {
      return;
    }
    var opener = event.target.closest('[data-members]');
    if (!opener) {
      return;
    }
    event.preventDefault();
    load(opener.getAttribute('data-kind') || 'dept', opener.getAttribute('data-id') || '');
  });
})();
