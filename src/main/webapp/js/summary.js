/* =====================================================================
   汇总中心 · 层层下钻（原生 fetch，无任何框架）
   ---------------------------------------------------------------------
   第一层  点项目 / 部门名  ->  /summary/roster   ->  400px 名单弹窗
   第二层  点名单里的姓名    ->  /summary/detail  ->  720px 明细弹窗
           明细弹窗 z-index 更高，叠在名单弹窗之上；关掉明细，名单还在。

   服务端只返回 HTML 片段，正文与姓名仍由 JSP 的 <c:out> 转义，
   前端只负责「塞进去 + 管开关」，不做任何数据拼接，也就没有 XSS 面。
   越权由 Servlet 判定：403 时前端读取纯文本原因，弹警告框，不做静默失败。

   依赖的 DOM（summary/index.jsp 里）：
     .pg-summary[data-api][data-from][data-to]
     #rosterOverlay > #rosterModal
     #detailOverlay > #detailModal
     #alertOverlay  > #alertMsg
   ===================================================================== */
(function () {
  'use strict';

  var root = document.querySelector('.pg-summary');
  if (!root) {
    return;
  }

  var API = root.getAttribute('data-api') || '/summary';
  var FROM = root.getAttribute('data-from') || '';
  var TO = root.getAttribute('data-to') || '';

  var rosterOverlay = document.getElementById('rosterOverlay');
  var rosterModal = document.getElementById('rosterModal');
  var detailOverlay = document.getElementById('detailOverlay');
  var detailModal = document.getElementById('detailModal');
  var alertOverlay = document.getElementById('alertOverlay');
  var alertMsg = document.getElementById('alertMsg');

  if (!rosterOverlay || !detailOverlay || !alertOverlay) {
    return;
  }

  /* 正在请求的明细：谁、哪一页签。切页签时复用，不重复解析 DOM */
  var currentUserId = null;
  var currentTab = 'daily';
  /* 请求序号：连点两个姓名时，只认最后一次的结果，避免旧响应盖住新弹窗 */
  var seq = 0;

  /* ---------------- 小工具 ---------------- */

  function closest(el, selector) {
    while (el && el.nodeType === 1) {
      if (el.matches ? el.matches(selector) : false) {
        return el;
      }
      el = el.parentNode;
    }
    return null;
  }

  function isOpen(overlay) {
    return overlay.classList.contains('is-open');
  }

  function openOverlay(overlay) {
    overlay.classList.add('is-open');
    overlay.setAttribute('aria-hidden', 'false');
    document.body.classList.add('wl-locked');
  }

  function closeOverlay(overlay) {
    overlay.classList.remove('is-open');
    overlay.setAttribute('aria-hidden', 'true');
    if (!isOpen(rosterOverlay) && !isOpen(detailOverlay) && !isOpen(alertOverlay)) {
      document.body.classList.remove('wl-locked');
    }
  }

  function skeleton(rows) {
    var html = '<div class="wl-loading">';
    for (var i = 0; i < (rows || 4); i++) {
      html += '<span class="wl-loading__row" style="--i:' + i + '"></span>';
    }
    return html + '</div>';
  }

  /** 统一 GET：把「状态码 / 是否整页 HTML / 是否被踢回登录页」摊平成对象。 */
  function get(url) {
    return fetch(url, {
      credentials: 'same-origin',
      headers: { 'X-Requested-With': 'fetch' }
    }).then(function (resp) {
      if (resp.redirected && /login\.jsp/.test(resp.url)) {
        return { ok: false, expired: true, status: 401, text: '' };
      }
      return resp.text().then(function (text) {
        var type = resp.headers.get('Content-Type') || '';
        return {
          ok: resp.ok,
          status: resp.status,
          text: text,
          html: type.indexOf('text/html') >= 0
        };
      });
    });
  }

  /** 失败提示：403 用服务端那句中文原因；其余给兜底文案，绝不静默。 */
  function warn(message) {
    if (alertMsg) {
      alertMsg.textContent = message;
    }
    openOverlay(alertOverlay);
  }

  function fail(res, fallback) {
    if (res.expired) {
      warn('登录状态已失效，请重新登录后再试');
      return;
    }
    if (res.status === 403) {
      warn(res.html ? '当前角色无权查看这条数据' : (res.text || '当前角色无权查看这条数据'));
      return;
    }
    if (res.status === 404) {
      warn(res.text || '这条数据不存在或已被删除');
      return;
    }
    if (res.status === 400) {
      warn(res.text || '请求参数不完整');
      return;
    }
    warn((res.text && !res.html) ? res.text : (fallback || '加载失败，请稍后重试'));
  }

  /* ---------------- 第一层：成员名单 ---------------- */

  function openRoster(kind, id) {
    seq++;
    var mine = seq;
    rosterModal.innerHTML = skeleton(5);
    openOverlay(rosterOverlay);

    get(API + '/roster?kind=' + encodeURIComponent(kind) + '&id=' + encodeURIComponent(id))
      .then(function (res) {
        if (mine !== seq) {
          return;
        }
        if (!res.ok) {
          closeOverlay(rosterOverlay);
          fail(res, '成员名单加载失败');
          return;
        }
        rosterModal.innerHTML = res.text;
      })
      .catch(function () {
        if (mine !== seq) {
          return;
        }
        closeOverlay(rosterOverlay);
        warn('网络异常，成员名单没有加载出来');
      });
  }

  /* ---------------- 第二层：填报明细 ---------------- */

  /** 明细渲染完再决定高度：内容装得下 80vh 就收起来，别留半屏空白。 */
  function fitDetail() {
    var body = detailModal.querySelector('.wx-body');
    if (!body) {
      return;
    }
    detailModal.classList.remove('is-compact');
    var last = body.lastElementChild;
    if (!last) {
      return;
    }
    var padBottom = parseFloat(window.getComputedStyle(body).paddingBottom) || 0;
    var need = last.offsetTop + last.offsetHeight + padBottom;
    if (need < body.clientHeight - 8) {
      detailModal.classList.add('is-compact');
    }
  }

  function loadDetail(fresh) {
    if (currentUserId === null) {
      return;
    }
    seq++;
    var mine = seq;
    if (fresh) {
      detailModal.innerHTML = skeleton(4);
    }

    var url = API + '/detail?userId=' + encodeURIComponent(currentUserId)
      + '&tab=' + encodeURIComponent(currentTab)
      + '&from=' + encodeURIComponent(FROM)
      + '&to=' + encodeURIComponent(TO);

    get(url)
      .then(function (res) {
        if (mine !== seq) {
          return;
        }
        if (!res.ok) {
          /* 刚打开的弹窗里没有任何内容，失败时先收掉，免得只剩一层空壳挡在后面 */
          if (fresh) {
            closeOverlay(detailOverlay);
          }
          fail(res, '填报明细加载失败');
          return;
        }
        detailModal.innerHTML = res.text;
        fitDetail();
      })
      .catch(function () {
        if (mine !== seq) {
          return;
        }
        if (fresh) {
          closeOverlay(detailOverlay);
        }
        warn('网络异常，填报明细没有加载出来');
      });
  }

  function openDetail(userId, tab) {
    currentUserId = userId;
    currentTab = tab || 'daily';
    openOverlay(detailOverlay);
    loadDetail(true);
  }

  /**
   * 跨周日报解锁：负责人对自己部门成员的旧日报放行一次。
   * 成功后整页刷新 —— 汇总的份数会少一份（那条退回草稿）、一次性令牌也会换新，
   * 留在原页面继续操作反而会拿到过期令牌。
   */
  function unlock(btn) {
    if (!window.confirm('解锁后这份日报会变回草稿，本人可重新编辑提交；本次放行记入审计。确定吗？')) {
      return;
    }
    var body = '_token=' + encodeURIComponent(btn.getAttribute('data-token') || '')
      + '&id=' + encodeURIComponent(btn.getAttribute('data-unlock'));
    btn.disabled = true;

    fetch(API + '/unlock', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: body,
      credentials: 'same-origin'
    }).then(function (res) {
      return res.text();
    }).then(function (code) {
      var known = {
        unlocked: 1, unlock_none: 1, unlock_draft: 1,
        unlock_week: 1, unlock_fail: 1, noperm: 1
      };
      var url = location.pathname + location.search;
      location.href = url + (url.indexOf('?') >= 0 ? '&' : '?')
        + 'msg=' + (known[code] ? code : 'expired');
    }).catch(function () {
      btn.disabled = false;
      warn('网络异常，解锁没有提交成功');
    });
  }

  /* ---------------- 事件：全部走委托，片段换掉也不用重绑 ---------------- */

  document.addEventListener('click', function (event) {
    var node;

    /* 1. 点项目 / 部门名 -> 名单 */
    node = closest(event.target, '[data-roster]');
    if (node) {
      event.preventDefault();
      openRoster(node.getAttribute('data-kind') || 'project', node.getAttribute('data-id'));
      return;
    }

    /* 2. 点姓名 -> 明细（名单里的、人维度表格里的都走这里） */
    node = closest(event.target, '[data-user]');
    if (node) {
      event.preventDefault();
      openDetail(node.getAttribute('data-user'), 'daily');
      return;
    }

    /* 2.5 明细里的「解锁修改」：跨周后的日报，负责人才放行 */
    node = closest(event.target, '[data-unlock]');
    if (node) {
      event.preventDefault();
      unlock(node);
      return;
    }

    /* 3. 明细里的日报 / 周报切换：只换列表，不关弹窗；失败时保留原来那一页 */
    node = closest(event.target, '[data-tab]');
    if (node && closest(node, '#detailModal')) {
      event.preventDefault();
      currentTab = node.getAttribute('data-tab') === 'weekly' ? 'weekly' : 'daily';
      loadDetail(false);
      return;
    }

    /* 4. 关闭：先关最上面那层 */
    node = closest(event.target, '[data-close]');
    if (node) {
      event.preventDefault();
      closeAll(node);
      return;
    }

    /* 5. 点遮罩空白处关闭（点弹窗内部不关） */
    if (event.target === rosterOverlay || event.target === detailOverlay
        || event.target === alertOverlay) {
      closeAll(event.target);
    }
  });

  /* 键盘：Enter / 空格当点击；Esc 关最上层 */
  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') {
      if (isOpen(alertOverlay)) {
        closeOverlay(alertOverlay);
      } else if (isOpen(detailOverlay)) {
        closeOverlay(detailOverlay);
      } else if (isOpen(rosterOverlay)) {
        closeRoster();
      }
      return;
    }
    if (event.key !== 'Enter' && event.key !== ' ') {
      return;
    }
    var node = closest(event.target, '[data-roster],[data-user],[data-tab]');
    if (node && (node.tagName === 'A' || node.getAttribute('role') === 'button')) {
      event.preventDefault();
      node.click();
    }
  });

  /** 关名单时把明细一并收掉：明细是从名单里点出来的，主人走了它不该留在屏幕上。 */
  function closeRoster() {
    closeOverlay(rosterOverlay);
    closeOverlay(detailOverlay);
  }

  /** 从哪个层里的按钮发起，就关哪一层；关名单连带关明细。 */
  function closeAll(node) {
    if (closest(node, '#alertOverlay')) {
      closeOverlay(alertOverlay);
      return;
    }
    if (closest(node, '#detailOverlay')) {
      closeOverlay(detailOverlay);
      return;
    }
    if (closest(node, '#rosterOverlay')) {
      closeRoster();
      return;
    }
    closeOverlay(alertOverlay);
    closeOverlay(detailOverlay);
    closeRoster();
  }
})();
