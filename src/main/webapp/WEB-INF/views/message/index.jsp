<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="消息中心"/>
<c:set var="activeMenu" value="message"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<c:set var="baseQs" value="read=${readFilter}&amp;type=${not empty typeFilter ? typeFilter : ''}&amp;size=${pageInfo.size}"/>

<div class="pg-messages">
    <div class="messages">

        <header class="messages__head">
            <div>
                <h1>消息中心</h1>
                <p>催报提醒与系统通知都在这里</p>
            </div>
            <div class="messages__actions">
                <c:if test="${canRemind}">
                    <form action="${ctx}/message" method="post" data-once>
                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                        <input type="hidden" name="action" value="remind">
                        <button class="el-button" type="submit">提醒未提交成员</button>
                    </form>
                </c:if>
                <form action="${ctx}/message" method="post" data-once>
                    <input type="hidden" name="_token" value="${sessionScope.formToken}">
                    <input type="hidden" name="action" value="all">
                    <button class="el-button" type="submit" ${unreadCount == 0 ? 'disabled' : ''}>
                        全部标为已读
                    </button>
                </form>
            </div>
        </header>

        <section class="card">
            <div class="filters">
                <div class="seg">
                    <a class="el-radio-button__inner ${readFilter == 'all' ? 'is-active' : ''}"
                       href="${ctx}/message?read=all&amp;type=${not empty typeFilter ? typeFilter : ''}&amp;size=${pageInfo.size}">全部</a>
                    <a class="el-radio-button__inner ${readFilter == 'unread' ? 'is-active' : ''}"
                       href="${ctx}/message?read=unread&amp;type=${not empty typeFilter ? typeFilter : ''}&amp;size=${pageInfo.size}">未读</a>
                    <a class="el-radio-button__inner ${readFilter == 'read' ? 'is-active' : ''}"
                       href="${ctx}/message?read=read&amp;type=${not empty typeFilter ? typeFilter : ''}&amp;size=${pageInfo.size}">已读</a>
                </div>

                <form class="filter" action="${ctx}/message" method="get" id="typeForm">
                    <input type="hidden" name="read" value="${readFilter}">
                    <input type="hidden" name="size" value="${pageInfo.size}">
                    <div class="el-select">
                        <div class="el-select__wrapper">
                            <select class="el-select__inner ${empty typeFilter ? 'is-placeholder' : ''}"
                                    name="type" onchange="document.getElementById('typeForm').submit()">
                                <option value="">全部类型</option>
                                <option value="1" ${typeFilter == 1 ? 'selected' : ''}>催报提醒</option>
                                <option value="2" ${typeFilter == 2 ? 'selected' : ''}>系统通知</option>
                            </select>
                            <svg class="el-select__arrow i" aria-hidden="true"><use href="#i-down"/></svg>
                        </div>
                    </div>
                </form>

                <span class="filters__hint">共 ${pageInfo.total} 条 · ${unreadCount} 条未读</span>
            </div>

            <ul class="list">
                <c:forEach var="m" items="${pageInfo.rows}">
                    <li class="msg ${m.unread ? 'is-unread' : ''}" data-read-id="${m.id}">
                        <span class="msg__dot ${m.typeClass}"></span>
                        <div class="msg__body">
                            <div class="msg__top">
                                <b><c:out value="${m.title}"/></b>
                                <span class="msg__type ${m.typeClass}">${m.typeLabel}</span>
                            </div>
                            <p class="msg__content"><c:out value="${m.content}"/></p>
                        </div>
                        <div class="msg__right">
                            <time>${m.timeText}</time>
                            <c:if test="${m.unread}">
                                <span class="msg__action">标为已读</span>
                            </c:if>
                        </div>
                    </li>
                </c:forEach>

                <c:if test="${empty pageInfo.rows}">
                    <li class="empty">还没有消息</li>
                </c:if>
            </ul>

            <footer class="foot">
                <div class="el-pagination">
                    <span class="el-pagination__total">共 ${pageInfo.total} 条</span>
                    <div class="el-pager">
                        <a class="${pageInfo.hasPrev ? '' : 'is-disabled'}"
                           href="${ctx}/message?${baseQs}&amp;page=${pageInfo.prev}">上一页</a>
                        <c:forEach var="n" items="${pageInfo.numbers}">
                            <a class="${n == pageInfo.page ? 'is-active' : ''}"
                               href="${ctx}/message?${baseQs}&amp;page=${n}">${n}</a>
                        </c:forEach>
                        <a class="${pageInfo.hasNext ? '' : 'is-disabled'}"
                           href="${ctx}/message?${baseQs}&amp;page=${pageInfo.next}">下一页</a>
                    </div>
                </div>
            </footer>
        </section>
    </div>
</div>

<%-- 点整行即标已读：所有行共用同一个表单，只换 id，避免每行一个 form --%>
<form id="readForm" action="${ctx}/message" method="post" style="display:none">
    <input type="hidden" name="_token" value="${sessionScope.formToken}">
    <input type="hidden" name="action" value="read">
    <input type="hidden" name="id" value="">
</form>
<script>
    (function () {
        var form = document.getElementById('readForm');
        var list = document.querySelectorAll('.msg[data-read-id]');
        for (var i = 0; i < list.length; i++) {
            list[i].addEventListener('click', function () {
                form.elements['id'].value = this.getAttribute('data-read-id');
                form.submit();
            });
        }
    })();
</script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
