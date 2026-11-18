<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="我的看板"/>
<c:set var="activeMenu" value="mine"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<div class="pg-mine">
<div class="mine">

    <%-- ================= 问候区 ================= --%>
    <header class="mine__head">
        <div>
            <p class="mine__date"><c:out value="${dateText}"/></p>
            <h1 class="mine__greet"><c:out value="${greeting}"/>，<c:out value="${me.realName}"/></h1>
            <p class="mine__sub"><c:out value="${heroSub}"/></p>
        </div>
        <a class="el-button el-button--primary mine__cta" href="${ctx}/report/edit?date=${todayDate}">
            写今天的日报
        </a>
    </header>

    <%-- ================= 四个数：项目 / 截止 / 日报 / 周报 ================= --%>
    <section class="kpi-grid">
        <c:forEach var="k" items="${kpis}">
            <article class="kpi ${not empty k.tone ? 'is-'.concat(k.tone) : ''}">
                <p class="kpi__label"><c:out value="${k.label}"/></p>
                <p class="kpi__value"><c:out value="${k.value}"/><span class="kpi__unit"><c:out value="${k.unit}"/></span></p>
                <p class="kpi__hint"><c:out value="${k.hint}"/></p>
            </article>
        </c:forEach>
    </section>

    <%-- ================= 项目时间线：横向可拖拽 ================= --%>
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

    <%-- ================= 下半区：日报 / 周报 ================= --%>
    <div class="mine__grid">

        <div class="mine__col">
            <%-- 本周节奏 --%>
            <article class="card">
                <header class="card__head">
                    <div>
                        <h2>本周节奏</h2>
                        <p><c:out value="${weekSummary}"/></p>
                    </div>
                    <span class="mine__rate"><b>${weekRate}</b>%</span>
                </header>

                <div class="rhythm">
                    <c:forEach var="d" items="${weekDays}">
                        <a class="rhythm__day is-${d.state} ${d.today ? 'is-today' : ''}"
                           href="${ctx}/report/edit?date=${d.dateText}"
                           title="${d.dateText} · ${d.state}">
                            <span class="rhythm__label">${d.label}</span>
                            <i class="rhythm__dot"></i>
                        </a>
                    </c:forEach>
                </div>
            </article>

            <%-- 近 8 周提交柱 --%>
            <article class="card">
                <header class="card__head">
                    <div>
                        <h2>近 8 周日报</h2>
                        <p>柱高 = 已提交工作日 / 应提交工作日</p>
                    </div>
                </header>

                <div class="wkbars">
                    <c:forEach var="b" items="${weekBars}">
                        <div class="wkbars__item ${b.current ? 'is-current' : ''}" title="${b.label} 那周 · 交 ${b.submitted}/${b.workdays} 天">
                            <span class="wkbars__rate">${b.rate}%</span>
                            <div class="wkbars__track">
                                <i class="${b.full ? 'is-full' : ''}" style="height:${b.height}%"></i>
                            </div>
                            <span class="wkbars__label">${b.label}</span>
                        </div>
                    </c:forEach>
                </div>
            </article>
        </div>

        <div class="mine__col">
            <%-- 我的周报 --%>
            <article class="card">
                <header class="card__head">
                    <div>
                        <h2>我的周报</h2>
                        <p>最近 ${fn:length(recentWeeklies)} 期</p>
                    </div>
                    <a class="card__more" href="${ctx}/weekly/list">全部 <svg class="i" aria-hidden="true"><use href="#i-right"/></svg></a>
                </header>

                <c:choose>
                    <c:when test="${empty recentWeeklies}">
                        <p class="card__empty">还没有写过周报</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="wk">
                            <c:forEach var="w" items="${recentWeeklies}">
                                <li class="wk__item">
                                    <span class="wk__bar ${w.submitted ? 'is-done' : 'is-draft'}"></span>
                                    <div class="wk__body">
                                        <b><c:out value="${w.rangeLabel}"/></b>
                                        <p><c:out value="${empty w.summaryBrief ? '（正文还没写）' : w.summaryBrief}"/></p>
                                    </div>
                                    <span class="tag ${w.submitted ? 'tag-submitted' : 'tag-draft'}">${w.statusLabel}</span>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </article>

            <%-- 最近日报 --%>
            <article class="card">
                <header class="card__head">
                    <div>
                        <h2>最近日报</h2>
                        <p>最近 ${fn:length(recentReports)} 篇</p>
                    </div>
                    <a class="card__more" href="${ctx}/report/list">全部 <svg class="i" aria-hidden="true"><use href="#i-right"/></svg></a>
                </header>

                <c:choose>
                    <c:when test="${empty recentReports}">
                        <p class="card__empty">还没有写过日报</p>
                    </c:when>
                    <c:otherwise>
                        <ol class="tl">
                            <c:forEach var="r" items="${recentReports}">
                                <li class="tl__item">
                                    <span class="tl__dot ${r.submitted ? '' : 'is-draft'}"></span>
                                    <span class="tl__body">
                                        <b><c:out value="${r.doneBrief}"/></b>
                                        <small><c:out value="${r.metaText}"/></small>
                                    </span>
                                </li>
                            </c:forEach>
                        </ol>
                    </c:otherwise>
                </c:choose>
            </article>
        </div>
    </div>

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
</script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
