<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="用户管理"/>
<c:set var="pageSub" value="账号、角色、部门与状态；不提供物理删除，只禁用"/>
<c:set var="activeMenu" value="admin-user"/>
<%@ include file="/WEB-INF/views/common/head.jspf" %>

<%@ include file="/WEB-INF/views/admin/_settings_open.jspf" %>

<c:choose>
    <c:when test="${param.msg == 'created'}"><div class="alert alert-ok">账号已创建，初始密码 123456（可在新建时自定义）。</div></c:when>
    <c:when test="${param.msg == 'updated'}"><div class="alert alert-ok">账号信息已更新。</div></c:when>
    <c:when test="${param.msg == 'status'}"><div class="alert alert-ok">账号状态已更新：禁用后该账号立即无法登录，随时可以再启用。</div></c:when>
    <c:when test="${param.msg == 'reset'}"><div class="alert alert-ok">密码已重置为 123456。</div></c:when>
    <c:when test="${param.msg == 'err_dup'}"><div class="alert alert-error">这个登录账号已经被占用了。</div></c:when>
    <c:when test="${param.msg == 'err_username'}"><div class="alert alert-error">账号只能是 3 ~ 20 位字母、数字或下划线。</div></c:when>
    <c:when test="${param.msg == 'err_dept'}"><div class="alert alert-error">员工与部门负责人必须选择所属部门。</div></c:when>
    <c:when test="${param.msg == 'err_self'}"><div class="alert alert-error">不能把自己改成非管理员，也不能禁用自己。</div></c:when>
    <c:when test="${param.msg == 'err_param'}"><div class="alert alert-error">参数不完整，请检查必填项。</div></c:when>
    <c:when test="${param.msg == 'batch_empty'}"><div class="alert alert-error">没有读到任何内容，请先粘贴要导入的账号。</div></c:when>
    <c:when test="${param.msg == 'batch_too_many'}"><div class="alert alert-error">一次最多导入 500 行，请分批粘贴。</div></c:when>
</c:choose>

<%-- 批量导入结果：Servlet 放进 session，这里渲染完立刻清掉，刷新不会再出现 --%>
<c:set var="batch" value="${sessionScope.batchResult}"/>
<c:if test="${not empty batch}">
    <div class="alert ${batch.failCount == 0 ? 'alert-ok' : 'alert-info'} batch-result">
        <div class="batch-result__main">
            <b>批量导入完成：成功导入 ${batch.okCount} 条，失败 ${batch.failCount} 条<c:if test="${batch.failCount > 0}">（行号：${batch.failedLineText}）</c:if></b>
            <c:if test="${not empty batch.failures}">
                <ul class="batch-result__list">
                    <c:forEach var="f" items="${batch.failures}">
                        <li>
                            <span class="batch-result__line">第 ${f.line} 行</span>
                            <c:out value="${f.reason}"/>
                            <code><c:out value="${f.raw}"/></code>
                        </li>
                    </c:forEach>
                </ul>
            </c:if>
        </div>
    </div>
    <c:remove var="batchResult" scope="session"/>
</c:if>

<form class="card" method="get" action="${ctx}/admin/users" style="padding:16px 20px">
    <div class="toolbar" style="margin-bottom:0">
        <div class="filters">
            <input class="input input-inline" type="text" name="keyword" value="${fn:escapeXml(keyword)}" placeholder="账号 / 姓名">
            <select class="input input-inline" name="role">
                <option value="">全部角色</option>
                <option value="EMPLOYEE" ${role == 'EMPLOYEE' ? 'selected' : ''}>员工</option>
                <option value="DEPT_LEADER" ${role == 'DEPT_LEADER' ? 'selected' : ''}>部门负责人</option>
                <option value="EXECUTIVE" ${role == 'EXECUTIVE' ? 'selected' : ''}>高管</option>
                <option value="ADMIN" ${role == 'ADMIN' ? 'selected' : ''}>系统管理员</option>
            </select>
            <select class="input input-inline" name="deptId">
                <option value="">全部部门</option>
                <c:forEach var="d" items="${depts}">
                    <option value="${d.id}" ${deptId == d.id ? 'selected' : ''}><c:out value="${d.deptName}"/></option>
                </c:forEach>
            </select>
            <button class="btn btn-primary btn-sm" type="submit">筛选</button>
            <a class="btn btn-ghost btn-sm" href="${ctx}/admin/users">重置</a>
        </div>
        <div class="hint" style="margin:0">共 ${fn:length(rows)} 个账号 / 系统总计 ${totalUsers} 个</div>
    </div>
</form>

<div class="panel-wrap">
<details class="panel" ${empty editUser ? 'open' : ''}>
    <summary>新建账号</summary>
    <div class="panel-body">
        <form action="${ctx}/admin/users" method="post" autocomplete="off">
            <input type="hidden" name="_token" value="${sessionScope.formToken}">
            <input type="hidden" name="action" value="create">
            <div class="form-grid">
                <div>
                    <label class="label">登录账号</label>
                    <input class="input" type="text" name="username" placeholder="3~20 位字母数字">
                </div>
                <div>
                    <label class="label">真实姓名</label>
                    <input class="input" type="text" name="realName">
                </div>
                <div>
                    <label class="label">角色</label>
                    <select class="select" name="role">
                        <option value="EMPLOYEE">员工</option>
                        <option value="DEPT_LEADER">部门负责人</option>
                        <option value="EXECUTIVE">高管</option>
                        <option value="ADMIN">系统管理员</option>
                    </select>
                </div>
                <div>
                    <label class="label">所属部门（管理员 / 高管可不选）</label>
                    <select class="select" name="deptId">
                        <option value="">不指定</option>
                        <c:forEach var="d" items="${depts}">
                            <option value="${d.id}"><c:out value="${d.deptName}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <div>
                    <label class="label">初始密码（留空 = 123456）</label>
                    <input class="input" type="text" name="password" placeholder="123456">
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">创建账号</button>
                <span class="hint" style="margin:0">创建成功后对方可用该密码登录，首次登录建议自行修改。</span>
            </div>
        </form>
    </div>
</details>
<button class="btn btn-ghost btn-sm panel-wrap__tool" type="button" data-batch-open>
    <svg class="i" style="font-size:13px"><use href="#i-upload"/></svg>
    批量导入
</button>
</div>

<c:if test="${not empty editUser}">
    <details class="panel" open>
        <summary>编辑账号：<c:out value="${editUser.realName}"/>（${editUser.username}）</summary>
        <div class="panel-body">
            <form action="${ctx}/admin/users" method="post" autocomplete="off">
                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                <input type="hidden" name="action" value="update">
                <input type="hidden" name="id" value="${editUser.id}">
                <div class="form-grid">
                    <div>
                        <label class="label">登录账号（不可改）</label>
                        <input class="input" type="text" value="${editUser.username}" disabled>
                    </div>
                    <div>
                        <label class="label">真实姓名</label>
                        <input class="input" type="text" name="realName" value="${fn:escapeXml(editUser.realName)}">
                    </div>
                    <div>
                        <label class="label">角色</label>
                        <select class="select" name="role">
                            <option value="EMPLOYEE" ${editUser.role == 'EMPLOYEE' ? 'selected' : ''}>员工</option>
                            <option value="DEPT_LEADER" ${editUser.role == 'DEPT_LEADER' ? 'selected' : ''}>部门负责人</option>
                            <option value="EXECUTIVE" ${editUser.role == 'EXECUTIVE' ? 'selected' : ''}>高管</option>
                            <option value="ADMIN" ${editUser.role == 'ADMIN' ? 'selected' : ''}>系统管理员</option>
                        </select>
                    </div>
                    <div>
                        <label class="label">所属部门</label>
                        <select class="select" name="deptId">
                            <option value="">不指定</option>
                            <c:forEach var="d" items="${depts}">
                                <option value="${d.id}" ${editUser.deptId == d.id ? 'selected' : ''}>
                                    <c:out value="${d.deptName}"/>
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div>
                        <label class="label">账号状态</label>
                        <select class="select" name="status">
                            <option value="0" ${editUser.status == 0 ? 'selected' : ''}>正常</option>
                            <option value="1" ${editUser.status == 1 ? 'selected' : ''}>禁用</option>
                        </select>
                    </div>
                </div>
                <div class="form-actions">
                    <button class="btn btn-primary" type="submit">保存修改</button>
                    <a class="btn btn-ghost" href="${ctx}/admin/users">取消</a>
                </div>
            </form>

            <%-- 原先列表里的「禁用 / 启用 / 重置密码」全部收进这一条；
                 状态仍走上方「账号状态」下拉 + 保存，避免两个入口互相打架 --%>
            <div class="panel-extra">
                <span class="panel-extra__hint">
                    <b>重置密码</b>会恢复为 123456，历史日报不受影响；启用 / 禁用在上方「账号状态」里改
                </span>
                <div class="panel-extra__actions">
                    <form action="${ctx}/admin/users" method="post"
                          onsubmit="return confirm('把密码重置为 123456？')">
                        <input type="hidden" name="_token" value="${sessionScope.formToken}">
                        <input type="hidden" name="action" value="reset">
                        <input type="hidden" name="id" value="${editUser.id}">
                        <button class="btn btn-ghost btn-sm" type="submit">重置密码</button>
                    </form>
                </div>
            </div>
        </div>
    </details>
</c:if>

<div class="card">
    <table class="tbl">
        <thead>
        <tr>
            <th style="width:200px">账号 / 姓名</th>
            <th style="width:120px">角色</th>
            <th style="width:130px">部门</th>
            <th>参与项目</th>
            <th style="width:88px">状态</th>
            <th style="width:150px">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="u" items="${rows}">
            <tr>
                <td>
                    <div class="cell-main"><c:out value="${u.realName}"/></div>
                    <div class="cell-sub num">${u.username}</div>
                </td>
                <td><span class="tag tag-role"><c:out value="${u.roleLabel}"/></span></td>
                <td class="muted"><c:out value="${empty u.deptName ? '—' : u.deptName}"/></td>
                <td class="muted"><c:out value="${empty u.projectNames ? '—' : u.projectNames}"/></td>
                <td><span class="tag ${u.status == 0 ? 'tag-submitted' : 'tag-disabled'}">${u.statusLabel}</span></td>
                <td>
                    <div class="row-ops">
                        <a class="btn btn-ghost btn-sm" href="${ctx}/admin/users?editId=${u.id}">编辑</a>
                        <%-- 停用 / 启用在列表里就能点，不必进编辑弹窗翻下拉框；
                             自己的账号不给停用入口（后端 AuthFilter 之外还有一道自我保护） --%>
                        <c:if test="${u.id != sessionScope.loginUser.id}">
                            <form action="${ctx}/admin/users" method="post"
                                  onsubmit="return confirm('确定要${u.status == 0 ? '禁用' : '启用'}这个账号吗？');">
                                <input type="hidden" name="_token" value="${sessionScope.formToken}">
                                <input type="hidden" name="action" value="status">
                                <input type="hidden" name="id" value="${u.id}">
                                <input type="hidden" name="to" value="${u.status == 0 ? 1 : 0}">
                                <button type="submit" class="btn btn-ghost btn-sm${u.status == 0 ? ' btn-danger' : ''}">${u.status == 0 ? '禁用' : '启用'}</button>
                            </form>
                        </c:if>
                    </div>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    <c:if test="${empty rows}">
        <div class="empty"><b>没有匹配的账号</b>换个筛选条件试试。</div>
    </c:if>
</div>

<%-- 批量导入弹窗：原生 <dialog>（自带焦点陷阱与 Esc 关闭），宽 600px --%>
<dialog class="wl-dialog" id="batchDialog" aria-labelledby="batchTitle">
    <form class="wl-dialog__form" method="post" action="${ctx}/admin/users/batch" autocomplete="off">
        <input type="hidden" name="_token" value="${sessionScope.formToken}">

        <header class="wl-dialog__head">
            <div class="wl-dialog__titles">
                <h2 id="batchTitle">批量新增账号</h2>
                <p>每行一个用户，用英文逗号分隔四个字段：</p>
                <code class="wl-dialog__format">账号,姓名,角色(ADMIN/DEPT_LEADER/EXECUTIVE/EMPLOYEE),部门ID(例如:1)</code>
            </div>
            <button class="wl-modal__x" type="button" data-batch-close aria-label="关闭">
                <svg class="i"><use href="#i-close"/></svg>
            </button>
        </header>

        <div class="wl-dialog__body">
            <%-- 预置四行演示数据：前三行是员工 / 负责人，最后一行高管不填部门，正好覆盖两种规则 --%>
            <textarea class="wl-dialog__textarea" id="batchRows" name="rows" rows="10" spellcheck="false"
                      placeholder="每行一个用户，例如：&#10;zhaoyun,赵云,EMPLOYEE,2">zhaoyun,赵云,EMPLOYEE,2
sunshangxiang,孙尚香,EMPLOYEE,3
zhouyu,周瑜,DEPT_LEADER,4
guojia,郭嘉,EXECUTIVE,</textarea>
            <div class="wl-dialog__meta">
                <span id="batchCounter">已填入 0 行</span>
                <span>初始密码统一为 123456，导入后可直接用它登录</span>
            </div>
        </div>

        <footer class="wl-dialog__foot">
            <span class="wl-dialog__hint">格式错误或账号已存在的行会被跳过，导入结束后给出失败行号</span>
            <div class="wl-dialog__actions">
                <button class="btn btn-ghost" type="button" data-batch-close>取消</button>
                <button class="btn btn-primary" type="submit">开始导入</button>
            </div>
        </footer>
    </form>
</dialog>

<script src="${ctx}/js/users.js"></script>

<%@ include file="/WEB-INF/views/admin/_settings_close.jspf" %>

<%@ include file="/WEB-INF/views/common/foot.jspf" %>
