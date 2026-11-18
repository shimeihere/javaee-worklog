<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%-- 登录页：AuthFilter 白名单放行；未登录访问任何业务地址都会被重定向到这里
     版式：顶栏 / 左「日期 + 标语」+ 幽灵字 / 右表单 / 底部通栏，四段式。
     字体与后台完全一致（Inter + 苹方/雅黑），只有幽灵字保留衬线作为纹理。 --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · Worklog</title>
    <%-- pages.css 是原型页面骨架，app.css 是设计系统 + 覆盖层，必须后加载 --%>
    <link rel="stylesheet" href="${ctx}/css/pages.css">
    <link rel="stylesheet" href="${ctx}/css/app.css">
</head>
<body class="lg-body">

<div class="pg-login lgs">

    <header class="lgs-top">
        <span class="lgs-logo">Worklog</span>
    </header>

    <main class="lgs-main">

        <%-- 左：日期 + 功能化标语，压在一枚几乎融进纸面的 Times 幽灵字上 --%>
        <section class="lgs-brand">
            <span class="lgs-ghost" aria-hidden="true">worklog</span>
            <div class="lgs-pitch">
                <p class="lgs-date">
                    <c:out value="${todayLabel}"/><span class="lgs-sep" aria-hidden="true">·</span><time
                        class="lgs-clock" id="lgsClock">--:--:--</time>
                </p>
                <p class="lgs-claim">把工作说清楚，<br>让进度<em>一目了然</em>。</p>
            </div>
        </section>

        <%-- 右：表单，360px 宽，整块在栏内垂直居中 --%>
        <section class="lgs-panel">
            <form class="lgs-form" action="${ctx}/login" method="post" autocomplete="on">
                <p class="lgs-eyebrow">Sign in</p>
                <h1 class="lgs-h1">欢迎回来</h1>

                <c:if test="${not empty error}">
                    <p class="lgs-error" role="alert">
                        <span class="lgs-error-mark"></span>${fn:escapeXml(error)}
                    </p>
                </c:if>

                <div class="lgs-field">
                    <label class="lgs-label" for="username">企业账号</label>
                    <input class="lgs-input" type="text" id="username" name="username"
                           value="${fn:escapeXml(username)}" placeholder="例如 wangfan"
                           autocomplete="username" required autofocus>
                </div>

                <div class="lgs-field">
                    <label class="lgs-label" for="password">密码</label>
                    <input class="lgs-input" type="password" id="password" name="password"
                           placeholder="请输入密码" autocomplete="current-password" required>
                </div>

                <div class="lgs-meta">
                    <a class="lgs-meta__link" href="#" data-reset-open>忘记密码</a>
                    <a class="lgs-meta__link" href="${ctx}/apply">申请企业账号</a>
                </div>

                <button class="lgs-btn" type="submit">登录</button>
            </form>
        </section>
    </main>

    <footer class="lgs-bottom">
        <span>v1.0 · MVP</span>
    </footer>

    <%-- 找回密码：原生 dialog，无 JS 也能降级成整页提交到 /apply
         放在 .pg-login 内部是为了继承设计令牌（--lgs-*）并命中 .pg-login .lgs-dialog 的样式；
         它是 top-layer 元素，不会占布局位置 --%>
    <dialog class="lgs-dialog" id="resetDialog" aria-labelledby="resetTitle">
        <form class="lgs-dialog__body" action="${ctx}/apply" method="post" data-reset-form>
            <input type="hidden" name="_token" value="${sessionScope.formToken}">
            <input type="hidden" name="kind" value="RESET">

            <p class="lgs-eyebrow">Password</p>
            <h2 class="lgs-dialog__title" id="resetTitle">找回密码</h2>
            <p class="lgs-dialog__text">
                账号不开放自助重置。填上你的企业账号提交后，系统管理员会在消息中心收到这条申请，
                核验身份后把密码重置为初始密码并告知你。
            </p>

            <div class="lgs-field" data-reset-field>
                <label class="lgs-label" for="resetUsername">企业账号</label>
                <input class="lgs-input" type="text" id="resetUsername" name="username"
                       placeholder="例如 wangfan" maxlength="32" required>
            </div>

            <div class="lgs-field" data-reset-field>
                <label class="lgs-label" for="resetContact">联系方式（选填）</label>
                <input class="lgs-input" type="text" id="resetContact" name="contact"
                       placeholder="手机号 / 邮箱，方便管理员回你" maxlength="64">
            </div>

            <p class="lgs-dialog__err" data-reset-err hidden></p>
            <p class="lgs-dialog__ok" data-reset-ok hidden></p>

            <div class="lgs-dialog__foot">
                <button class="lgs-btn lgs-btn--ghost lgs-btn--sm" type="button" data-dialog-close>取消</button>
                <button class="lgs-btn lgs-btn--sm" type="submit" data-reset-submit>提交申请</button>
            </div>
        </form>
    </dialog>
</div>

<script src="${ctx}/js/login.js" defer></script>

</body>
</html>
