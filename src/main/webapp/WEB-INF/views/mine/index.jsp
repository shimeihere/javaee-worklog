<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="我的看板"/>
<c:set var="activeMenu" value="mine"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<div class="pg-mine">
<div class="mine">

    <%-- ================= 一行页头：不占版面，只交代今天是什么日子 ================= --%>
    <header class="mine__bar">
        <h1>我的看板</h1>
        <span class="mine__bar-date"><c:out value="${dateText}"/></span>
        <a class="mine__bar-cta" href="${ctx}/report/edit?date=${todayDate}">
            写今天的日报<svg class="i" aria-hidden="true"><use href="#i-right"/></svg>
        </a>
    </header>

    <%-- ================= 模块一：项目时间线（横向可拖拽） ================= --%>
    <section class="card mtl">
        <header class="mtl__head">
            <div>
                <h2>我的项目时间线</h2>
                <p>
                    <c:choose>
                        <c:when test="${empty nodes}">
                            还没有进行中的项目
                        </c:when>
                        <c:otherwise>
                            轴上是「今天」，往右是还没到期，往左是已经超期<span class="mtl__drag-tip"> · 按住左右拖动</span>
                        </c:otherwise>
                    </c:choose>
                </p>
            </div>
            <c:if test="${not empty nodes}">
                <div class="mtl__nav">
                    <button class="mtl__arrow" type="button" data-mtl-prev aria-label="向前看">
                        <svg class="i" aria-hidden="true"><use href="#i-left"/></svg>
                    </button>
                    <button class="mtl__arrow" type="button" data-mtl-next aria-label="向后看">
                        <svg class="i" aria-hidden="true"><use href="#i-right"/></svg>
                    </button>
                </div>
            </c:if>
        </header>

        <c:choose>
            <c:when test="${empty nodes}">
                <div class="mtl__empty">
                    <p>你还没有参与任何项目。</p>
                    <p class="mtl__empty-sub">项目由管理员在「项目管理」里创建并分配成员，分配后这里会长出时间线。</p>
                </div>
            </c:when>
            <c:otherwise>
                <%-- 只有一个项目时没有"下排卡片"，整条轴压低，避免底下空出一大片 --%>
                <div class="mtl__rail ${fn:length(nodes) == 1 ? 'is-single' : ''}"
                     id="mtlRail" tabindex="0" aria-label="项目时间线，可左右拖动">
                    <div class="mtl__inner" style="width:${axisWidth}px">

                        <%-- 轴线：从左端一直铺到右端 --%>
                        <span class="mtl__axis" aria-hidden="true"></span>

                        <%-- 今天：位置固定在左端留白处，超期项目在它左边 --%>
                        <span class="mtl-today" style="left:${todayX}px" aria-hidden="true">
                            <span class="mtl-today__dot"></span>
                            <span class="mtl-today__label">今天</span>
                        </span>

                        <c:forEach var="n" items="${nodes}">
                            <%-- 节点：圆环 + 日期 --%>
                            <span class="mtl-node mtl-node--${n.lane == 0 ? 'up' : 'down'} ${empty n.tone ? '' : 'is-'.concat(n.tone)}"
                                  style="left:${n.x}px" aria-hidden="true">
                                <span class="mtl-node__dot"></span>
                                <span class="mtl-node__mark"><c:out value="${n.markText}"/></span>
                            </span>

                            <%-- 卡片：奇数个在上、偶数个在下，错开就不会互相压住 --%>
                            <article class="mtl-card mtl-card--${n.lane == 0 ? 'up' : 'down'} ${empty n.tone ? '' : 'is-'.concat(n.tone)}"
                                     style="left:${n.left}px">
                                <header class="mtl-card__head">
                                    <%-- 卡片宽 268px，长项目名会截断，title 里给全名 --%>
                                    <h3 title="${fn:escapeXml(n.project.projectName)}"><c:out value="${n.project.projectName}"/></h3>
                                    <span class="pill ${n.project.overdue ? 'is-late' : ''}">
                                        <c:out value="${n.project.remainText}"/>
                                    </span>
                                </header>

                                <div class="mtl-card__track" aria-hidden="true">
                                    <c:choose>
                                        <c:when test="${n.project.timeProgress >= 0}">
                                            <i style="width:${n.project.timeProgress}%"></i>
                                        </c:when>
                                        <c:otherwise>
                                            <i class="is-unknown"></i>
                                        </c:otherwise>
                                    </c:choose>
                                </div>

                                <p class="mtl-card__dates">
                                    <c:choose>
                                        <c:when test="${n.project.timeProgress >= 0}">
                                            立项 <c:out value="${n.project.startText}"/> → 计划 <c:out value="${n.project.endText}"/>
                                            · 已用 ${n.project.timeProgress}%
                                        </c:when>
                                        <c:otherwise>
                                            立项 <c:out value="${n.project.startText}"/> · 未设计划完成日
                                        </c:otherwise>
                                    </c:choose>
                                </p>

                                <c:if test="${not empty n.project.description}">
                                    <p class="mtl-card__desc"><c:out value="${n.project.description}"/></p>
                                </c:if>

                                <p class="mtl-card__foot">
                                    负责人 <c:out value="${empty n.project.leaderName ? '—' : n.project.leaderName}"/>
                                    · ${n.project.memberCount} 人参与
                                </p>
                            </article>
                        </c:forEach>

                    </div>
                </div>

                <p class="mtl__hint">
                    <span>→</span> 按住拖动 (Drag)
                </p>
            </c:otherwise>
        </c:choose>
    </section>

    <%-- ================= 模块二：我的日报 / 周报（记录、查询、展开、改草稿都在这一块） =================
         这一块接手了原「日报记录」页的全部职责 —— 一个页面同时完成三件事：
           查  —— 头顶三个筛选胶囊（状态 / 时间 / 项目），GET 提交：刷新、收藏、从工作台跳进来都成立；
           看  —— 一行一期，点开就地展开正文，不跳页不弹窗；
           改  —— 展开后底部给「继续填写 / 删除 / 撤回」，草稿不用再翻另一个页面。
         行的信息层级按「什么时候 → 写了什么 → 结论如何」排：
           左侧日期是锚点（目光起点），中间正文摘要吃掉剩余宽度（最重要，给最多空间），
           右侧依次是工时、项目、状态，用色块收尾 —— 因为「草稿还是已提交」决定这一行要不要处理。
         筛选放在标签页右侧、列表上方：先筛后看的顺序和阅读动线一致，不用先滚过一屏再回头改条件。
    =============================================================================================== --%>
    <section class="card rp" id="records">
        <header class="rp__head">
            <div class="rp__tabs" role="tablist" aria-label="切换日报与周报">
                <button type="button" class="rp__tab ${tabWeekly ? '' : 'is-on'}" role="tab"
                        aria-selected="${tabWeekly ? 'false' : 'true'}" data-rp-tab="daily">
                    我的日报<em>${fn:length(reports)}</em>
                </button>
                <button type="button" class="rp__tab ${tabWeekly ? 'is-on' : ''}" role="tab"
                        aria-selected="${tabWeekly ? 'true' : 'false'}" data-rp-tab="weekly">
                    我的周报<em>${fn:length(weeklies)}</em>
                </button>
            </div>

            <div class="rp__tools">
                <form class="rp__filters" method="get" action="${ctx}/mine" id="rpFilters">
                    <%-- 切页签不重发请求，但筛完要回到同一个页签，所以把当前页签一起带上 --%>
                    <input type="hidden" name="tab" id="rpTabField"
                           value="${tabWeekly ? 'weekly' : 'daily'}">

                    <label class="fpill">
                        <span class="fpill__label">状态</span>
                        <select class="fpill__select" name="st" onchange="this.form.submit()">
                            <option value="" ${empty st ? 'selected' : ''}>全部</option>
                            <option value="draft" ${st == 'draft' ? 'selected' : ''}>草稿</option>
                            <option value="done" ${st == 'done' ? 'selected' : ''}>已提交</option>
                        </select>
                        <svg class="i fpill__chev" aria-hidden="true"><use href="#i-down"/></svg>
                    </label>

                    <label class="fpill">
                        <span class="fpill__label">时间</span>
                        <select class="fpill__select" name="range" onchange="this.form.submit()">
                            <option value="all" ${range == 'all' ? 'selected' : ''}>全部</option>
                            <option value="30" ${range == '30' ? 'selected' : ''}>近 30 天</option>
                            <option value="90" ${range == '90' ? 'selected' : ''}>近 90 天</option>
                        </select>
                        <svg class="i fpill__chev" aria-hidden="true"><use href="#i-down"/></svg>
                    </label>

                    <label class="fpill">
                        <span class="fpill__label">项目</span>
                        <select class="fpill__select fpill__select--wide" name="pid" onchange="this.form.submit()">
                            <option value="" ${empty pid ? 'selected' : ''}>全部</option>
                            <c:forEach var="p" items="${projectOptions}">
                                <option value="${p.id}" ${pid == p.id ? 'selected' : ''}><c:out value="${p.label}"/></option>
                            </c:forEach>
                        </select>
                        <svg class="i fpill__chev" aria-hidden="true"><use href="#i-down"/></svg>
                    </label>

                    <c:if test="${filtered}">
                        <a class="rp__reset" href="${ctx}/mine?tab=${tabWeekly ? 'weekly' : 'daily'}#records">重置</a>
                    </c:if>

                    <%-- 上面三个下拉靠 onchange 提交；禁用 JS 时给一个真按钮兜底，筛选功能不至于整块失效 --%>
                    <noscript><button class="el-button el-button--small" type="submit">筛选</button></noscript>
                </form>

                <span class="rp__sep" aria-hidden="true"></span>

                <%-- 日历只是这一块数据的另一种看法（哪几天漏了），不是第二个入口 --%>
                <a class="rp__cal" href="${ctx}/report/calendar">
                    <svg class="i" aria-hidden="true"><use href="#i-calendar"/></svg>日历
                </a>
            </div>
        </header>

        <%-- ---------- 日报 ---------- --%>
        <div class="rp__panel" data-rp-panel="daily" role="tabpanel" ${tabWeekly ? 'hidden' : ''}>
            <c:choose>
                <c:when test="${empty reports}">
                    <p class="rp__empty">
                        <c:choose>
                            <c:when test="${filtered}">
                                这个筛选下没有日报，<c:if test="${not empty pid}">（选中的项目可能已归档，只在历史记录里保留）</c:if><a class="rp__empty-link" href="${ctx}/mine?tab=daily#records">清除筛选</a>
                            </c:when>
                            <c:otherwise>还没有写过日报。点右上角「写今天的日报」开始。</c:otherwise>
                        </c:choose>
                    </p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="r" items="${reports}">
                        <details class="rp__item">
                            <summary class="rp__row">
                                <span class="rp__date">
                                    <span class="rp__dot ${r.submitted ? '' : 'is-draft'}"></span>
                                    <c:out value="${r.dateText}"/>
                                    <em><c:out value="${r.weekday}"/></em>
                                </span>
                                <span class="rp__title"><c:out value="${r.doneBrief}"/></span>
                                <span class="rp__num">${r.hoursText}<em>h</em></span>
                                <span class="rp__proj" title="${fn:escapeXml(r.projectName)}">
                                    <c:choose>
                                        <c:when test="${empty r.projectName}"><span class="rp__proj-none">未关联项目</span></c:when>
                                        <c:otherwise><c:out value="${r.projectName}"/></c:otherwise>
                                    </c:choose>
                                </span>
                                <span class="tag ${r.submitted ? 'tag-submitted' : 'tag-draft'}">${r.statusLabel}</span>
                                <svg class="i rp__chev" aria-hidden="true"><use href="#i-down"/></svg>
                            </summary>

                            <div class="rp__body">
                                <div class="rp__field">
                                    <h4>今日完成</h4>
                                    <p><c:out value="${empty r.contentDone ? '（没写）' : r.contentDone}"/></p>
                                </div>
                                <div class="rp__field">
                                    <h4>明日计划</h4>
                                    <p><c:out value="${empty r.contentPlan ? '（没写）' : r.contentPlan}"/></p>
                                </div>
                                <p class="rp__foot">
                                    <c:out value="${r.dateLabel}"/>
                                    <c:if test="${not empty r.projectName}"> · <c:out value="${r.projectName}"/></c:if>
                                    · ${r.hoursText} 小时
                                </p>

                                <div class="rp__acts">
                                    <c:choose>
                                        <c:when test="${r.submitted}">
                                            <a class="rp__act" href="${ctx}/report/edit?id=${r.id}">查看</a>
                                            <c:choose>
                                                <c:when test="${r.withdrawable}">
                                                    <form class="rp__act-form" action="${ctx}/report/save" method="post"
                                                          onsubmit="return confirm('撤回后状态变回草稿，确定吗？')">
                                                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                                        <input type="hidden" name="action" value="withdraw">
                                                        <input type="hidden" name="id" value="${r.id}">
                                                        <input type="hidden" name="back" value="mine">
                                                        <button class="rp__act is-quiet" type="submit">撤回重填</button>
                                                    </form>
                                                </c:when>
                                                <c:otherwise>
                                                    <%-- 跨周：上周的数据已进汇总与催报名单，不能再自己撤回 --%>
                                                    <button class="rp__act is-quiet" type="button" disabled
                                                            title="只能撤回本周（${weekStart} ~ ${weekEnd}）的日报，跨周修改请联系负责人解锁">撤回重填</button>
                                                </c:otherwise>
                                            </c:choose>
                                        </c:when>
                                        <c:otherwise>
                                            <a class="rp__act is-primary" href="${ctx}/report/edit?id=${r.id}">继续填写</a>
                                            <form class="rp__act-form" action="${ctx}/report/save" method="post"
                                                  onsubmit="return confirm('删除这份草稿？删除后无法恢复。')">
                                                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="id" value="${r.id}">
                                                <input type="hidden" name="back" value="mine">
                                                <button class="rp__act is-quiet" type="submit">删除草稿</button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                        </details>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>

        <%-- ---------- 周报 ---------- --%>
        <div class="rp__panel" data-rp-panel="weekly" role="tabpanel" ${tabWeekly ? '' : 'hidden'}>
            <c:choose>
                <c:when test="${empty weeklies}">
                    <p class="rp__empty">
                        <c:choose>
                            <c:when test="${filtered}">
                                这个筛选下没有周报，<a class="rp__empty-link" href="${ctx}/mine?tab=weekly#records">清除筛选</a>
                            </c:when>
                            <c:otherwise>还没有写过周报。周报每周一开放填写。</c:otherwise>
                        </c:choose>
                    </p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="w" items="${weeklies}">
                        <details class="rp__item">
                            <summary class="rp__row">
                                <%-- 周报没有工时，日期列直接放整段区间：比"起"更省一次心算 --%>
                                <span class="rp__date">
                                    <span class="rp__dot ${w.submitted ? '' : 'is-draft'}"></span>
                                    ${fn:substring(w.startDate, 5, 10)}<em>~</em>${fn:substring(w.endDate, 5, 10)}
                                </span>
                                <span class="rp__title"><c:out value="${empty w.summaryBrief ? '（正文还没写）' : w.summaryBrief}"/></span>
                                <span class="rp__proj" title="${fn:escapeXml(w.projectName)}">
                                    <c:choose>
                                        <c:when test="${empty w.projectName}"><span class="rp__proj-none">未关联项目</span></c:when>
                                        <c:otherwise><c:out value="${w.projectName}"/></c:otherwise>
                                    </c:choose>
                                </span>
                                <span class="tag ${w.submitted ? 'tag-submitted' : 'tag-draft'}">${w.statusLabel}</span>
                                <svg class="i rp__chev" aria-hidden="true"><use href="#i-down"/></svg>
                            </summary>

                            <div class="rp__body">
                                <div class="rp__field">
                                    <h4>本周完成</h4>
                                    <p><c:out value="${empty w.summary ? '（没写）' : w.summary}"/></p>
                                </div>
                                <div class="rp__field">
                                    <h4>下周计划</h4>
                                    <p><c:out value="${empty w.plan ? '（没写）' : w.plan}"/></p>
                                </div>
                                <p class="rp__foot">
                                    <c:out value="${w.rangeLabel}"/>
                                    <c:if test="${not empty w.projectName}"> · <c:out value="${w.projectName}"/></c:if>
                                </p>

                                <div class="rp__acts">
                                    <c:choose>
                                        <c:when test="${w.submitted}">
                                            <a class="rp__act" href="${ctx}/weekly/edit?id=${w.id}">查看</a>
                                            <c:choose>
                                                <c:when test="${w.withdrawable}">
                                                    <form class="rp__act-form" action="${ctx}/weekly/save" method="post"
                                                          onsubmit="return confirm('撤回后状态变回草稿，确定吗？')">
                                                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                                        <input type="hidden" name="action" value="withdraw">
                                                        <input type="hidden" name="id" value="${w.id}">
                                                        <input type="hidden" name="back" value="mine">
                                                        <button class="rp__act is-quiet" type="submit">撤回重填</button>
                                                    </form>
                                                </c:when>
                                                <c:otherwise>
                                                    <%-- 更早的周报已经进汇总与下钻明细，不能自己撤回 --%>
                                                    <button class="rp__act is-quiet" type="button" disabled
                                                            title="只能撤回本周和上周的周报，更早的已归档只读">撤回重填</button>
                                                </c:otherwise>
                                            </c:choose>
                                        </c:when>
                                        <c:otherwise>
                                            <a class="rp__act is-primary" href="${ctx}/weekly/edit?id=${w.id}">继续填写</a>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                        </details>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${not empty reports or not empty weeklies}">
            <footer class="rp__legend">
                <span>点一行展开正文</span>
                <div class="rp__legend-right">
                    <c:if test="${truncated}">
                        <span class="rp__legend-warn">记录较多，只列出最近一部分，用「时间」缩小范围更准</span>
                    </c:if>
                    <%-- 份数放在这里而不是筛选下拉里：下拉分不清日报和周报，
                         切到周报页签会变成"（5 份）"配一条记录。这里按两个口径分开数 --%>
                    <span class="rp__legend-total">${filtered ? '筛选后' : '共'}
                        <b>${fn:length(reports)}</b> 份日报 · <b>${fn:length(weeklies)}</b> 份周报</span>
                </div>
            </footer>
        </c:if>
    </section>

</div>
</div>

<script>
    /* 时间线拖拽：原生 Pointer Events，不引任何库。
       按下时记录起点，移动时反向改 scrollLeft —— 手感就是"抓住纸带拖"。
       拖过 4px 才算拖动，避免手抖吞掉卡片的点击。 */
    (function () {
        var rail = document.getElementById('mtlRail');
        if (!rail) {
            return;
        }

        var down = false;
        var startX = 0;
        var startScroll = 0;
        var moved = 0;

        rail.addEventListener('pointerdown', function (e) {
            if (e.button !== 0) {
                return;
            }
            down = true;
            moved = 0;
            startX = e.clientX;
            startScroll = rail.scrollLeft;
            rail.classList.add('is-dragging');
        });

        rail.addEventListener('pointermove', function (e) {
            if (!down) {
                return;
            }
            var dx = e.clientX - startX;
            moved += Math.abs(dx);
            rail.scrollLeft = startScroll - dx;
        });

        function end() {
            down = false;
            rail.classList.remove('is-dragging');
        }

        rail.addEventListener('pointerup', end);
        rail.addEventListener('pointercancel', end);
        rail.addEventListener('pointerleave', function () {
            if (down) {
                end();
            }
        });

        /* 拖动结束后浏览器仍会派发一次 click，这里拦掉，防止误触发卡片内的链接 */
        rail.addEventListener('click', function (e) {
            if (moved > 4) {
                e.preventDefault();
                e.stopPropagation();
            }
        }, true);

        var step = 420;
        var prev = document.querySelector('[data-mtl-prev]');
        var next = document.querySelector('[data-mtl-next]');
        if (prev) {
            prev.addEventListener('click', function () {
                rail.scrollBy({ left: -step, behavior: 'smooth' });
            });
        }
        if (next) {
            next.addEventListener('click', function () {
                rail.scrollBy({ left: step, behavior: 'smooth' });
            });
        }

        /* 键盘也能用：有焦点时左右方向键平移，验收时可以不摸鼠标 */
        rail.addEventListener('keydown', function (e) {
            if (e.key === 'ArrowLeft') {
                rail.scrollBy({ left: -step, behavior: 'smooth' });
            } else if (e.key === 'ArrowRight') {
                rail.scrollBy({ left: step, behavior: 'smooth' });
            }
        });

        /* 项目少到一屏放得下时，箭头和拖拽提示都没有意义，一并藏掉 */
        function syncScrollable() {
            var holder = rail.closest('.mtl');
            if (holder) {
                holder.classList.toggle('is-static', rail.scrollWidth - rail.clientWidth <= 8);
            }
        }
        syncScrollable();
        window.addEventListener('resize', syncScrollable);

        /* 超期项目多、今天被推到很右边时，初始视口先对准今天；
           否则从左端开始，让第一张卡片完整可见 */
        var today = rail.querySelector('.mtl-today');
        if (today) {
            var tx = parseInt(today.style.left, 10) || 0;
            if (tx > 420) {
                rail.scrollLeft = tx - 200;
            }
        }
    })();

    /* 日报 / 周报切换：只隐藏另一块面板，不发起任何请求。
       顺手把页签写进地址栏和表单隐藏域 —— 刷新、筛选后还停在同一页签，
       否则每次查完条件都被弹回「我的日报」，周报要再点一次。 */
    (function () {
        var tabs = document.querySelectorAll('[data-rp-tab]');
        var panels = document.querySelectorAll('[data-rp-panel]');
        var field = document.getElementById('rpTabField');

        Array.prototype.forEach.call(tabs, function (tab) {
            tab.addEventListener('click', function () {
                var key = tab.getAttribute('data-rp-tab');
                Array.prototype.forEach.call(tabs, function (t) {
                    var on = t === tab;
                    t.classList.toggle('is-on', on);
                    t.setAttribute('aria-selected', on ? 'true' : 'false');
                });
                Array.prototype.forEach.call(panels, function (p) {
                    p.hidden = p.getAttribute('data-rp-panel') !== key;
                });
                if (field) {
                    field.value = key;
                }
                if (window.history && window.history.replaceState) {
                    /* 用 URL 对象改，别手拼字符串：手拼会把当前筛选条件（st/range/pid）一起冲掉 */
                    var url = new URL(window.location.href);
                    url.searchParams.set('tab', key);
                    url.hash = 'records';
                    window.history.replaceState(null, '', url);
                }
            });
        });
    })();

    /* 原生 select 会按"最长的那个选项"撑宽，只显示「全部」时右边空出一大截。
       这里按当前选中项的文字量一次宽度，胶囊的宽度就跟着内容走，三个胶囊才不会一个胖两个瘦。 */
    (function () {
        var probe = document.createElement('span');
        probe.style.cssText = 'position:absolute;left:-9999px;top:-9999px;white-space:nowrap;';
        document.body.appendChild(probe);

        Array.prototype.forEach.call(document.querySelectorAll('.fpill__select'), function (sel) {
            function fit() {
                if (sel.selectedIndex < 0) {
                    return;
                }
                var cs = window.getComputedStyle(sel);
                probe.style.font = cs.font;
                probe.style.letterSpacing = cs.letterSpacing;
                probe.textContent = sel.options[sel.selectedIndex].text;
                /* 宽度是 border-box：文字宽 + 左右内边距 + 2px 余量，少算内边距就会把「全部」裁成「全..」 */
                sel.style.width = Math.ceil(probe.offsetWidth
                        + parseFloat(cs.paddingLeft) + parseFloat(cs.paddingRight) + 2) + 'px';
            }
            fit();
            sel.addEventListener('change', fit);
        });
    })();

    /* 带着筛选条件落在这一页时，把记录区滚进视口：
       筛选胶囊在列表上方，但页面上还有一条项目时间线，不滚就会"点了没反应"（其实刷新了） */
    (function () {
        if (!/[?&](st|range|pid|tab)=/.test(location.search)) {
            return;
        }
        var box = document.getElementById('records');
        if (!box) {
            return;
        }
        window.addEventListener('load', function () {
            box.scrollIntoView({ block: 'start' });
        });
    })();
</script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
