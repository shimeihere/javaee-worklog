/* =====================================================================
   周览 Worklog · 全局交互脚本
   ---------------------------------------------------------------------
   只做原生 DOM 操作，不依赖任何框架：
     1. 侧边栏折叠（宽度 232 <-> 76，状态存 localStorage，刷新后保持）
     2. 顶栏下拉（用户菜单 / 消息面板）
     3. 弹窗开关（遮罩点击、Esc、关闭按钮）
     4. 折叠面板、字数统计、轻提示自动消失
   ===================================================================== */
(function () {
  'use strict';

  var COLLAPSE_KEY = 'worklog_sidebar_collapsed';

  /* ---------------- 侧边栏折叠 ---------------- */
  function initSidebar() {
    var sidebar = document.querySelector('.sidebar');
    var toggle = document.getElementById('sidebarToggle');
    if (!sidebar || !toggle) {
      return;
    }

    var brandWord = document.getElementById('brandWord');
    var brandW = document.getElementById('brandW');
    var version = document.getElementById('sideVersion');
    var tips = document.querySelectorAll('.nav-item[data-tip]');
    var labels = document.querySelectorAll('.nav-item__label');
    var tip = document.createElement('div');
    tip.className = 'wl-tooltip';
    document.body.appendChild(tip);

    var collapsed = false;
    try {
      collapsed = window.localStorage.getItem(COLLAPSE_KEY) === '1';
    } catch (e) {
      collapsed = false;
    }

    /* 折叠时：品牌文字淡出、方块淡入；版本号隐去；悬浮提示改由 body 下的 tooltip 承担 */
    function apply(value) {
      if (value) {
        sidebar.classList.add('is-collapsed');
        document.body.classList.add('sidebar-collapsed');
        if (brandWord) { brandWord.classList.add('is-hidden'); }
        if (brandW) { brandW.classList.remove('is-hidden'); }
        if (version) { version.classList.add('is-hidden'); }
      } else {
        sidebar.classList.remove('is-collapsed');
        document.body.classList.remove('sidebar-collapsed');
        if (brandWord) { brandWord.classList.remove('is-hidden'); }
        if (brandW) { brandW.classList.add('is-hidden'); }
        if (version) { version.classList.remove('is-hidden'); }
        tip.classList.remove('is-open');
      }
      /* 菜单文字：折叠时整体淡出并收成 0 宽，只剩图标；展开时复原 */
      for (var j = 0; j < labels.length; j++) {
        if (value) {
          labels[j].classList.add('is-hidden');
        } else {
          labels[j].classList.remove('is-hidden');
        }
      }
      toggle.setAttribute('aria-label', value ? '展开侧边栏' : '收起侧边栏');
      toggle.setAttribute('title', value ? '展开侧边栏' : '收起侧边栏');
    }

    apply(collapsed);

    toggle.addEventListener('click', function () {
      collapsed = !collapsed;
      apply(collapsed);
      try {
        window.localStorage.setItem(COLLAPSE_KEY, collapsed ? '1' : '0');
      } catch (e) {
        /* 隐私模式下写不进去就算了，不影响交互 */
      }
    });

    for (var i = 0; i < tips.length; i++) {
      (function (item) {
        item.addEventListener('mouseenter', function () {
          if (!sidebar.classList.contains('is-collapsed')) {
            return;
          }
          var rect = item.getBoundingClientRect();
          tip.textContent = item.getAttribute('data-tip');
          tip.style.left = (rect.right + 14) + 'px';
          tip.style.top = (rect.top + rect.height / 2) + 'px';
          tip.style.transform = 'translateY(-50%)';
          tip.classList.add('is-open');
        });
        item.addEventListener('mouseleave', function () {
          tip.classList.remove('is-open');
        });
      })(tips[i]);
    }
  }

  /* ---------------- 下拉浮层 ---------------- */
  function closeAllPops(except) {
    var pops = document.querySelectorAll('.pop.is-open');
    for (var i = 0; i < pops.length; i++) {
      if (pops[i] !== except) {
        pops[i].classList.remove('is-open');
      }
    }
  }

  function initPops() {
    var triggers = document.querySelectorAll('[data-pop]');
    for (var i = 0; i < triggers.length; i++) {
      (function (trigger) {
        trigger.addEventListener('click', function (event) {
          event.stopPropagation();
          var host = trigger.closest('.pop-host');
          var pop = host ? host.querySelector('.pop') : null;
          if (!pop) {
            return;
          }
          var willOpen = !pop.classList.contains('is-open');
          closeAllPops(pop);
          if (willOpen) {
            pop.classList.add('is-open');
          } else {
            pop.classList.remove('is-open');
          }
        });
      })(triggers[i]);
    }

    document.addEventListener('click', function () {
      closeAllPops(null);
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') {
        closeAllPops(null);
        closeTopDialog();
      }
    });
  }

  /* ---------------- 弹窗 ---------------- */
  function openDialog(id) {
    var overlay = document.getElementById(id);
    if (!overlay) {
      return;
    }
    overlay.classList.add('is-open');
    document.body.style.overflow = 'hidden';
    var focusable = overlay.querySelector('input, select, textarea, button');
    if (focusable) {
      window.setTimeout(function () { focusable.focus(); }, 60);
    }
  }

  function closeDialog(overlay) {
    if (!overlay) {
      return;
    }
    overlay.classList.remove('is-open');
    if (!document.querySelector('.el-overlay.is-open')) {
      document.body.style.overflow = '';
    }
  }

  function closeTopDialog() {
    var open = document.querySelectorAll('.el-overlay.is-open');
    if (open.length) {
      closeDialog(open[open.length - 1]);
    }
  }

  function initDialogs() {
    var openers = document.querySelectorAll('[data-open]');
    for (var i = 0; i < openers.length; i++) {
      (function (btn) {
        btn.addEventListener('click', function (event) {
          event.preventDefault();
          openDialog(btn.getAttribute('data-open'));
        });
      })(openers[i]);
    }

    var overlays = document.querySelectorAll('.el-overlay');
    for (var j = 0; j < overlays.length; j++) {
      (function (overlay) {
        overlay.addEventListener('click', function (event) {
          if (event.target === overlay) {
            closeDialog(overlay);
          }
        });
      })(overlays[j]);
    }

    var closers = document.querySelectorAll('[data-close]');
    for (var k = 0; k < closers.length; k++) {
      (function (btn) {
        btn.addEventListener('click', function (event) {
          event.preventDefault();
          closeDialog(btn.closest('.el-overlay'));
        });
      })(closers[k]);
    }

    /* 带初始展示标记的弹窗（后端校验失败后回显表单） */
    var auto = document.querySelectorAll('.el-overlay[data-auto-open="1"]');
    for (var m = 0; m < auto.length; m++) {
      auto[m].classList.add('is-open');
      document.body.style.overflow = 'hidden';
    }
  }

  /* ---------------- 折叠面板 ---------------- */
  function initCollapse() {
    var headers = document.querySelectorAll('.el-collapse-item__header');
    for (var i = 0; i < headers.length; i++) {
      (function (header) {
        header.addEventListener('click', function () {
          var item = header.closest('.el-collapse-item');
          if (item) {
            item.classList.toggle('is-open');
          }
        });
      })(headers[i]);
    }
  }

  /* ---------------- 字数统计 ---------------- */
  function initCounters() {
    var areas = document.querySelectorAll('textarea[data-count]');
    for (var i = 0; i < areas.length; i++) {
      (function (area) {
        var target = document.getElementById(area.getAttribute('data-count'));
        if (!target) {
          return;
        }
        var max = area.getAttribute('maxlength') || '';
        function sync() {
          target.textContent = area.value.length + (max ? ' / ' + max : '');
        }
        area.addEventListener('input', sync);
        sync();
      })(areas[i]);
    }
  }

  /* ---------------- 轻提示 ---------------- */
  function initToasts() {
    var toasts = document.querySelectorAll('.wl-toast');
    for (var i = 0; i < toasts.length; i++) {
      (function (toast) {
        window.setTimeout(function () { toast.classList.add('is-open'); }, 40);
        window.setTimeout(function () { toast.classList.remove('is-open'); }, 3200);
      })(toasts[i]);
    }
  }

  /* ---------------- 防重复点击 ----------------
     注意：这里不能把按钮设成 disabled。
     禁用发生在 submit 之后、表单数据序列化之前，被禁用的按钮不算「成功控件」，
     它的 name/value 会被浏览器直接丢掉 —— 日报的两个按钮靠 name="action"
     区分「保存草稿」和「提交」，一旦被丢掉，服务端读不到 action 就退回 save，
     于是「点提交 → 变成了存草稿」。改成加一个 class 用 CSS 挡住点击，
     按钮仍然是 enabled 的，值照常提交。 */
  function initForms() {
    var forms = document.querySelectorAll('form[data-once]');
    for (var i = 0; i < forms.length; i++) {
      (function (form) {
        form.addEventListener('submit', function () {
          form.classList.add('is-submitting');
        });
      })(forms[i]);
    }
  }

  function boot() {
    initSidebar();
    initPops();
    initDialogs();
    initCollapse();
    initCounters();
    initToasts();
    initForms();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();
