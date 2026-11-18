<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="个人中心"/>
<c:set var="activeMenu" value="profile"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<div class="pg-profile">
    <div class="profile">

        <header class="profile__head">
            <h1>个人中心</h1>
            <p>查看账号信息，或修改登录密码</p>
        </header>

        <section class="card info">
            <span class="info__avatar">${profile.initial}</span>

            <div class="info__body">
                <h2><c:out value="${empty profile.realName ? '—' : profile.realName}"/></h2>
                <p>
                    <c:out value="${empty profile.deptName ? '未分配部门' : profile.deptName}"/>
                    · ${profile.roleLabel}
                </p>
            </div>

            <dl class="info__grid">
                <div>
                    <dt>登录账号</dt>
                    <dd><c:out value="${profile.username}"/></dd>
                </div>
                <div>
                    <dt>真实姓名</dt>
                    <dd><c:out value="${empty profile.realName ? '—' : profile.realName}"/></dd>
                </div>
                <div>
                    <dt>所属部门</dt>
                    <dd><c:out value="${empty profile.deptName ? '—' : profile.deptName}"/></dd>
                </div>
                <div>
                    <dt>角色</dt>
                    <dd>${profile.roleLabel}</dd>
                </div>
            </dl>
        </section>

        <section class="card pwd">
            <header class="pwd__head">
                <h3>修改密码</h3>
                <span>修改后需要用新密码重新登录</span>
            </header>

            <form class="pwd__form" action="${ctx}/profile" method="post"
                  autocomplete="off" data-once>
                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                <input type="hidden" name="action" value="password">

                <div class="el-form-item">
                    <label class="el-form-item__label">原密码</label>
                    <div class="el-input">
                        <div class="el-input__wrapper">
                            <input class="el-input__inner" type="password" name="oldPassword"
                                   required autocomplete="current-password" maxlength="32">
                        </div>
                    </div>
                </div>

                <div class="el-form-item">
                    <label class="el-form-item__label">新密码</label>
                    <div class="el-input">
                        <div class="el-input__wrapper">
                            <input class="el-input__inner" type="password" name="newPassword"
                                   required autocomplete="new-password" minlength="6" maxlength="20">
                        </div>
                    </div>
                </div>

                <div class="el-form-item">
                    <label class="el-form-item__label">确认新密码</label>
                    <div class="el-input">
                        <div class="el-input__wrapper">
                            <input class="el-input__inner" type="password" name="confirmPassword"
                                   required autocomplete="new-password" minlength="6" maxlength="20">
                        </div>
                    </div>
                </div>

                <footer class="pwd__foot">
                    <button class="el-button el-button--primary" type="submit">保存新密码</button>
                </footer>
            </form>
        </section>

    </div>
</div>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
