<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="审计日志"/>
<c:set var="pageSub" value="谁在什么时候改了谁：管理动作全部留痕，只读不可改"/>
<c:set var="activeMenu" value="admin-audit"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_open.jspf" %>

<form class="card" method="get" action="${ctx}/admin/audit" style="padding:16px 20px">
    <div class="toolbar" style="margin-bottom:0">
        <div class="filters">
            <input class="input input-inline" type="text" name="keyword"
                   value="${fn:escapeXml(keyword)}" placeholder="操作人 / 明细关键字">
            <select class="input input-inline" name="targetType">
                <option value="">全部对象</option>
                <option value="USER" ${targetType == 'USER' ? 'selected' : ''}>用户</option>
                <option value="DEPT" ${targetType == 'DEPT' ? 'selected' : ''}>部门</option>
                <option value="PROJECT" ${targetType == 'PROJECT' ? 'selected' : ''}>项目</option>
            </select>
            <button class="btn btn-primary btn-sm" type="submit">筛选</button>
            <a class="btn btn-ghost btn-sm" href="${ctx}/admin/audit">重置</a>
        </div>
        <div class="hint" style="margin:0">命中 ${total} 条，最多显示最近 200 条</div>
    </div>
</form>

<div class="card" style="margin-top:16px">
    <c:choose>
        <c:when test="${empty rows}">
            <div class="empty"><b>还没有审计记录</b>新建/修改账号、部门、项目后这里会出现。</div>
        </c:when>
        <c:otherwise>
            <table class="tbl">
                <thead>
                <tr>
                    <th style="width:150px">时间</th>
                    <th style="width:100px">操作人</th>
                    <th style="width:110px">动作</th>
                    <th style="width:80px">对象</th>
                    <th>明细</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="a" items="${rows}">
                    <tr>
                        <td class="num">${a.timeText}</td>
                        <td><c:out value="${a.operatorName}"/></td>
                        <td><span class="tag tag-ghost">${a.actionLabel}</span></td>
                        <td class="muted">${a.targetLabel}</td>
                        <td class="cell-narrow"><c:out value="${a.detail}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/admin/_settings_close.jspf" %>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
