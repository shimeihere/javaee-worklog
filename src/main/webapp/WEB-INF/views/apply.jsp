<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%-- 申请开通账号（公开页，AuthFilter 白名单）：
     与登录页同一套壳子 —— 顶栏 / 左「日期 + 标语」+ 幽灵字 / 右表单 / 底部通栏，
     字体也完全共用（Inter + 苹方/雅黑），只是表单从 2 个字段变成 4 个字段 + 一行理由，
     所以表单列放宽到 424。
     提交走 POST /apply（PRG，成功后 302 回 ?ok=1），刷新不会重复投递。--%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>申请开通账号 · Worklog</title>
    <link rel="stylesheet" href="${ctx}/css/pages.css">
    <link rel="stylesheet" href="${ctx}/css/app.css">
</head>
<body class="lg-body">

<div class="pg-login lgs lgs--apply">

    <header class="lgs-top">
        <span class="lgs-logo">Worklog</span>
    </header>

    <main class="lgs-main">

        <section class="lgs-brand">
            <span class="lgs-ghost" aria-hidden="true">worklog</span>
            <div class="lgs-pitch">
                <p class="lgs-date"><c:out value="${todayLabel}"/></p>
                <p class="lgs-claim">把工作说清楚，<br>让进度<em>一目了然</em>。</p>
            </div>
        </section>

        <section class="lgs-panel">

            <c:choose>
                <%-- 提交成功：表单整块换成回执，避免刷新重投 --%>
                <c:when test="${not empty ok}">
                    <div class="lgs-form lgs-form--apply lgs-done">
                        <p class="lgs-eyebrow">Submitted</p>
                        <h1 class="lgs-h1 lgs-h1--sm">申请已提交</h1>
                        <p class="lgs-done__text">
                            系统管理员的消息中心里已经收到这条申请。核验通过后，
                            会由管理员为你开通账号并告知初始密码。
                        </p>
                        <p class="lgs-done__text">
                            如果两个工作日仍没有回音，可以让所在部门的负责人代为转达。
                        </p>
                        <a class="lgs-btn lgs-btn--link lgs-btn--sm" href="${ctx}/login">返回登录</a>
                    </div>
                </c:when>

                <c:otherwise>
                    <form class="lgs-form lgs-form--apply" action="${ctx}/apply" method="post">
                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                        <input type="hidden" name="kind" value="APPLY">

                        <p class="lgs-eyebrow">Apply</p>
                        <h1 class="lgs-h1 lgs-h1--sm">申请开通账号</h1>
                        <p class="lgs-note">提交后进入管理员的消息中心，由人工核验开通；账号不开放自助注册。</p>

                        <c:if test="${not empty error}">
                            <p class="lgs-error" role="alert">
                                <span class="lgs-error-mark"></span><c:out value="${error}"/>
                            </p>
                        </c:if>

                        <div class="lgs-row2">
                            <div class="lgs-field">
                                <label class="lgs-label" for="realName">姓名</label>
                                <input class="lgs-input" type="text" id="realName" name="realName"
                                       value="${fn:escapeXml(param.realName)}" placeholder="张三"
                                       maxlength="32" required autofocus>
                            </div>
                            <div class="lgs-field">
                                <label class="lgs-label" for="contact">联系方式</label>
                                <input class="lgs-input" type="text" id="contact" name="contact"
                                       value="${fn:escapeXml(param.contact)}" placeholder="手机号 / 邮箱"
                                       maxlength="64" required>
                            </div>
                        </div>

                        <div class="lgs-row2">
                            <div class="lgs-field">
                                <label class="lgs-label" for="deptId">所属部门</label>
                                <select class="lgs-input lgs-select" id="deptId" name="deptId" required>
                                    <option value="">请选择</option>
                                    <c:forEach var="d" items="${depts}">
                                        <option value="${d.id}" ${param.deptId == d.id ? 'selected' : ''}>
                                            <c:out value="${d.deptName}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="lgs-field">
                                <label class="lgs-label" for="role">期望角色</label>
                                <select class="lgs-input lgs-select" id="role" name="role" required>
                                    <c:forEach var="r" items="${roleOptions}">
                                        <option value="${r[0]}" ${param.role == r[0] ? 'selected' : ''}>
                                            <c:out value="${r[1]}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                            </div>
                        </div>

                        <div class="lgs-field">
                            <label class="lgs-label" for="reason">申请理由</label>
                            <textarea class="lgs-input lgs-textarea" id="reason" name="reason" rows="3"
                                      maxlength="200" placeholder="入职时间、岗位，以及需要用到日报 / 周报 / 看板的哪部分"
                                      required>${fn:escapeXml(param.reason)}</textarea>
                        </div>

                        <button class="lgs-btn" type="submit">提交申请</button>
                        <p class="lgs-footnote">已有账号？<a class="lgs-link" href="${ctx}/login">返回登录</a></p>
                    </form>
                </c:otherwise>
            </c:choose>

        </section>
    </main>

    <footer class="lgs-bottom">
        <span>v1.0 · MVP</span>
    </footer>
</div>

</body>
</html>
