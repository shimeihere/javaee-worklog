<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="汇总中心"/>
<c:set var="activeMenu" value="summary"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<c:set var="dimLabel" value="${dim == 'project' ? '项目' : (dim == 'dept' ? '部门' : (dim == 'date' ? '时间' : '人'))}"/>
<c:set var="baseQs" value="dim=${dim}&amp;from=${fromText}&amp;to=${toText}&size=${pageInfo.size}"/>
<c:if test="${not empty keyword}">
    <c:set var="baseQs" value="${baseQs}&amp;keyword=${keyword}"/>
</c:if>
<c:if test="${isExecutive and not empty deptFilter}">
    <c:set var="baseQs" value="${baseQs}&amp;deptId=${deptFilter}"/>
</c:if>
<c:if test="${not empty projectFilter}">
    <c:set var="baseQs" value="${baseQs}&amp;projectId=${projectFilter}"/>
</c:if>

<%-- data-api / data-from / data-to 交给 js/summary.js：下钻请求复用当前的筛选区间 --%>
<div class="pg-summary" data-api="${ctx}/summary"
     data-from="${fromText}" data-to="${toText}">
    <div class="summary">

        <header class="summary__head">
            <div>
                <h1>汇总中心</h1>
                <p>按人、项目、部门、时间四个维度查看填报情况，点名称可层层下钻到每份日报</p>
            </div>
        </header>

        <%-- ==================== 维度 + 筛选 ==================== --%>
        <section class="card toolbar">
            <div class="seg">
                <a class="el-radio-button__inner ${dim == 'project' ? 'is-active' : ''}"
                   href="${ctx}/summary?dim=project&amp;from=${fromText}&amp;to=${toText}">项目</a>
                <a class="el-radio-button__inner ${dim == 'dept' ? 'is-active' : ''}"
                   href="${ctx}/summary?dim=dept&amp;from=${fromText}&amp;to=${toText}">部门</a>
                <a class="el-radio-button__inner ${dim == 'user' ? 'is-active' : ''}"
                   href="${ctx}/summary?dim=user&amp;from=${fromText}&amp;to=${toText}">人</a>
                <a class="el-radio-button__inner ${dim == 'date' ? 'is-active' : ''}"
                   href="${ctx}/summary?dim=date&amp;from=${fromText}&amp;to=${toText}">时间</a>
            </div>

            <form class="filters" action="${ctx}/summary" method="get">
                <input type="hidden" name="dim" value="${dim}">
                <input type="hidden" name="size" value="${pageInfo.size}">

                <div class="filter filter--date">
                    <input class="el-input__inner" type="date" name="from" value="${fromText}"
                           aria-label="开始日期" onchange="this.form.submit()">
                    <span class="filter__sep">至</span>
                    <input class="el-input__inner" type="date" name="to" value="${toText}"
                           aria-label="结束日期" onchange="this.form.submit()">
                </div>

                <c:if test="${isExecutive}">
                    <div class="filter">
                        <div class="el-select">
                            <div class="el-select__wrapper">
                                <select class="el-select__inner ${empty deptFilter ? 'is-placeholder' : ''}"
                                        name="deptId" aria-label="部门" onchange="this.form.submit()">
                                    <option value="">全部部门</option>
                                    <c:forEach var="d" items="${depts}">
                                        <option value="${d.id}" ${deptFilter == d.id ? 'selected' : ''}>
                                            <c:out value="${d.deptName}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                                <svg class="el-select__arrow i" aria-hidden="true"><use href="#i-down"/></svg>
                            </div>
                        </div>
                    </div>
                </c:if>

                <div class="filter">
                    <div class="el-select">
                        <div class="el-select__wrapper">
                            <select class="el-select__inner ${empty projectFilter ? 'is-placeholder' : ''}"
                                    name="projectId" aria-label="项目" onchange="this.form.submit()">
                                <option value="">全部项目</option>
                                <c:forEach var="p" items="${projects}">
                                    <option value="${p.id}" ${projectFilter == p.id ? 'selected' : ''}>
                                        <c:out value="${p.projectName}"/>
                                    </option>
                                </c:forEach>
                            </select>
                            <svg class="el-select__arrow i" aria-hidden="true"><use href="#i-down"/></svg>
                        </div>
                    </div>
                </div>

                <div class="filter filter--kw">
                    <div class="el-input">
                        <div class="el-input__wrapper">
                            <svg class="i el-input__prefix" aria-hidden="true"><use href="#i-search"/></svg>
                            <input class="el-input__inner" type="text" name="keyword"
                                   value="${fn:escapeXml(keyword)}" placeholder="搜索姓名 / 项目 / 部门">
                        </div>
                    </div>
                </div>

                <button class="el-button el-button--primary" type="submit">查询</button>
                <a class="el-button" href="${ctx}/summary?dim=${dim}">重置</a>
            </form>
        </section>

        <%-- ==================== 表格 ==================== --%>
        <section class="card table-card">
            <header class="table-head">
                <div class="table-head__left">
                    <h3>${dimLabel}维度</h3>
                    <span class="table-head__hint">共 ${pageInfo.total} 条 · ${fromText} ~ ${toText} · 提交率按区间统计</span>
                </div>
                <a class="el-button export-btn"
                   href="${ctx}/summary?${baseQs}&amp;export=csv">
                    <svg class="i" aria-hidden="true"><use href="#i-download"/></svg>导出 CSV
                </a>
            </header>

            <table class="el-table table">
                <c:choose>
                    <%-- ---------- 项目维度 ---------- --%>
                    <c:when test="${dim == 'project'}">
                        <%-- 列宽固定：最后一列「总工时」四个维度都占 15%，右边界对齐 --%>
                        <colgroup>
                            <col style="width:27%"/><col style="width:15%"/><col style="width:15%"/>
                            <col style="width:11%"/><col style="width:17%"/><col style="width:15%"/>
                        </colgroup>
                        <thead>
                        <tr>
                            <th class="el-table__cell">项目</th>
                            <th class="el-table__cell">负责人</th>
                            <th class="el-table__cell">部门</th>
                            <th class="el-table__cell">日报数</th>
                            <th class="el-table__cell">参与人数</th>
                            <th class="el-table__cell">总工时</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${pageInfo.rows}">
                            <tr>
                                <td class="el-table__cell">
                                    <%-- 第一层下钻入口：项目 -> 成员名单（fetch，不整页跳转） --%>
                                    <a class="name-link name-link--js" role="button" tabindex="0"
                                       data-roster data-kind="project" data-id="${r.id}">
                                        <c:out value="${r.name}"/>
                                    </a>
                                </td>
                                <td class="el-table__cell"><c:out value="${r.sub}"/></td>
                                <td class="el-table__cell"><c:out value="${r.extra}"/></td>
                                <td class="el-table__cell mono">${r.submitted}</td>
                                <td class="el-table__cell mono">${r.memberCount}</td>
                                <td class="el-table__cell">${r.hoursText} h</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </c:when>

                    <%-- ---------- 部门维度 ---------- --%>
                    <c:when test="${dim == 'dept'}">
                        <colgroup>
                            <col style="width:24%"/><col style="width:13%"/><col style="width:16%"/>
                            <col style="width:16%"/><col style="width:16%"/><col style="width:15%"/>
                        </colgroup>
                        <thead>
                        <tr>
                            <th class="el-table__cell">部门</th>
                            <th class="el-table__cell">人数</th>
                            <th class="el-table__cell">已提交人次</th>
                            <th class="el-table__cell">应提交人次</th>
                            <th class="el-table__cell">提交率</th>
                            <th class="el-table__cell">总工时</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${pageInfo.rows}">
                            <tr>
                                <td class="el-table__cell">
                                    <%-- 部门同样能下钻：部门 -> 本部门成员名单 --%>
                                    <a class="name-link name-link--js" role="button" tabindex="0"
                                       data-roster data-kind="dept" data-id="${r.id}">
                                        <c:out value="${r.name}"/>
                                    </a>
                                </td>
                                <td class="el-table__cell mono">${r.memberCount}</td>
                                <td class="el-table__cell mono">${r.submitted}</td>
                                <td class="el-table__cell mono">${r.expect}</td>
                                <td class="el-table__cell">
                                    <span class="rate">
                                        <span class="rate__bar"><i style="width:${r.rate}%"></i></span>
                                        <b>${r.rate}%</b>
                                    </span>
                                </td>
                                <td class="el-table__cell">${r.hoursText} h</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </c:when>

                    <%-- ---------- 时间维度 ---------- --%>
                    <c:when test="${dim == 'date'}">
                        <colgroup>
                            <col style="width:20%"/><col style="width:20%"/><col style="width:15%"/>
                            <col style="width:15%"/><col style="width:15%"/><col style="width:15%"/>
                        </colgroup>
                        <thead>
                        <tr>
                            <th class="el-table__cell">日期</th>
                            <th class="el-table__cell">星期</th>
                            <th class="el-table__cell">已提交人数</th>
                            <th class="el-table__cell">应提交人数</th>
                            <th class="el-table__cell">提交率</th>
                            <th class="el-table__cell">总工时</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${pageInfo.rows}">
                            <tr>
                                <td class="el-table__cell mono"><c:out value="${r.name}"/></td>
                                <td class="el-table__cell"><c:out value="${r.sub}"/></td>
                                <td class="el-table__cell mono">${r.submitted}</td>
                                <td class="el-table__cell mono">${r.expect}</td>
                                <td class="el-table__cell">
                                    <span class="rate">
                                        <span class="rate__bar"><i style="width:${r.rate}%"></i></span>
                                        <b>${r.rate}%</b>
                                    </span>
                                </td>
                                <td class="el-table__cell">${r.hoursText} h</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </c:when>

                    <%-- ---------- 人的维度 ---------- --%>
                    <c:otherwise>
                        <colgroup>
                            <col style="width:22%"/><col style="width:24%"/><col style="width:20%"/>
                            <col style="width:19%"/><col style="width:15%"/>
                        </colgroup>
                        <thead>
                        <tr>
                            <th class="el-table__cell">姓名</th>
                            <th class="el-table__cell">部门</th>
                            <th class="el-table__cell">提交情况</th>
                            <th class="el-table__cell">提交率</th>
                            <th class="el-table__cell">总工时</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${pageInfo.rows}">
                            <tr>
                                <td class="el-table__cell">
                                    <span class="name-cell">
                                        <%-- 人维度直接进第二层：点姓名 -> 该成员明细 --%>
                                        <a class="name-link name-link--js" role="button" tabindex="0"
                                           data-user="${r.id}">
                                            <c:out value="${r.name}"/>
                                        </a>
                                        <c:if test="${r.leader}"><span class="leader-badge">负责人</span></c:if>
                                    </span>
                                </td>
                                <td class="el-table__cell"><c:out value="${r.sub}"/></td>
                                <td class="el-table__cell mono">${r.submitted} / ${r.expect}</td>
                                <td class="el-table__cell">
                                    <span class="rate">
                                        <span class="rate__bar"><i style="width:${r.rate}%"></i></span>
                                        <b>${r.rate}%</b>
                                    </span>
                                </td>
                                <td class="el-table__cell">${r.hoursText} h</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </c:otherwise>
                </c:choose>
            </table>

            <c:if test="${empty pageInfo.rows}">
                <p class="empty">这个条件下没有数据，换个时间范围试试</p>
            </c:if>

            <footer class="table-foot">
                <div class="el-pagination">
                    <span class="el-pagination__total">共 ${pageInfo.total} 条</span>
                    <div class="el-pager">
                        <a class="${pageInfo.hasPrev ? '' : 'is-disabled'}"
                           href="${ctx}/summary?${baseQs}&amp;page=${pageInfo.prev}">上一页</a>
                        <c:forEach var="n" items="${pageInfo.numbers}">
                            <a class="${n == pageInfo.page ? 'is-active' : ''}"
                               href="${ctx}/summary?${baseQs}&amp;page=${n}">${n}</a>
                        </c:forEach>
                        <a class="${pageInfo.hasNext ? '' : 'is-disabled'}"
                           href="${ctx}/summary?${baseQs}&amp;page=${pageInfo.next}">下一页</a>
                    </div>
                </div>
            </footer>
        </section>
    </div>
</div>

<%-- ====================================================================
     下钻弹窗的三层容器：内容全部由 fetch 返回的片段填充
       roster 400px  <  detail 720px/80vh  <  alert（越权/失败提醒）
     ==================================================================== --%>
<div class="wl-overlay wl-overlay--roster" id="rosterOverlay" aria-hidden="true">
    <div class="wl-modal wl-modal--roster" id="rosterModal"
         role="dialog" aria-modal="true" aria-label="成员名单"></div>
</div>

<div class="wl-overlay wl-overlay--detail" id="detailOverlay" aria-hidden="true">
    <div class="wl-modal wl-modal--detail" id="detailModal"
         role="dialog" aria-modal="true" aria-label="填报明细"></div>
</div>

<div class="wl-overlay wl-overlay--alert" id="alertOverlay" aria-hidden="true">
    <div class="wl-alert" role="alertdialog" aria-modal="true" aria-labelledby="alertTitle">
        <span class="wl-alert__icon">
            <svg class="i" aria-hidden="true"><use href="#i-lock"/></svg>
        </span>
        <b class="wl-alert__title" id="alertTitle">无法查看</b>
        <p class="wl-alert__msg" id="alertMsg">当前角色无权查看这条数据</p>
        <button type="button" class="el-button el-button--primary" data-close>我知道了</button>
    </div>
</div>

<script src="${ctx}/js/summary.js"></script>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
