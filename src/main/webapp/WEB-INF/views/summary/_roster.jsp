<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%--
  下钻第一层：成员名单（400px 弹窗的 HTML 片段）
  --------------------------------------------------------------------------
  由 /summary/roster 转发进来，前端 fetch 后整体塞进 .wl-modal。
  分三段：固定头部（标题 + 关闭）、中间滚动列表、固定底部（关闭按钮）。

  姓名是 <a data-user>：点击后由 js/summary.js 再发一次 fetch 打开 720px 明细，
  两层弹窗叠在一起，明细的 z-index 更高。
--%>
<div class="wl-modal__head">
    <div class="wl-modal__titles">
        <span class="wl-modal__kind">${rosterKindLabel}</span>
        <b class="wl-modal__name"><c:out value="${rosterTitle}"/></b>
    </div>
    <button type="button" class="wl-modal__x" data-close aria-label="关闭">
        <svg class="i" aria-hidden="true"><use href="#i-close"/></svg>
    </button>
</div>

<div class="wl-modal__hint">
    共 <b>${fn:length(rosterMembers)}</b> 位成员 · 点姓名查看日报 / 周报明细
</div>

<div class="wl-modal__body">
    <c:choose>
        <c:when test="${empty rosterMembers}">
            <p class="roster__empty">
                <c:choose>
                    <c:when test="${rosterKind == 'dept'}">这个部门还没有在册的填报人员</c:when>
                    <c:otherwise>这个项目还没有分配成员</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <ul class="roster">
                <c:forEach var="m" items="${rosterMembers}">
                    <li class="roster__item">
                        <span class="roster__avatar"><c:out value="${m.initial}"/></span>
                        <a class="roster__name roster__name--link" role="button" tabindex="0"
                           data-user="${m.id}">
                            <c:out value="${m.realName}"/>
                        </a>
                        <span class="roster__meta">
                            <c:if test="${rosterKind == 'project'}">
                                <span class="roster__dept"><c:out value="${m.deptName}"/></span>
                            </c:if>
                            <span class="roster__role">${m.roleLabel}</span>
                        </span>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</div>

<div class="wl-modal__foot">
    <span class="wl-modal__foot-hint">数据受权限范围约束</span>
    <button type="button" class="el-button" data-close>关闭</button>
</div>
