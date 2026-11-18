<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="周报填报"/>
<c:set var="pageSub" value="一周一份，周一为起点，总结本周 / 规划下周"/>
<c:set var="activeMenu" value="weekly"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'saved'}"><div class="alert alert-ok">周报草稿已保存。</div></c:when>
    <c:when test="${param.msg == 'submitted'}"><div class="alert alert-ok">周报已提交。</div></c:when>
    <c:when test="${param.msg == 'withdrawn'}"><div class="alert alert-info">已撤回为草稿，可以继续修改。</div></c:when>
    <c:when test="${param.msg == 'locked'}"><div class="alert alert-warn">这份周报已经提交过了，不能重复提交。</div></c:when>
    <c:when test="${param.msg == 'notfound'}"><div class="alert alert-error">找不到这份周报。</div></c:when>
</c:choose>

<div class="card">
    <div class="toolbar">
        <div class="segmented">
            <a class="${empty status ? 'active' : ''}" href="${ctx}/weekly/list">全部</a>
            <a class="${status == 0 ? 'active' : ''}" href="${ctx}/weekly/list?status=0">草稿</a>
            <a class="${status == 1 ? 'active' : ''}" href="${ctx}/weekly/list?status=1">已提交</a>
        </div>
        <div class="filters">
            <c:if test="${draftCount > 0}">
                <span class="hint" style="margin:0">还有 ${draftCount} 份周报草稿</span>
            </c:if>
            <a class="btn btn-primary" href="${ctx}/weekly/edit">+ 写本周周报</a>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty rows}">
            <div class="empty"><b>还没有周报</b>本周周报写一份，负责人就能在汇总里看到你的进展。</div>
        </c:when>
        <c:otherwise>
            <table class="tbl">
                <thead>
                <tr>
                    <th style="width:190px">周区间</th>
                    <th style="width:160px">项目</th>
                    <th>本周总结</th>
                    <th style="width:86px">状态</th>
                    <th style="width:170px">操作</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="row" items="${rows}">
                    <tr>
                        <td class="num">${row.rangeText}</td>
                        <td>
                            <c:choose>
                                <c:when test="${empty row.projectName}"><span class="faint">未关联项目</span></c:when>
                                <c:otherwise><c:out value="${row.projectName}"/></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="cell-narrow"><c:out value="${row.summaryBrief}"/></td>
                        <td><span class="tag ${row.submitted ? 'tag-submitted' : 'tag-draft'}">${row.statusLabel}</span></td>
                        <td>
                            <a class="btn btn-ghost btn-sm" href="${ctx}/weekly/edit?id=${row.id}">
                                ${row.submitted ? '查看' : '继续填写'}
                            </a>
                            <c:if test="${row.submitted}">
                                <form action="${ctx}/weekly/save" method="post" style="display:inline"
                                      onsubmit="return confirm('撤回为草稿？')">
                                    <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                    <input type="hidden" name="action" value="withdraw">
                                    <input type="hidden" name="id" value="${row.id}">
                                    <button class="btn btn-ghost btn-sm" type="submit">撤回</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
