/*
 * 用户管理 - 批量导入弹窗
 * ---------------------------------------------------------------------------
 * 只用原生 API：<dialog>.showModal() 天然带焦点陷阱、Esc 关闭与 top-layer 层级，
 * 不需要手写遮罩层和 z-index；事件全部委托到 document，页面无刷新也不会丢监听。
 */
(function () {
  'use strict';

  var dialog = document.getElementById('batchDialog');
  if (!dialog || typeof dialog.showModal !== 'function') {
    return;
  }

  var form = dialog.querySelector('form');
  var rows = document.getElementById('batchRows');
  var counter = document.getElementById('batchCounter');

  /* 统计非空行：空行后端会跳过，这里也不计数，避免「已填入 7 行」对不上实际导入数 */
  function refreshCounter() {
    if (!rows || !counter) {
      return;
    }
    var lines = rows.value.split('\n');
    var used = 0;
    for (var i = 0; i < lines.length; i++) {
      if (lines[i].trim() !== '') {
        used++;
      }
    }
    counter.textContent = '已填入 ' + used + ' 行';
  }

  document.addEventListener('click', function (event) {
    var opener = event.target.closest('[data-batch-open]');
    if (opener) {
      event.preventDefault();
      if (!dialog.open) {
        dialog.showModal();
      }
      refreshCounter();
      if (rows) {
        rows.focus();
        rows.setSelectionRange(0, 0);
      }
      return;
    }

    if (event.target.closest('[data-batch-close]')) {
      event.preventDefault();
      dialog.close();
      return;
    }

    /* 点遮罩关闭：modal 弹窗里点击背景，事件目标就是 dialog 本身 */
    if (event.target === dialog) {
      dialog.close();
    }
  });

  if (rows) {
    rows.addEventListener('input', refreshCounter);
  }

  /* 提交后禁用按钮，防止手快连点；令牌一次性，重复提交也会被后端挡掉 */
  if (form) {
    form.addEventListener('submit', function () {
      var submit = form.querySelector('button[type="submit"]');
      if (submit) {
        submit.disabled = true;
        submit.textContent = '导入中…';
      }
    });
  }
})();
