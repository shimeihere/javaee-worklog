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

    <%-- ================= 模块二：我的日报 / 周报（就地展开，不跳页不弹窗） ================= --%>
    <section class="card rp">
        <header class="rp__head">
            <div class="rp__tabs" role="tablist" aria-label="切换日报与周报">
                <button type="button" class="rp__tab is-on" role="tab" aria-selected="true"
                        data-rp-tab="daily">
                    我的日报<em>${fn:length(reports)}</em>
                </button>
                <button type="button" class="rp__tab" role="tab" aria-selected="false"
                        data-rp-tab="weekly">
                    我的周报<em>${fn:length(weeklies)}</em>
                </button>
            </div>
            <p class="rp__hint">点一行展开正文</p>
        </header>

        <%-- 日报 --%>
        <div class="rp__panel" data-rp-panel="daily" role="tabpanel">
            <c:choose>
                <c:when test="${empty reports}">
                    <p class="rp__empty">还没有写过日报。点右上角「写今天的日报」开始。</p>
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
                                <span class="rp__main">
                                    <b class="rp__title"><c:out value="${r.doneBrief}"/></b>
                                    <span class="rp__meta">
                                        <c:out value="${r.statusLabel}"/>
                                        · ${r.hoursText}h<c:if test="${not empty r.projectName}"> · <c:out value="${r.projectName}"/></c:if>
                                    </span>
                                </span>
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
                            </div>
                        </details>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>

        <%-- 周报 --%>
        <div class="rp__panel" data-rp-panel="weekly" role="tabpanel" hidden>
            <c:choose>
                <c:when test="${empty weeklies}">
                    <p class="rp__empty">还没有写过周报。周报每周一开放填写。</p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="w" items="${weeklies}">
                        <details class="rp__item">
                            <summary class="rp__row">
                                <span class="rp__date">
                                    <span class="rp__dot ${w.submitted ? '' : 'is-draft'}"></span>
                                    <%-- 日期列只放周一那天，完整区间挪到下方 meta，免得把列撑爆 --%>
                                    ${fn:substring(w.startDate, 5, 10)}<em>起</em>
                                </span>
                                <span class="rp__main">
                                    <b class="rp__title"><c:out value="${empty w.summaryBrief ? '（正文还没写）' : w.summaryBrief}"/></b>
                                    <span class="rp__meta">
                                        <c:out value="${w.rangeLabel}"/>
                                        · <c:out value="${w.statusLabel}"/><c:if test="${not empty w.projectName}"> · <c:out value="${w.projectName}"/></c:if>
                                    </span>
                                </span>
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
                            </div>
                        </details>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>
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

    /* 日报 / 周报切换：只隐藏另一块面板，不发起任何请求 */
    (function () {
        var tabs = document.querySelectorAll('[data-rp-tab]');
        var panels = document.querySelectorAll('[data-rp-panel]');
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
            });
        });
    })();
</script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
