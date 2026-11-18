<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="日报日历"/>
<c:set var="pageSub" value="按天核对：哪天交了、哪天漏了，一目了然"/>
<c:set var="activeMenu" value="calendar"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<div class="kpi-grid">
    <div class="kpi">
        <div class="kpi-label">本月已提交</div>
        <div class="kpi-value">${submitted}<small>/ ${workdays} 天</small></div>
        <div class="kpi-foot">工作日口径，周末不计</div>
    </div>
    <div class="kpi">
        <div class="kpi-label">提交率</div>
        <div class="kpi-value">${rate}<small>%</small></div>
        <div class="kpi-foot">与工作台、汇总中心口径一致</div>
    </div>
    <div class="kpi">
        <div class="kpi-label">逾期未填</div>
        <div class="kpi-value">${overdue}<small>天</small></div>
        <div class="kpi-foot">工作日 + 已过去 + 无提交记录</div>
    </div>
    <div class="kpi">
        <div class="kpi-label">本月工时</div>
        <div class="kpi-value"><fmt:formatNumber value="${hours}" pattern="0.0"/><small>h</small></div>
        <div class="kpi-foot">包含草稿</div>
    </div>
</div>

<div class="card" style="margin-top:16px">
    <div class="toolbar">
        <div class="filters">
            <a class="btn btn-ghost btn-sm" href="${ctx}/report/calendar?month=${prevMonth}">← 上一月</a>
            <div class="card-title" style="margin:0 6px">${monthText}</div>
            <a class="btn btn-ghost btn-sm" href="${ctx}/report/calendar?month=${nextMonth}">下一月 →</a>
        </div>
        <div class="legend">
            <span><i class="l-sub"></i>已提交</span>
            <span><i class="l-draft"></i>草稿</span>
            <span><i class="l-over"></i>逾期未填</span>
        </div>
    </div>

    <div class="cal">
        <div class="cal-dow">周一</div>
        <div class="cal-dow">周二</div>
        <div class="cal-dow">周三</div>
        <div class="cal-dow">周四</div>
        <div class="cal-dow">周五</div>
        <div class="cal-dow">周六</div>
        <div class="cal-dow">周日</div>

        <c:forEach var="d" items="${cells}">
            <c:choose>
                <c:when test="${not d.inMonth}">
                    <div class="cal-cell is-blank"></div>
                </c:when>
                <c:otherwise>
                    <c:set var="cls" value=""/>
                    <c:choose>
                        <c:when test="${d.status == 1}"><c:set var="cls" value="is-submitted"/></c:when>
                        <c:when test="${d.status == 2}"><c:set var="cls" value="is-draft"/></c:when>
                        <c:when test="${d.status == 3}"><c:set var="cls" value="is-overdue"/></c:when>
                        <c:when test="${d.status == 4}"><c:set var="cls" value="is-future"/></c:when>
                    </c:choose>
                    <c:choose>
                        <c:when test="${d.status == 4}">
                            <div class="cal-cell ${cls}">
                                <div class="d">${d.day}</div>
                                <div class="s">—</div>
                                <div class="h"></div>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <a class="cal-cell ${cls}" href="${ctx}/report/edit?date=${d.dateText}" style="text-decoration:none;color:inherit">
                                <div class="d">${d.day}</div>
                                <div class="s">${d.statusLabel}</div>
                                <div class="h">${d.hoursText}<c:if test="${not empty d.hoursText}">h</c:if></div>
                            </a>
                        </c:otherwise>
                    </c:choose>
                </c:otherwise>
            </c:choose>
        </c:forEach>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
