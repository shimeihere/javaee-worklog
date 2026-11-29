<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="日报记录"/>
<c:set var="pageSub" value="一天一份，草稿可随时继续，提交后锁定"/>
<c:set var="activeMenu" value="records"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'saved'}"><div class="alert alert-ok">草稿已保存，稍后可以继续填写。</div></c:when>
    <c:when test="${param.msg == 'submitted'}"><div class="alert alert-ok">日报已提交，已进入部门与公司统计口径。</div></c:when>
    <c:when test="${param.msg == 'withdrawn'}"><div class="alert alert-info">已撤回为草稿，可以继续修改后再提交。</div></c:when>
    <c:when test="${param.msg == 'delete'}"><div class="alert alert-info">草稿已删除。</div></c:when>
    <c:when test="${param.msg == 'locked'}"><div class="alert alert-warn">这份日报已经提交过了（或不是你的数据），不能重复提交。</div></c:when>
    <c:when test="${param.msg == 'notfound'}"><div class="alert alert-error">找不到这份日报，可能已被删除。</div></c:when>
    <c:when test="${param.msg == 'baddate'}"><div class="alert alert-error">日期格式不正确。</div></c:when>
    <c:when test="${param.msg == 'future'}"><div class="alert alert-error">不能填报未来的日期。</div></c:when>
</c:choose>

<div class="card">
    <div class="toolbar">
        <div>
            <div class="segmented">
                <a class="${empty status ? 'active' : ''}" href="${ctx}/report/list">全部</a>
                <a class="${status == 0 ? 'active' : ''}" href="${ctx}/report/list?status=0">草稿</a>
                <a class="${status == 1 ? 'active' : ''}" href="${ctx}/report/list?status=1">已提交</a>
            </div>
        </div>
        <div class="filters">
            <c:if test="${draftCount > 0}">
                <span class="hint" style="margin:0">还有 ${draftCount} 份草稿未提交</span>
            </c:if>
            <a class="btn btn-ghost" href="${ctx}/report/calendar">日历视图</a>
            <a class="btn btn-primary" href="${ctx}/report/edit">+ 写今天的日报</a>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty rows}">
            <div class="empty">
                <b>还没有日报记录</b>
                点右上角「写今天的日报」开始，写不完可以先存草稿。
            </div>
        </c:when>
        <c:otherwise>
            <table class="tbl">
                <thead>
                <tr>
                    <th style="width:132px">日期</th>
                    <th style="width:170px">项目</th>
                    <th>今日完成</th>
                    <th style="width:92px">工时</th>
                    <th style="width:86px">状态</th>
                    <th style="width:150px">操作</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="row" items="${rows}">
                    <tr>
                        <td class="num">
                            ${row.dateText}
                            <div class="cell-sub">${row.weekday}</div>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${empty row.projectName}"><span class="faint">未关联项目</span></c:when>
                                <c:otherwise><c:out value="${row.projectName}"/></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="cell-narrow">
                            <div class="cell-main"><c:out value="${row.doneBrief}"/></div>
                            <c:if test="${not empty row.contentPlan}">
                                <div class="cell-sub">明日：<c:out value="${row.planBrief}"/></div>
                            </c:if>
                        </td>
                        <td class="num">${row.hoursText}<span class="faint" style="margin-left:3px">h</span></td>
                        <td>
                            <span class="tag ${row.submitted ? 'tag-submitted' : 'tag-draft'}">${row.statusLabel}</span>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${row.submitted}">
                                    <a class="btn btn-ghost btn-sm" href="${ctx}/report/edit?id=${row.id}">查看</a>
                                    <form action="${ctx}/report/save" method="post" style="display:inline"
                                          onsubmit="return confirm('撤回后状态变回草稿，确定吗？')">
                                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                        <input type="hidden" name="action" value="withdraw">
                                        <input type="hidden" name="id" value="${row.id}">
                                        <button class="btn btn-ghost btn-sm" type="submit">撤回</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <a class="btn btn-primary btn-sm" href="${ctx}/report/edit?id=${row.id}">继续填写</a>
                                    <form action="${ctx}/report/save" method="post" style="display:inline"
                                          onsubmit="return confirm('删除这份草稿？')">
                                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                        <input type="hidden" name="action" value="delete">
                                        <input type="hidden" name="id" value="${row.id}">
                                        <button class="btn btn-danger btn-sm" type="submit">删除</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
