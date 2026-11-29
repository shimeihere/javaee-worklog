<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="周报填报"/>
<c:set var="activeMenu" value="weekly"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<c:set var="readonly" value="${report.submitted}"/>

<div class="pg-weekly">
    <div class="report">

        <header class="report__head">
            <div>
                <h1>周报填报</h1>
                <p>以周为单位回看产出，每周一自动归入新的周期</p>
            </div>
            <div class="seg">
                <a class="el-radio-button__inner" href="${ctx}/report/edit">日报</a>
                <a class="el-radio-button__inner is-active" href="${ctx}/weekly/edit">周报</a>
            </div>
        </header>

        <c:if test="${not empty error}">
            <div class="wl-toast is-error" style="margin-bottom:16px">
                <span class="wl-toast__dot"></span>${fn:escapeXml(error)}
            </div>
        </c:if>

        <div class="report__body">

            <%-- ==================== 左侧周列表 ==================== --%>
            <aside class="report__aside">
                <section class="weeks">
                    <header class="weeks__head">
                        <div class="weeks__nav">
                            <a class="weeks__nav-btn" aria-label="上个月"
                               href="${ctx}/weekly/edit?week=${mondayText}&amp;month=${prevMonth}">
                                <svg class="i" aria-hidden="true"><use href="#i-left"/></svg>
                            </a>
                            <span class="weeks__title">${monthTitle}</span>
                            <a class="weeks__nav-btn" aria-label="下个月"
                               href="${ctx}/weekly/edit?week=${mondayText}&amp;month=${nextMonth}">
                                <svg class="i" aria-hidden="true"><use href="#i-right"/></svg>
                            </a>
                        </div>
                        <a class="weeks__today" href="${ctx}/weekly/edit">本周</a>
                    </header>

                    <ul class="weeks__list">
                        <c:forEach var="w" items="${weeks}">
                            <li>
                                <a class="week ${w.active ? 'is-active' : ''} ${w.current ? 'is-current' : ''}"
                                   href="${ctx}/weekly/edit?week=${w.start}&amp;month=${monthValue}">
                                    <div class="week__main">
                                        <b>${w.label}</b>
                                        <small>${fn:substring(w.start, 5, 10)} ~ ${fn:substring(w.end, 5, 10)}</small>
                                    </div>
                                    <span class="week__tag tag--${w.state}">
                                        <c:choose>
                                            <c:when test="${w.state == 'done'}">已提交</c:when>
                                            <c:when test="${w.state == 'draft'}">草稿</c:when>
                                            <c:when test="${w.state == 'overdue'}">逾期</c:when>
                                            <c:otherwise>未填</c:otherwise>
                                        </c:choose>
                                    </span>
                                </a>
                            </li>
                        </c:forEach>
                    </ul>

                    <footer class="weeks__legend">
                        <span><i class="dot dot--done"></i>已提交</span>
                        <span><i class="dot dot--draft"></i>草稿</span>
                        <span><i class="dot dot--overdue"></i>逾期</span>
                    </footer>
                </section>
            </aside>

            <%-- ==================== 右侧表单 ==================== --%>
            <section class="panel">
                <header class="panel__head">
                    <div class="panel__title">
                        <h2>${weekLabel}</h2>
                        <span class="badge badge--${stateKey}">${stateLabel}</span>
                    </div>
                    <c:if test="${readonly}">
                        <c:choose>
                            <c:when test="${canWithdraw}">
                                <span class="panel__note">已提交的周报为只读，撤回后可重新编辑</span>
                            </c:when>
                            <c:otherwise>
                                <span class="panel__note">本周与上周之外的周报已归档只读（周报不参与统计，不提供解锁）</span>
                            </c:otherwise>
                        </c:choose>
                    </c:if>
                </header>

                <form class="panel__form" action="${ctx}/weekly/save" method="post"
                      autocomplete="off" data-once>
                    <input type="hidden" name="_token" value="${sessionScope.formToken}">
                    <input type="hidden" name="week" value="${mondayText}">
                    <c:if test="${not empty reportId}">
                        <input type="hidden" name="id" value="${reportId}">
                    </c:if>

                    <div class="el-form-item">
                        <label class="el-form-item__label">所属项目（选填）</label>
                        <div class="el-select">
                            <div class="el-select__wrapper">
                                <select class="el-select__inner ${empty projectIdValue ? 'is-placeholder' : ''}"
                                        name="projectId" ${readonly ? 'disabled' : ''}>
                                    <option value="">选择项目</option>
                                    <c:forEach var="p" items="${projects}">
                                        <option value="${p.id}"
                                            <c:if test="${not empty projectIdValue and projectIdValue == p.id}">selected</c:if>>
                                            <c:out value="${p.projectName}"/>
                                            <c:if test="${not empty p.leaderName}"> · <c:out value="${p.leaderName}"/></c:if>
                                        </option>
                                    </c:forEach>
                                </select>
                                <svg class="el-select__arrow i" aria-hidden="true"><use href="#i-down"/></svg>
                            </div>
                        </div>
                        <p class="field-hint">不选也能提交，只是不会计入项目进度；做部门事务、杂事时可以留空。</p>
                    </div>

                    <div class="el-form-item">
                        <label class="el-form-item__label"><span class="req">*</span>本周总结</label>
                        <div class="el-textarea">
                            <textarea class="el-textarea__inner" name="summary" rows="6"
                                      maxlength="3000" data-count="cntSummary" required minlength="5"
                                      placeholder="本周完成了什么？关键进展、结果和影响"
                                      ${readonly ? 'disabled' : ''}><c:out value="${summaryValue}"/></textarea>
                            <span class="el-input__count" id="cntSummary"></span>
                        </div>
                    </div>

                    <div class="el-form-item">
                        <label class="el-form-item__label">下周计划</label>
                        <div class="el-textarea">
                            <textarea class="el-textarea__inner" name="plan" rows="4"
                                      maxlength="3000" data-count="cntPlan"
                                      placeholder="下周准备推进什么"
                                      ${readonly ? 'disabled' : ''}><c:out value="${planValue}"/></textarea>
                            <span class="el-input__count" id="cntPlan"></span>
                        </div>
                    </div>

                    <section class="att">
                        <div class="att__head">
                            <h3>附件</h3>
                            <span class="att__hint">MVP 版本暂不开放上传</span>
                        </div>
                        <p class="att__empty">需要补充材料，请直接把链接或要点写在正文里</p>
                    </section>

                    <footer class="panel__foot">
                        <c:choose>
                            <c:when test="${canWithdraw}">
                                <button class="el-button btn--withdraw" type="submit"
                                        name="action" value="withdraw">撤回重填</button>
                            </c:when>
                            <c:when test="${readonly}">
                                <button class="el-button btn--withdraw" type="button" disabled
                                        title="只能撤回本周和上周的周报，更早的已归档只读">撤回重填</button>
                            </c:when>
                            <c:otherwise>
                                <button class="el-button" type="submit" name="action" value="save">保存草稿</button>
                                <button class="el-button el-button--primary" type="submit"
                                        name="action" value="submit">提交周报</button>
                            </c:otherwise>
                        </c:choose>
                    </footer>
                </form>
            </section>

        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
