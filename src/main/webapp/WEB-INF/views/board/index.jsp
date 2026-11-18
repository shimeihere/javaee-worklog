<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="数据看板"/>
<c:set var="activeMenu" value="board"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<%-- 环形图周长：2πr，r = 66 --%>
<c:set var="circle" value="414.69"/>
<c:set var="arc" value="${submitRate * circle / 100}"/>
<c:set var="projQs" value=""/>
<c:if test="${not empty projectFilter}">
    <c:set var="projQs" value="&amp;projectId=${projectFilter}"/>
</c:if>

<div class="pg-board">
    <div class="board">

        <header class="board__head">
            <div>
                <h1>数据看板</h1>
                <p>${scopeName}组织与项目的工作日提交情况</p>
            </div>

            <c:if test="${canView}">
                <div class="board__filters">
                    <div class="seg">
                        <a class="seg__btn ${range == 'week' ? 'is-active' : ''}"
                           href="${ctx}/board?range=week${projQs}">本周</a>
                        <a class="seg__btn ${range == 'last' ? 'is-active' : ''}"
                           href="${ctx}/board?range=last${projQs}">上周</a>
                        <a class="seg__btn ${range == 'month' ? 'is-active' : ''}"
                           href="${ctx}/board?range=month${projQs}">本月</a>
                        <a class="seg__btn ${range == 'd30' ? 'is-active' : ''}"
                           href="${ctx}/board?range=d30${projQs}">近 30 天</a>
                    </div>

                    <form action="${ctx}/board" method="get" class="filter">
                        <input type="hidden" name="range" value="${range}">
                        <div class="el-select">
                            <div class="el-select__wrapper">
                                <select class="el-select__inner ${empty projectFilter ? 'is-placeholder' : ''}"
                                        name="projectId" onchange="this.form.submit()">
                                    <option value="">全部项目</option>
                                    <c:forEach var="p" items="${projects}">
                                        <option value="${p.id}" ${projectFilter == p.id ? 'selected' : ''}>
                                            <c:out value="${p.projectName}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                                <svg class="el-select__arrow i" aria-hidden="true"><use href="#i-down"/></svg>
                            </div>
                        </div>
                    </form>
                </div>
            </c:if>
        </header>

        <%-- ==================== 无权限 ==================== --%>
        <c:if test="${not canView}">
            <section class="denied">
                <span class="denied__icon">
                    <svg class="i" aria-hidden="true"><use href="#i-lock"/></svg>
                </span>
                <h3>看板仅对高管和部门负责人开放</h3>
                <p>
                    <c:choose>
                        <c:when test="${sessionScope.user.admin}">
                            当前账号是「${sessionScope.user.roleLabel}」，部门、用户与项目管理可继续使用；经营数据不在你的权限范围内。
                        </c:when>
                        <c:otherwise>
                            当前账号是「${sessionScope.user.roleLabel}」，可以继续使用日报填报与个人工作台。
                        </c:otherwise>
                    </c:choose>
                </p>
                <a class="el-button el-button--text" href="${ctx}/workbench">← 返回工作台</a>
            </section>
        </c:if>

        <c:if test="${canView}">
            <div class="board__grid">

                <%-- ==================== 左列 ==================== --%>
                <section class="board__main">

                    <%-- 环形图 + 四项指标 --%>
                    <article class="card hero">
                        <div class="hero__ring">
                            <svg class="ring" viewBox="0 0 160 160" aria-hidden="true">
                                <circle cx="80" cy="80" r="66" fill="none"
                                        stroke="rgba(63,74,90,0.08)" stroke-width="10"/>
                                <circle class="ring__arc" cx="80" cy="80" r="66" fill="none"
                                        stroke="#3f4a5a" stroke-width="10" stroke-linecap="round"
                                        stroke-dasharray="${arc} ${circle}"
                                        transform="rotate(-90 80 80)"/>
                            </svg>
                            <div class="hero__center">
                                <strong>${submitRate}</strong><small>%</small>
                                <span>团队总提交率</span>
                            </div>
                        </div>

                        <dl class="hero__stats">
                            <div>
                                <dt>统计区间</dt>
                                <dd>${rangeText}</dd>
                            </div>
                            <div>
                                <dt>参与成员</dt>
                                <dd>${fillers} 人</dd>
                            </div>
                            <div>
                                <dt>已提交 / 应提交</dt>
                                <dd>${overview.submitted} / ${expect}</dd>
                            </div>
                            <div>
                                <dt>有效工作日</dt>
                                <dd>${workdays} 天</dd>
                            </div>
                        </dl>
                    </article>

                    <%-- 折线趋势：固定近 7 天 --%>
                    <article class="card">
                        <header class="card__head">
                            <h2>近 7 日提交趋势</h2>
                            <span>按日提交率</span>
                        </header>

                        <c:choose>
                            <c:when test="${hasTrend}">
                                <svg class="chart" viewBox="0 0 660 220" preserveAspectRatio="xMidYMid meet"
                                     aria-label="按日提交率折线图">
                                    <defs>
                                        <linearGradient id="lineFill" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="0" stop-color="rgba(63,74,90,0.16)"/>
                                            <stop offset="1" stop-color="rgba(63,74,90,0)"/>
                                        </linearGradient>
                                    </defs>

                                    <%-- 0 / 50 / 100 三条基准线 --%>
                                    <line class="chart__grid" x1="34" y1="14" x2="630" y2="14"/>
                                    <line class="chart__grid" x1="34" y1="104" x2="630" y2="104"/>
                                    <line class="chart__grid" x1="34" y1="194" x2="630" y2="194"/>
                                    <text class="chart__axis" x="26" y="18" text-anchor="end">100</text>
                                    <text class="chart__axis" x="26" y="108" text-anchor="end">50</text>
                                    <text class="chart__axis" x="26" y="198" text-anchor="end">0</text>

                                    <path class="chart__area" d="${lineArea}" fill="url(#lineFill)"/>
                                    <polyline class="chart__line" pathLength="1" points="${linePoints}"
                                              fill="none" stroke="#3f4a5a"
                                              stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>

                                    <c:forEach var="d" items="${lineDots}" varStatus="s">
                                        <circle class="chart__dot" style="--i:${s.index}"
                                                cx="${d.x}" cy="${d.y}" r="3.2">
                                            <title>${d.text}</title>
                                        </circle>
                                        <text class="chart__x" style="--i:${s.index}"
                                              x="${d.x}" y="212">${d.label}</text>
                                    </c:forEach>
                                </svg>
                            </c:when>
                            <c:otherwise>
                                <p class="card__empty">这个区间还没有填报数据。</p>
                            </c:otherwise>
                        </c:choose>
                    </article>

                    <%-- 部门提交率对比（多部门才画；负责人只有本部门一根柱子，没有对比意义） --%>
                    <c:if test="${multiDept}">
                        <article class="card">
                            <header class="card__head">
                                <h2>部门提交率对比</h2>
                                <span>${scopeName}</span>
                            </header>
                            <svg class="bars-chart" viewBox="0 0 660 280"
                                 preserveAspectRatio="xMidYMid meet" aria-label="部门提交率对比柱状图">
                                <c:forEach var="t" items="${barTicks}">
                                    <line class="chart__grid" x1="42" y1="${t.y}" x2="646" y2="${t.y}"/>
                                    <text class="chart__axis" x="34" y="${t.y + 4}"
                                          text-anchor="end">${t.label}%</text>
                                </c:forEach>

                                <c:forEach var="b" items="${deptBars}">
                                    <rect class="bar-rect" style="--i:${b.index}"
                                          x="${b.x}" y="${b.y}" width="${b.w}" height="${b.h}" rx="2">
                                        <title>${b.name} · ${b.rate}%</title>
                                    </rect>
                                    <text class="bar-val" style="--i:${b.index}"
                                          x="${b.cx}" y="${b.labelY}" text-anchor="middle">${b.rate}%</text>
                                    <text class="chart__x" x="${b.cx}" y="${b.nameY}">
                                        <c:out value="${b.name}"/>
                                    </text>
                                </c:forEach>
                            </svg>
                        </article>
                    </c:if>
                </section>

                <%-- ==================== 右列 ==================== --%>
                <aside class="board__side">

                    <%-- 部门排行：按提交率 --%>
                    <article class="card">
                        <header class="card__head">
                            <h2>${multiDept ? '部门排行' : '部门提交率'}</h2>
                            <span>${multiDept ? '按提交率' : scopeName}</span>
                        </header>

                        <c:choose>
                            <c:when test="${not empty deptRanking}">
                                <ul class="rank">
                                    <c:forEach var="item" items="${deptRanking}" varStatus="s">
                                        <li class="rank__item">
                                            <span class="rank__no">${s.index + 1}</span>
                                            <span class="rank__main">
                                                <b><c:out value="${item.name}"/></b>
                                                <small>${item.memberCount} 人 · ${item.submitted}/${item.expect}</small>
                                            </span>
                                            <span class="rank__bar">
                                                <i style="width:${item.rate}%"></i>
                                            </span>
                                            <span class="rank__val">${item.rate}%</span>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </c:when>
                            <c:otherwise>
                                <p class="card__empty">这个区间还没有可排行的数据。</p>
                            </c:otherwise>
                        </c:choose>
                    </article>

                    <%-- 项目周期追踪 --%>
                    <article class="card">
                        <header class="card__head">
                            <h2>项目周期追踪</h2>
                            <span>按剩余天数</span>
                        </header>

                        <c:choose>
                            <c:when test="${not empty cycleProjects}">
                                <ul class="cycle">
                                    <c:forEach var="p" items="${cycleProjects}">
                                        <li class="cycle__item">
                                            <div class="cycle__row">
                                                <b><c:out value="${p.projectName}"/></b>
                                                <span class="pill ${p.trackTone}">${p.remainText}</span>
                                            </div>

                                            <div class="track ${p.timeProgress < 0 ? 'is-open' : ''}">
                                                <c:if test="${p.timeProgress >= 0}">
                                                    <i class="${p.trackTone}"
                                                       style="width:${p.timeProgress}%"></i>
                                                    <span class="track__cursor ${p.trackTone}"
                                                          style="left:${p.timeProgress}%"></span>
                                                </c:if>
                                            </div>

                                            <div class="cycle__foot">
                                                <span class="cycle__who">
                                                    <i>${fn:substring(empty p.leaderName ? '—' : p.leaderName, 0, 1)}</i>
                                                    <c:out value="${empty p.leaderName ? '未指定' : p.leaderName}"/>
                                                </span>
                                                <span>${p.startText} 启动 · ${p.endText}</span>
                                            </div>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </c:when>
                            <c:otherwise>
                                <p class="card__empty">这个范围里还没有项目。</p>
                            </c:otherwise>
                        </c:choose>
                    </article>
                </aside>
            </div>
        </c:if>

    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
