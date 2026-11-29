<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="日报填报"/>
<c:set var="activeMenu" value="daily"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<c:set var="readonly" value="${report.submitted}"/>

<div class="pg-daily">
    <div class="report">

        <header class="report__head">
            <div>
                <h1>日报填报</h1>
                <p>记录今天做了什么，让每一周的产出都有迹可循</p>
            </div>
            <div class="seg">
                <a class="el-radio-button__inner is-active" href="${ctx}/report/edit">日报</a>
                <a class="el-radio-button__inner" href="${ctx}/weekly/edit">周报</a>
            </div>
        </header>

        <c:if test="${not empty error}">
            <div class="wl-toast is-error" style="margin-bottom:16px">
                <span class="wl-toast__dot"></span>${fn:escapeXml(error)}
            </div>
        </c:if>

        <div class="report__body">

            <%-- ==================== 左侧月历 ==================== --%>
            <div class="report__aside">
                <section class="cal">
                    <header class="cal__head">
                        <div class="cal__nav">
                            <a class="cal__nav-btn" aria-label="上个月"
                               href="${ctx}/report/edit?date=${dateText}&amp;month=${prevMonth}">
                                <svg class="i" aria-hidden="true"><use href="#i-left"/></svg>
                            </a>
                            <span class="cal__title">${monthText}</span>
                            <a class="cal__nav-btn" aria-label="下个月"
                               href="${ctx}/report/edit?date=${dateText}&amp;month=${nextMonth}">
                                <svg class="i" aria-hidden="true"><use href="#i-right"/></svg>
                            </a>
                        </div>
                        <a class="cal__today" href="${ctx}/report/edit">今天</a>
                    </header>

                    <div class="cal__week">
                        <span>一</span><span>二</span><span>三</span><span>四</span>
                        <span>五</span><span>六</span><span>日</span>
                    </div>

                    <div class="cal__grid">
                        <c:forEach var="d" items="${cells}">
                            <c:choose>
                                <c:when test="${not d.inMonth}">
                                    <span class="cal__blank"></span>
                                </c:when>
                                <c:when test="${d.future}">
                                    <button class="cell is-future ${d.workday ? '' : 'is-weekend'}"
                                            type="button" disabled>
                                        <span class="cell__num">${d.day}</span>
                                        <span class="cell__dots"><i class="dot dot--none"></i></span>
                                    </button>
                                </c:when>
                                <c:otherwise>
                                    <a class="cell ${d.dateText == dateText ? 'is-selected' : ''}
                                              ${d.today ? 'is-today' : ''}
                                              ${d.workday ? '' : 'is-weekend'}"
                                       href="${ctx}/report/edit?date=${d.dateText}">
                                        <span class="cell__num">${d.day}</span>
                                        <span class="cell__dots"><i class="dot dot--${d.dotType}"></i></span>
                                    </a>
                                </c:otherwise>
                            </c:choose>
                        </c:forEach>
                    </div>

                    <footer class="cal__legend">
                        <span class="legend__item"><i class="dot dot--done"></i>已提交</span>
                        <span class="legend__item"><i class="dot dot--draft"></i>草稿</span>
                        <span class="legend__item"><i class="dot dot--overdue"></i>逾期</span>
                        <span class="legend__stat">${submitted}/${workdays} 天</span>
                    </footer>
                </section>
            </div>

            <%-- ==================== 右侧表单 ==================== --%>
            <section class="panel">
                <header class="panel__head">
                    <div class="panel__title">
                        <h2>${dateLabel}</h2>
                        <span class="badge badge--${stateKey}">${stateLabel}</span>
                    </div>
                    <c:if test="${readonly}">
                        <c:choose>
                            <c:when test="${canWithdraw}">
                                <span class="panel__note">已提交的日报为只读，撤回后可重新编辑</span>
                            </c:when>
                            <c:otherwise>
                                <span class="panel__note">本周（${weekStart} ~ ${weekEnd}）之外已提交的日报只可查看，要改请联系负责人解锁</span>
                            </c:otherwise>
                        </c:choose>
                    </c:if>
                </header>

                <form class="panel__form" action="${ctx}/report/save" method="post"
                      autocomplete="off" data-once>
                    <input type="hidden" name="_token" value="${sessionScope.formToken}">
                    <input type="hidden" name="reportDate" value="${dateText}">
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
                        <label class="el-form-item__label"><span class="req">*</span>今日完成</label>
                        <div class="el-textarea">
                            <textarea class="el-textarea__inner" name="contentDone" rows="5"
                                      maxlength="4000" data-count="cntDone" required minlength="5"
                                      placeholder="今天完成了什么？尽量写清楚结果和影响"
                                      ${readonly ? 'disabled' : ''}><c:out value="${doneValue}"/></textarea>
                            <span class="el-input__count" id="cntDone"></span>
                        </div>
                    </div>

                    <div class="el-form-item">
                        <label class="el-form-item__label">明日计划</label>
                        <div class="el-textarea">
                            <textarea class="el-textarea__inner" name="contentPlan" rows="3"
                                      maxlength="4000" data-count="cntPlan"
                                      placeholder="明天准备推进什么"
                                      ${readonly ? 'disabled' : ''}><c:out value="${planValue}"/></textarea>
                            <span class="el-input__count" id="cntPlan"></span>
                        </div>
                    </div>

                    <div class="el-form-item">
                        <label class="el-form-item__label">工时（小时）</label>
                        <div class="el-input-number">
                            <input type="number" name="hours" step="0.5" min="0" max="24"
                                   value="${hoursValue}" ${readonly ? 'disabled' : ''}>
                        </div>
                    </div>

                    <section class="att">
                        <div class="att__head">
                            <h3>附件</h3>
                            <span class="att__hint">MVP 版本暂不开放上传</span>
                        </div>
                        <p class="att__empty">需要补充材料，请直接把链接或要点写在「今日完成」里</p>
                    </section>

                    <footer class="panel__foot">
                        <c:choose>
                            <c:when test="${readonly and canWithdraw}">
                                <button class="el-button btn--withdraw" type="submit"
                                        name="action" value="withdraw">撤回重填</button>
                            </c:when>
                            <c:when test="${readonly}">
                                <button class="el-button btn--withdraw" type="button" disabled
                                        title="只能撤回本周（${weekStart} ~ ${weekEnd}）内的日报，跨周修改请联系负责人解锁">撤回重填</button>
                            </c:when>
                            <c:otherwise>
                                <button class="el-button" type="submit" name="action" value="save">保存草稿</button>
                                <button class="el-button el-button--primary" type="submit"
                                        name="action" value="submit">提交日报</button>
                            </c:otherwise>
                        </c:choose>
                    </footer>
                </form>
            </section>

        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
