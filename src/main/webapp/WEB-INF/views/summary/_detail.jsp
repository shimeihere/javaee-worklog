<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%--
  下钻第二层：成员填报明细（720px / 80vh 弹窗的 HTML 片段）
  --------------------------------------------------------------------------
  由 /summary/detail 转发进来。三段式：
    .wx-head  固定头部（头像 / 姓名 / 份数 / 日报·周报切换 / 关闭）
    .wx-body  flex:1 + overflow-y:auto 的卡片流，只有这里滚动
    .wx-foot  固定底部（区间提示 + 关闭）

  正文一律用 <c:out>，用户写的 HTML 只当文本显示，不会被解析。
--%>
<div class="wx-head">
    <span class="wx-avatar"><c:out value="${detailUser.initial}"/></span>

    <div class="wx-id">
        <b><c:out value="${detailUser.realName}"/></b>
        <small>
            <c:out value="${empty detailUser.deptName ? '未分配部门' : detailUser.deptName}"/>
            · ${detailUser.roleLabel}
        </small>
    </div>

    <span class="wx-count">共 ${detailCount} 份</span>

    <div class="wx-tabs" role="tablist">
        <a class="wx-tabs__item ${detailTab == 'daily' ? 'is-active' : ''}"
           role="tab" tabindex="0" data-tab="daily">日报</a>
        <a class="wx-tabs__item ${detailTab == 'weekly' ? 'is-active' : ''}"
           role="tab" tabindex="0" data-tab="weekly">周报</a>
    </div>

    <button type="button" class="wl-modal__x" data-close aria-label="关闭">
        <svg class="i" aria-hidden="true"><use href="#i-close"/></svg>
    </button>
</div>

<div class="wx-body">
    <c:choose>
        <c:when test="${detailTab == 'weekly'}">
            <c:choose>
                <c:when test="${empty detailWeekly}">
                    <p class="wx-empty">这个区间没有已提交的周报</p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="report" items="${detailWeekly}">
                        <article class="wx-card">
                            <div class="wx-card__top">
                                <span class="wx-card__date"><i></i>${report.rangeLabel}</span>
                                <span class="wx-card__hours">
                                    <c:out value="${empty report.projectName ? '周报' : report.projectName}"/>
                                </span>
                            </div>
                            <p class="wx-card__text"><c:out value="${report.content}"/></p>
                        </article>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </c:when>
        <c:otherwise>
            <c:choose>
                <c:when test="${empty detailDaily}">
                    <p class="wx-empty">这个区间没有已提交的日报</p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="report" items="${detailDaily}">
                        <article class="wx-card">
                            <div class="wx-card__top">
                                <span class="wx-card__date"><i></i>${report.dateLabel}</span>
                                <span class="wx-card__hours">${report.hoursText} h</span>
                            </div>
                            <p class="wx-card__text"><c:out value="${report.content}"/></p>
                            <%-- 跨周的记录本人已不能撤回，由负责人在这里放行一次；本周内的不需要这个入口。
                                 高管能看全公司明细，但放行权不在他手上，所以按钮只给负责人。 --%>
                            <c:if test="${not report.withdrawable and sessionScope.loginUser.deptLeader}">
                                <div class="wx-card__acts">
                                    <span class="wx-card__act-hint">已过本周，本人只能查看</span>
                                    <button type="button" class="wx-card__act"
                                            data-unlock="${report.id}"
                                            data-token="${sessionScope.formToken}">解锁修改</button>
                                </div>
                            </c:if>
                        </article>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </c:otherwise>
    </c:choose>
</div>

<div class="wx-foot">
    <span class="wx-foot__hint">
        ${detailFrom} ~ ${detailTo}
        <c:if test="${detailTab == 'daily' and not empty detailDaily}">
            · 合计 ${detailHoursText} 小时
        </c:if>
    </span>
    <button type="button" class="el-button" data-close>关闭</button>
</div>
