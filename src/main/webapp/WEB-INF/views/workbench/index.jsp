<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="工作台"/>
<c:set var="activeMenu" value="workbench"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<div class="pg-workbench">
<div class="workbench">

    <!-- ================= 问候区 ================= -->
    <section class="wb-head">
        <div class="wb-head__main">
            <p class="wb-date"><c:out value="${dateText}"/></p>
            <h1 class="wb-greet"><c:out value="${greeting}"/>，<c:out value="${me.realName}"/></h1>
            <p class="wb-sub"><c:out value="${heroSub}"/></p>
        </div>

        <c:choose>
            <c:when test="${me.admin}">
                <div class="wb-stats">
                    <div class="wb-stat"><span>总人数</span><b>${totalUsers}</b></div>
                    <div class="wb-stat"><span>今日活跃</span><b>${todayActive}</b></div>
                    <div class="wb-stat"><span>部门</span><b>${deptCount}</b></div>
                    <div class="wb-stat"><span>项目</span><b>${projectCount}</b></div>
                </div>
            </c:when>
            <c:when test="${me.filler}">
                <c:choose>
                    <c:when test="${todayStatus == 1}">
                        <a class="el-button el-button--primary wb-cta"
                           href="${ctx}/report/edit?date=${todayDate}">查看今日日报</a>
                    </c:when>
                    <c:otherwise>
                        <a class="el-button el-button--primary wb-cta"
                           href="${ctx}/report/edit?date=${todayDate}">去写日报</a>
                    </c:otherwise>
                </c:choose>
            </c:when>
        </c:choose>
    </section>

    <!-- ================= KPI：强制 4 列 ================= -->
    <c:if test="${not me.admin}">
        <section class="kpi-grid">
            <c:forEach var="k" items="${kpis}">
                <c:choose>
                    <c:when test="${not empty k.dialog}">
                        <%-- 名单就在本页，弹窗看，不跳走；<button> 里只放 span，保证 HTML 合法 --%>
                        <button type="button"
                                class="kpi is-clickable ${not empty k.tone ? 'is-'.concat(k.tone) : ''}"
                                data-dialog="${k.dialog}">
                            <span class="kpi__label"><c:out value="${k.label}"/></span>
                            <span class="kpi__value"><c:out value="${k.value}"/><span class="kpi__unit"><c:out value="${k.unit}"/></span></span>
                            <span class="kpi__hint"><c:out value="${k.hint}"/></span>
                        </button>
                    </c:when>
                    <c:when test="${not empty k.href}">
                        <a class="kpi is-clickable ${not empty k.tone ? 'is-'.concat(k.tone) : ''}"
                           href="${ctx}${k.href}">
                            <p class="kpi__label"><c:out value="${k.label}"/></p>
                            <p class="kpi__value"><c:out value="${k.value}"/><span class="kpi__unit"><c:out value="${k.unit}"/></span></p>
                            <p class="kpi__hint"><c:out value="${k.hint}"/></p>
                        </a>
                    </c:when>
                    <c:otherwise>
                        <article class="kpi ${not empty k.tone ? 'is-'.concat(k.tone) : ''}">
                            <p class="kpi__label"><c:out value="${k.label}"/></p>
                            <p class="kpi__value"><c:out value="${k.value}"/><span class="kpi__unit"><c:out value="${k.unit}"/></span></p>
                            <p class="kpi__hint"><c:out value="${k.hint}"/></p>
                        </article>
                    </c:otherwise>
                </c:choose>
            </c:forEach>
        </section>
    </c:if>

    <!-- ================= 主栅格 ================= -->
    <c:choose>
        <%-- 管理员：控制台 + 审计日志 --%>
        <c:when test="${me.admin}">
            <div class="wb-main wb-main--admin">
                <div class="wb-col">
                    <article class="card">
                        <header class="card__head card__head--line">
                            <h2>控制台</h2>
                            <span>管理操作</span>
                        </header>
                        <ul class="console">
                            <li class="console__item" data-href="${ctx}/admin/users">
                                <span class="console__icon"><svg class="i"><use href="#i-user"/></svg></span>
                                <span class="console__text">
                                    <b>用户管理</b>
                                    <small>账号新增、禁用与重置</small>
                                </span>
                                <svg class="i console__arrow"><use href="#i-right"/></svg>
                            </li>
                            <li class="console__item" data-href="${ctx}/admin/projects">
                                <span class="console__icon"><svg class="i"><use href="#i-folder"/></svg></span>
                                <span class="console__text">
                                    <b>项目管理</b>
                                    <small>创建项目并分配负责人</small>
                                </span>
                                <svg class="i console__arrow"><use href="#i-right"/></svg>
                            </li>
                            <li class="console__item" data-href="${ctx}/admin/depts">
                                <span class="console__icon"><svg class="i"><use href="#i-building"/></svg></span>
                                <span class="console__text">
                                    <b>部门管理</b>
                                    <small>维护企业组织架构树</small>
                                </span>
                                <svg class="i console__arrow"><use href="#i-right"/></svg>
                            </li>
                        </ul>
                    </article>
                </div>

                <div class="wb-col">
                    <article class="card">
                        <header class="card__head card__head--line">
                            <h2>审计日志</h2>
                            <span>最近操作记录</span>
                        </header>

                        <c:choose>
                            <c:when test="${empty recentAudit}">
                                <p class="card__empty">还没有管理操作记录</p>
                            </c:when>
                            <c:otherwise>
                                <ul class="log">
                                    <c:forEach var="a" items="${recentAudit}">
                                        <li class="log__item">
                                            <span class="log__bar is-${a.tone}"></span>
                                            <span class="log__text">
                                                <b><c:out value="${a.operatorName}"/></b>
                                                <em><c:out value="${a.detailBrief}"/></em>
                                            </span>
                                            <span class="log__meta">
                                                <time><c:out value="${a.timeText}"/></time>
                                                <span class="tag"><c:out value="${a.actionLabel}"/></span>
                                            </span>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </c:otherwise>
                        </c:choose>
                    </article>
                </div>
            </div>
        </c:when>

        <%-- 高管：在管项目 + 竖排快捷入口 --%>
        <c:when test="${me.executive}">
            <div class="wb-main wb-main--exec">
                <div class="wb-col">
                    <article class="card">
                        <header class="card__head card__head--line">
                            <h2>在管项目</h2>
                            <span>按立项天数看周期</span>
                        </header>

                        <c:choose>
                            <c:when test="${empty projects}">
                                <p class="card__empty">公司里还没有进行中的项目</p>
                            </c:when>
                            <c:otherwise>
                                <ul class="proj">
                                    <c:forEach var="p" items="${projects}">
                                        <li class="proj__item">
                                            <div class="proj__row">
                                                <b><c:out value="${p.projectName}"/></b>
                                                <span class="pill ${p.overdue ? 'is-late' : ''}"><c:out value="${p.remainText}"/></span>
                                            </div>
                                            <div class="proj__row proj__row--sub">
                                                <span>立项 ${p.elapsedDays} 天</span>
                                                <span>
                                                    <c:choose>
                                                        <c:when test="${not empty p.plannedEndDate}">计划完成 ${p.plannedEndDate}</c:when>
                                                        <c:otherwise>未设计划完成日</c:otherwise>
                                                    </c:choose>
                                                </span>
                                            </div>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </c:otherwise>
                        </c:choose>
                    </article>
                </div>

                <div class="wb-col">
                    <article class="card card--fill">
                        <header class="card__head">
                            <h2>快捷入口</h2>
                            <span>常用动作</span>
                        </header>
                        <ul class="quick-list">
                            <li class="quick-list__item" data-href="${ctx}/summary">
                                <span class="quick-list__icon"><svg class="i"><use href="#i-tickets"/></svg></span>
                                <span class="quick-list__text">
                                    <b>汇总中心</b>
                                    <small>四维数据与导出</small>
                                </span>
                                <svg class="i quick-list__arrow"><use href="#i-right"/></svg>
                            </li>
                            <li class="quick-list__item" data-href="${ctx}/board">
                                <span class="quick-list__icon"><svg class="i"><use href="#i-chart"/></svg></span>
                                <span class="quick-list__text">
                                    <b>数据看板</b>
                                    <small>提交率与趋势</small>
                                </span>
                                <svg class="i quick-list__arrow"><use href="#i-right"/></svg>
                            </li>
                            <li class="quick-list__item" data-href="${ctx}/message">
                                <span class="quick-list__icon"><svg class="i"><use href="#i-bell"/></svg></span>
                                <span class="quick-list__text">
                                    <b>消息中心</b>
                                    <small>催报与通知</small>
                                </span>
                                <svg class="i quick-list__arrow"><use href="#i-right"/></svg>
                            </li>
                        </ul>
                    </article>
                </div>
            </div>
        </c:when>

        <%-- 员工 / 负责人 --%>
        <c:otherwise>
            <div class="wb-main wb-main--fill">
                <div class="wb-col">
                    <article class="card">
                        <header class="card__head">
                            <h2>本周节奏</h2>
                            <span><c:out value="${weekSummary}"/></span>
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

                    <article class="card">
                        <header class="card__head">
                            <h2>快捷入口</h2>
                            <span>常用动作一步直达</span>
                        </header>

                        <div class="quick" style="--quick-cols:${me.deptLeader ? 5 : 4}">
                            <a class="quick__btn" href="${ctx}/report/edit?date=${todayDate}">
                                <svg class="i"><use href="#i-edit"/></svg><span>写日报</span>
                            </a>
                            <a class="quick__btn" href="${ctx}/weekly/edit">
                                <svg class="i"><use href="#i-doc"/></svg><span>写周报</span>
                            </a>
                            <a class="quick__btn" href="${ctx}/mine">
                                <svg class="i"><use href="#i-gauge"/></svg><span>我的看板</span>
                            </a>
                            <a class="quick__btn" href="${ctx}/message">
                                <svg class="i"><use href="#i-bell"/></svg><span>消息中心</span>
                            </a>
                            <c:if test="${me.deptLeader}">
                                <a class="quick__btn" href="${ctx}/board">
                                    <svg class="i"><use href="#i-chart"/></svg><span>数据看板</span>
                                </a>
                            </c:if>
                        </div>
                    </article>
                </div>

                <div class="wb-col">
                    <article class="card">
                        <header class="card__head">
                            <h2>${me.deptLeader ? '最近提交' : '我的最近提交'}</h2>
                            <span>最近 4 份日报</span>
                        </header>

                        <c:choose>
                            <c:when test="${empty recentReports}">
                                <p class="card__empty">还没有写过日报</p>
                            </c:when>
                            <c:otherwise>
                                <ol class="tl">
                                    <c:forEach var="r" items="${recentReports}">
                                        <li class="tl__item">
                                            <span class="tl__dot"></span>
                                            <span class="tl__body">
                                                <b><c:out value="${r.doneLine}"/></b>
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
        </c:otherwise>
    </c:choose>

    <%-- 今日未交名单：KPI 卡片点开，直接看是哪个两个人，不用跳去消息中心猜 --%>
    <c:if test="${me.deptLeader and not empty pendingList}">
        <dialog class="wl-dialog" id="pendingDialog" aria-labelledby="pendingTitle">
            <div class="wl-dialog__holder">
                <div class="wl-dialog__head">
                    <div class="wl-dialog__titles">
                        <p class="mbr__kind">今日未交</p>
                        <h2 id="pendingTitle">今天还没交日报的人</h2>
                        <p>
                            <c:out value="${empty me.deptName ? '全公司' : me.deptName}"/>
                            · 共 ${fn:length(pendingList)} 人 · 截至此刻没有提交记录
                        </p>
                    </div>
                    <button class="wl-modal__x" type="button" data-dialog-close aria-label="关闭">
                        <svg class="i" aria-hidden="true"><use href="#i-close"/></svg>
                    </button>
                </div>

                <div class="wl-dialog__body">
                    <ul class="roster">
                        <c:forEach var="m" items="${pendingList}">
                            <li class="roster__item">
                                <span class="roster__avatar"><c:out value="${fn:substring(m.realName, 0, 1)}"/></span>
                                <span class="roster__name">
                                    <c:out value="${m.realName}"/>
                                    <em class="mbr__acct"><c:out value="${m.username}"/></em>
                                </span>
                                <span class="roster__meta">
                                    <span class="roster__role">${m.roleLabel}</span>
                                </span>
                            </li>
                        </c:forEach>
                    </ul>
                </div>

                <div class="wl-dialog__foot">
                    <span class="wl-dialog__hint">提醒以站内信发出，同一个人当天只发一条</span>
                    <div class="wl-dialog__actions">
                        <button class="btn btn-ghost" type="button" data-dialog-close>关闭</button>
                        <form action="${ctx}/message" method="post" data-once>
                            <input type="hidden" name="_token" value="${sessionScope.formToken}">
                            <input type="hidden" name="action" value="remind">
                            <input type="hidden" name="from" value="workbench">
                            <button class="btn btn-primary" type="submit">提醒这 ${fn:length(pendingList)} 人</button>
                        </form>
                    </div>
                </div>
            </div>
        </dialog>
    </c:if>

</div>
</div>

<script>
    /* 控制台 / 快捷入口整行可点：原生脚本，不引框架 */
    (function () {
        var rows = document.querySelectorAll('[data-href]');
        for (var i = 0; i < rows.length; i++) {
            rows[i].addEventListener('click', function () {
                window.location.href = this.getAttribute('data-href');
            });
        }
    })();

    /* KPI 卡片弹窗：原生 <dialog>，Esc / 焦点陷阱 / 遮罩都由浏览器给 */
    (function () {
        var dialog = document.getElementById('pendingDialog');
        if (!dialog || typeof dialog.showModal !== 'function') {
            return;
        }
        document.addEventListener('click', function (event) {
            var opener = event.target.closest('[data-dialog]');
            if (opener) {
                event.preventDefault();
                if (!dialog.open) {
                    dialog.showModal();
                }
                return;
            }
            if (event.target.closest('[data-dialog-close]')) {
                event.preventDefault();
                dialog.close();
            }
        });
    })();
</script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
