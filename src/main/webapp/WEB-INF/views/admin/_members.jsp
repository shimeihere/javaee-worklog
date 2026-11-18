<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%--
  管理员花名册片段（部门 / 项目 -> 有哪些人）
  --------------------------------------------------------------------------
  由 AdminMembersServlet 转发进来，前端 fetch 后整体塞进 #membersDialog。
  和汇总中心的 _roster.jsp 长得像，但姓名是纯文本、不可点：
  管理员能看到"谁在这个部门 / 项目"，不给他看这个人写了什么日报。
--%>
<div class="wl-dialog__head">
    <div class="wl-dialog__titles">
        <p class="mbr__kind">${kindLabel}</p>
        <h2><c:out value="${title}"/></h2>
        <%-- 项目说明放在这里：列表行里那行 11px 的灰字读不清，也没地方展开 --%>
        <c:if test="${not empty desc}">
            <p class="mbr__desc"><c:out value="${desc}"/></p>
        </c:if>
        <p>共 ${fn:length(members)} 人 · 其中正常 ${normalCount} 人<c:if test="${normalCount < fn:length(members)}">，已禁用 ${fn:length(members) - normalCount} 人</c:if></p>
    </div>
    <button class="wl-modal__x" type="button" data-members-close aria-label="关闭">
        <svg class="i" aria-hidden="true"><use href="#i-close"/></svg>
    </button>
</div>

<div class="wl-dialog__body">
    <c:choose>
        <c:when test="${empty members}">
            <p class="roster__empty">
                <c:choose>
                    <c:when test="${kind == 'dept' && root}">这是顶级部门（公司本身），成员都挂在下面的子部门里，点上面任意子部门查看</c:when>
                    <c:when test="${kind == 'dept'}">这个部门还没有人，去「用户管理」把账号的部门指过来</c:when>
                    <c:otherwise>这个项目还没有分配成员，编辑项目时勾选即可</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <ul class="roster">
                <c:forEach var="m" items="${members}">
                    <li class="roster__item ${m.status != 0 ? 'is-off' : ''}">
                        <span class="roster__avatar"><c:out value="${m.initial}"/></span>
                        <span class="roster__name">
                            <c:out value="${m.realName}"/>
                            <em class="mbr__acct"><c:out value="${m.username}"/></em>
                        </span>
                        <span class="roster__meta">
                            <c:if test="${kind == 'project'}">
                                <span class="roster__dept"><c:out value="${empty m.deptName ? '—' : m.deptName}"/></span>
                            </c:if>
                            <span class="roster__role">${m.roleLabel}</span>
                        </span>
                        <c:if test="${m.status != 0}">
                            <span class="tag tag-disabled mbr__status">已禁用</span>
                        </c:if>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</div>

<div class="wl-dialog__foot">
    <span class="wl-dialog__hint">管理员维护组织关系，不查看任何人的日报内容</span>
    <div class="wl-dialog__actions">
        <button class="btn btn-ghost" type="button" data-members-close>关闭</button>
    </div>
</div>
