<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="审计日志"/>
<c:set var="pageSub" value="谁在什么时候改了谁：管理动作全部留痕，只读不可改"/>
<c:set var="activeMenu" value="admin-audit"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_open.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'unlocked'}"><div class="alert alert-ok">日报已解锁为草稿，已通知本人重新提交，本次放行记入下方日志。</div></c:when>
    <c:when test="${param.msg == 'unlock_none'}"><div class="alert alert-error">没找到这个人这一天的日报，先确认账号和日期。</div></c:when>
    <c:when test="${param.msg == 'unlock_draft'}"><div class="alert alert-error">这条已经是草稿，员工自己就能改，不用解锁。</div></c:when>
    <c:when test="${param.msg == 'unlock_week'}"><div class="alert alert-error">本周内的日报员工自己可以撤回，不必由管理员放行。</div></c:when>
    <c:when test="${param.msg == 'unlock_fail'}"><div class="alert alert-error">解锁失败：状态已被改变，刷新后再试。</div></c:when>
    <c:when test="${param.msg == 'err_param'}"><div class="alert alert-error">请选择员工和日期。</div></c:when>
</c:choose>

<div class="card" style="padding:16px 20px;margin-bottom:16px">
    <div class="toolbar" style="margin-bottom:0">
        <div class="filters">
            <span class="hint" style="margin:0">跨周日报解锁（兜底）</span>
            <form class="rp__act-form" action="${ctx}/admin/audit" method="post"
                  onsubmit="return confirm('解锁后该日报变回草稿，本人可重新编辑提交，本次操作记入审计。确定吗？')">
                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                <input type="hidden" name="action" value="unlock">
                <select class="input input-inline" name="userId" required>
                    <option value="">选择员工</option>
                    <c:forEach var="f" items="${fillers}">
                        <option value="${f.id}"><c:out value="${f.realName}"/></option>
                    </c:forEach>
                </select>
                <input class="input input-inline" type="date" name="reportDate" max="${maxDate}" required>
                <button class="btn btn-primary btn-sm" type="submit">解锁日报</button>
            </form>
        </div>
        <div class="hint" style="margin:0">正常路径：部门负责人在「汇总中心 → 下钻明细」里放行；这里只处理负责人本人是当事人、跨部门等够不着的情况</div>
    </div>
</div>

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
