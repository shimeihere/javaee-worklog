<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="项目管理"/>
<c:set var="pageSub" value="项目同时决定填报范围：负责人 + 所属部门 + 成员名单"/>
<c:set var="activeMenu" value="admin-project"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_open.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'created'}"><div class="alert alert-ok">项目已创建，负责人已自动加入成员。</div></c:when>
    <c:when test="${param.msg == 'updated'}"><div class="alert alert-ok">项目已更新，成员名单已同步。</div></c:when>
    <c:when test="${param.msg == 'deleted'}"><div class="alert alert-ok">项目已删除。</div></c:when>
    <c:when test="${param.msg == 'err_leader'}"><div class="alert alert-error">负责人必须是员工或部门负责人（管理员不能当项目负责人）。</div></c:when>
    <c:when test="${param.msg == 'err_param'}"><div class="alert alert-error">项目名称、负责人、所属部门都要填。</div></c:when>
</c:choose>

<c:if test="${not empty editProject}">
    <details class="panel" open>
        <summary>编辑项目：<c:out value="${editProject.projectName}"/></summary>
        <div class="panel-body">
            <form action="${ctx}/admin/projects" method="post">
                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                <input type="hidden" name="action" value="update">
                <input type="hidden" name="id" value="${editProject.id}">
                <div class="form-grid">
                    <div>
                        <label class="label">项目名称</label>
                        <input class="input" type="text" name="projectName" value="${fn:escapeXml(editProject.projectName)}">
                    </div>
                    <div>
                        <label class="label">负责人</label>
                        <select class="select" name="leaderId">
                            <c:forEach var="u" items="${fillers}">
                                <option value="${u.id}" ${editProject.leaderId == u.id ? 'selected' : ''}>
                                    <c:out value="${u.realName}"/>（${u.username}）<c:if test="${u.status != 0}"> · 已停用</c:if>
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label class="label">所属部门</label>
                        <select class="select" name="deptId">
                            <c:forEach var="d" items="${depts}">
                                <option value="${d.id}" ${editProject.deptId == d.id ? 'selected' : ''}>
                                    <c:out value="${d.deptName}"/>
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label class="label">计划完成日期</label>
                        <input class="input" type="date" name="plannedEndDate"
                               value="<fmt:formatDate value='${editProject.plannedEndDate}' pattern='yyyy-MM-dd'/>">
                    </div>
                    <div>
                        <label class="label">状态</label>
                        <select class="select" name="status">
                            <option value="0" ${editProject.status == 0 ? 'selected' : ''}>进行中</option>
                            <option value="1" ${editProject.status == 1 ? 'selected' : ''}>已归档</option>
                        </select>
                    </div>
                    <div class="full">
                        <label class="label">项目描述</label>
                        <input class="input" type="text" name="description" value="${fn:escapeXml(editProject.description)}">
                    </div>
                    <div class="full">
                        <label class="label">项目成员（可多选）</label>
                        <div style="display:flex;flex-wrap:wrap;gap:10px 16px;padding:10px 0">
                            <c:forEach var="u" items="${fillers}">
                                <label style="display:flex;align-items:center;gap:6px;font-size:13px">
                                    <input type="checkbox" name="members" value="${u.id}"
                                           ${memberIds.contains(u.id) ? 'checked' : ''}>
                                    <c:out value="${u.realName}"/>
                                    <c:if test="${u.status != 0}"><span class="tag tag-disabled">已停用</span></c:if>
                                </label>
                            </c:forEach>
                        </div>
                    </div>
                </div>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit">保存修改</button>
                    <a class="btn btn-ghost" href="${ctx}/admin/projects">取消</a>
                </div>
            </form>

            <%-- 删除不占列表的操作列，收进编辑面板底部 --%>
            <div class="panel-extra">
                <span class="panel-extra__hint">删除会同时清掉成员关系，历史日报里的项目名会变成未关联</span>
                <div class="panel-extra__actions">
                    <form action="${ctx}/admin/projects" method="post"
                          onsubmit="return confirm('删除「${fn:escapeXml(editProject.projectName)}」会同时清掉成员关系，历史日报里的项目名会变成未关联。确认删除？')">
                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="id" value="${editProject.id}">
                        <button class="btn btn-danger btn-sm" type="submit">删除项目</button>
                    </form>
                </div>
            </div>
        </div>
    </details>
</c:if>

<details class="panel" ${empty editProject ? 'open' : ''}>
    <summary>新建项目</summary>
    <div class="panel-body">
        <form action="${ctx}/admin/projects" method="post">
            <input type="hidden" name="_token" value="${sessionScope.formToken}">
            <input type="hidden" name="action" value="create">
            <div class="form-grid">
                <div>
                    <label class="label">项目名称</label>
                    <input class="input" type="text" name="projectName" placeholder="例如：客户数据中台重构">
                </div>
                <div>
                    <label class="label">负责人</label>
                    <select class="select" name="leaderId">
                        <c:forEach var="u" items="${fillers}">
                            <option value="${u.id}"><c:out value="${u.realName}"/>（${u.username}）<c:if test="${u.status != 0}"> · 已停用</c:if></option>
                        </c:forEach>
                    </select>
                </div>
                <div>
                    <label class="label">所属部门</label>
                    <select class="select" name="deptId">
                        <c:forEach var="d" items="${depts}">
                            <c:if test="${d.parentId > 0}">
                                <option value="${d.id}"><c:out value="${d.deptName}"/></option>
                            </c:if>
                        </c:forEach>
                    </select>
                </div>
                <div>
                    <label class="label">计划完成日期</label>
                    <input class="input" type="date" name="plannedEndDate">
                </div>
                <div class="full">
                    <label class="label">项目描述</label>
                    <input class="input" type="text" name="description">
                </div>
                <div class="full">
                    <label class="label">项目成员（可多选，负责人会自动加入）</label>
                    <div style="display:flex;flex-wrap:wrap;gap:10px 16px;padding:10px 0">
                        <c:forEach var="u" items="${fillers}">
                            <label style="display:flex;align-items:center;gap:6px;font-size:13px">
                                <input type="checkbox" name="members" value="${u.id}">
                                <c:out value="${u.realName}"/>
                                <c:if test="${u.status != 0}"><span class="tag tag-disabled">已停用</span></c:if>
                            </label>
                        </c:forEach>
                    </div>
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">创建项目</button>
            </div>
        </form>
    </div>
</details>

<div class="card">
    <table class="tbl">
        <thead>
        <tr>
            <th>项目</th>
            <th style="width:110px">负责人</th>
            <th style="width:120px">部门</th>
            <th style="width:100px">成员</th>
            <th style="width:110px">计划完成</th>
            <th style="width:88px">状态</th>
            <th style="width:96px">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="p" items="${rows}">
            <tr>
                <td>
                    <div class="cell-main">
                        <%-- 项目名可点：看这个项目有哪些人；能看组织关系，看不到他们写了什么 --%>
                        <a class="name-link" role="button" tabindex="0"
                           data-members data-kind="project" data-id="${p.id}"><c:out value="${p.projectName}"/></a>
                    </div>
                    <div class="cell-sub"><c:out value="${p.description}"/></div>
                </td>
                <td><c:out value="${p.leaderName}"/></td>
                <td class="muted"><c:out value="${p.deptName}"/></td>
                <td class="num ${p.memberCount == 0 ? 'muted' : ''}">${p.memberCount} 人</td>
                <td class="num"><fmt:formatDate value="${p.plannedEndDate}" pattern="yyyy-MM-dd"/></td>
                <td><span class="tag ${p.status == 0 ? 'tag-submitted' : 'tag-ghost'}">${p.statusLabel}</span></td>
                <td>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/projects?editId=${p.id}">编辑</a>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>

<%@ include file="/WEB-INF/views/admin/_members_dialog.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_close.jspf" %>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
