<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="部门管理"/>
<c:set var="pageSub" value="两级部门树；部门下有人或子部门时不能删除"/>
<c:set var="activeMenu" value="admin-dept"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_open.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'created'}"><div class="alert alert-ok">部门已创建。</div></c:when>
    <c:when test="${param.msg == 'updated'}"><div class="alert alert-ok">部门已更新。</div></c:when>
    <c:when test="${param.msg == 'deleted'}"><div class="alert alert-ok">部门已删除。</div></c:when>
    <c:when test="${param.msg == 'err_hasuser'}"><div class="alert alert-error">该部门下还有成员，先把人迁走再删。</div></c:when>
    <c:when test="${param.msg == 'err_haschild'}"><div class="alert alert-error">该部门还有子部门，删不掉。</div></c:when>
    <c:when test="${param.msg == 'err_self'}"><div class="alert alert-error">上级部门不能选自己。</div></c:when>
    <c:when test="${param.msg == 'err_param'}"><div class="alert alert-error">部门名称不能为空。</div></c:when>
    <c:when test="${param.msg == 'err_dup'}"><div class="alert alert-error">已存在同名部门，换个名字再试。</div></c:when>
    <c:when test="${param.msg == 'err_long'}"><div class="alert alert-error">部门名称最多 64 个字。</div></c:when>
</c:choose>

<c:if test="${not empty editDept}">
    <details class="panel" open>
        <summary>编辑部门：<c:out value="${editDept.deptName}"/></summary>
        <div class="panel-body">
            <form action="${ctx}/admin/depts" method="post">
                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                <input type="hidden" name="action" value="update">
                <input type="hidden" name="id" value="${editDept.id}">
                <div class="form-grid">
                    <div>
                        <label class="label">部门名称</label>
                        <input class="input" type="text" name="deptName" value="${fn:escapeXml(editDept.deptName)}">
                    </div>
                    <div>
                        <label class="label">上级部门</label>
                        <select class="select" name="parentId">
                            <option value="0" ${editDept.parentId == 0 ? 'selected' : ''}>— 顶级 —</option>
                            <c:forEach var="d" items="${depts}">
                                <c:if test="${d.id != editDept.id}">
                                    <option value="${d.id}" ${editDept.parentId == d.id ? 'selected' : ''}>
                                        <c:out value="${d.deptName}"/>
                                    </option>
                                </c:if>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label class="label">排序号</label>
                        <input class="input" type="number" name="sortOrder" value="${editDept.sortOrder}">
                    </div>
                </div>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit">保存修改</button>
                    <a class="btn btn-ghost" href="${ctx}/admin/depts">取消</a>
                </div>
            </form>
        </div>
    </details>
</c:if>

<details class="panel" ${empty editDept ? 'open' : ''}>
    <summary>新建部门</summary>
    <div class="panel-body">
        <form action="${ctx}/admin/depts" method="post">
            <input type="hidden" name="_token" value="${sessionScope.formToken}">
            <input type="hidden" name="action" value="create">
            <div class="form-grid">
                <div>
                    <label class="label">部门名称</label>
                    <input class="input" type="text" name="deptName" placeholder="例如：质量保障部">
                </div>
                <div>
                    <label class="label">上级部门</label>
                    <select class="select" name="parentId">
                        <option value="0">— 顶级 —</option>
                        <c:forEach var="d" items="${depts}">
                            <option value="${d.id}" ${d.parentId == 0 ? 'selected' : ''}>
                                <c:out value="${d.deptName}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div>
                    <label class="label">排序号</label>
                    <input class="input" type="number" name="sortOrder" value="10">
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">创建部门</button>
            </div>
        </form>
    </div>
</details>

<div class="card">
    <table class="tbl">
        <thead>
        <tr>
            <th>部门</th>
            <th style="width:100px">人数</th>
            <th style="width:90px">排序</th>
            <th style="width:200px">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="n" items="${rows}">
            <tr>
                <td>
                    <div class="tree-name" style="padding-left:${n.depth * 22}px">
                        <c:choose>
                            <c:when test="${n.depth == 0}"><span class="leaf">●</span></c:when>
                            <c:otherwise><span class="leaf">└</span></c:otherwise>
                        </c:choose>
                        <span class="cell-main"><c:out value="${n.name}"/></span>
                    </div>
                </td>
                <td class="num">
                    <%-- 人数可点：管理员能看这个部门有哪些人，但看不到他们写了什么日报 --%>
                    <a class="mbr-link ${n.userCount == 0 ? 'is-zero' : ''}" role="button" tabindex="0"
                       data-members data-kind="dept" data-id="${n.id}">${n.userCount} 人</a>
                </td>
                <td class="num">${n.sortOrder}</td>
                <td>
                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/depts?editId=${n.id}">编辑</a>
                    <form action="${ctx}/admin/depts" method="post" style="display:inline"
                          onsubmit="return confirm('确认删除这个部门？')">
                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="id" value="${n.id}">
                        <button class="btn btn-danger btn-sm" type="submit">删除</button>
                    </form>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>

<%@ include file="/WEB-INF/views/admin/_members_dialog.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_close.jspf" %>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
