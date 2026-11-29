<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="日报日历"/>
<c:set var="pageSub" value="按天核对：哪天交了、哪天漏了，一目了然"/>
<%-- 这一页现在是「我的看板」里记录区的日历视图，侧边栏高亮跟着归属走 --%>
<c:set var="activeMenu" value="mine"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<div class="pg-daily">
    <div class="cal-kpis">
        <div class="cal-kpi">
            <div class="cal-kpi__label">本月已提交</div>
            <div class="cal-kpi__value">${submitted}<small>/ ${workdays} 天</small></div>
            <div class="cal-kpi__hint">工作日口径，周末不计</div>
        </div>
        <div class="cal-kpi">
            <div class="cal-kpi__label">提交率</div>
            <div class="cal-kpi__value">${rate}<small>%</small></div>
            <div class="cal-kpi__hint">与工作台、汇总中心口径一致</div>
        </div>
        <div class="cal-kpi">
            <div class="cal-kpi__label">逾期未填</div>
            <div class="cal-kpi__value">${overdue}<small>天</small></div>
            <div class="cal-kpi__hint">工作日 + 已过去 + 无提交记录</div>
        </div>
        <div class="cal-kpi">
            <div class="cal-kpi__label">本月工时</div>
            <div class="cal-kpi__value"><fmt:formatNumber value="${hours}" pattern="0.0"/><small>h</small></div>
            <div class="cal-kpi__hint">包含草稿</div>
        </div>
    </div>

    <div class="cal">
        <header class="cal__head">
            <div class="cal__nav">
                <a class="cal__nav-btn" href="${ctx}/report/calendar?month=${prevMonth}" title="上一月">←</a>
                <div class="cal__title">${monthText}</div>
                <a class="cal__nav-btn" href="${ctx}/report/calendar?month=${nextMonth}" title="下一月">→</a>
            </div>
            <div class="cal__actions">
                <a class="cal__back" href="${ctx}/mine#records">
                    <svg class="i" aria-hidden="true"><use href="#i-left"/></svg>我的日报
                </a>
                <a class="cal__today" href="${ctx}/report/edit">写今天的日报</a>
            </div>
        </header>

        <div class="cal__week">
            <span>一</span><span>二</span><span>三</span><span>四</span><span>五</span><span>六</span><span>日</span>
        </div>

        <div class="cal__grid">
            <c:forEach var="d" items="${cells}">
                <c:choose>
                    <c:when test="${not d.inMonth}">
                        <span class="cal__blank"></span>
                    </c:when>
                    <c:when test="${d.future}">
                        <span class="cell is-future ${d.workday ? '' : 'is-weekend'}">
                            <span class="cell__num">${d.day}</span>
                            <span class="cell__dots"><i class="dot dot--none"></i></span>
                        </span>
                    </c:when>
                    <c:otherwise>
                        <a class="cell ${d.today ? 'is-today' : ''} ${d.workday ? '' : 'is-weekend'}"
                           href="${ctx}/report/edit?date=${d.dateText}"
                           title="${d.dateText} ${d.statusLabel}">
                            <span class="cell__num">${d.day}</span>
                            <span class="cell__dots"><i class="dot dot--${d.dotType}"></i></span>
                        </a>
                    </c:otherwise>
                </c:choose>
            </c:forEach>
        </div>

        <footer class="cal__legend">
            <span class="legend__item"><i class="dot dot--done"></i>已提交</span>
            <span class="legend__item"><i class="dot dot--draft"></i>草稿</span>
            <span class="legend__item"><i class="dot dot--overdue"></i>逾期未填</span>
            <span class="legend__item"><i class="dot dot--none"></i>未填</span>
            <span class="legend__stat">本月 ${monthText} · 已提交 ${submitted}/${workdays} 个工作日 · 逾期 ${overdue} 天</span>
        </footer>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
