package com.example.report.servlet;

import com.example.report.dao.AuditDao;
import com.example.report.entity.AuditLog;
import com.example.report.entity.User;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 所有 Servlet 的基类：只放「每个页面都要做的事」，不放业务。
 *
 *   me()        取当前登录用户（session 里那个，绝不从请求参数取 —— 防越权第一原则）
 *   deptScope() 数据范围：部门负责人 = 本部门 id；高管/管理员 = null（全公司 / 系统）
 *   forward()   转发到 WEB-INF 下的 JSP（WEB-INF 外无法直接访问，只能转发，天然防止绕过 Servlet）
 *   redirect()  带上 contextPath 的 302，配合 POST-Redirect-GET，刷新不会重复提交
 *   audit()     写操作留痕
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 当前登录用户；未登录返回 null（正常流程里 AuthFilter 已经挡掉了）。 */
    protected User me(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute("loginUser");
        return value instanceof User ? (User) value : null;
    }

    /** 数据范围：负责人只能看本部门，其余（高管）看全公司。管理员不进业务模块。 */
    protected Long deptScope(User user) {
        if (user != null && user.isDeptLeader()) {
            return user.getDeptId();
        }
        return null;
    }

    protected void forward(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, resp);
    }

    /** @param path 以 / 开头的相对上下文路径，可带查询串 */
    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected boolean isPost(HttpServletRequest req) {
        return "POST".equalsIgnoreCase(req.getMethod());
    }

    /** 管理动作留痕：谁、做了什么、对谁、细节。 */
    protected void audit(HttpServletRequest req, String action, String targetType, Long targetId, String detail) {
        User user = me(req);
        AuditLog log = new AuditLog();
        log.setOperatorId(user == null ? null : user.getId());
        log.setOperatorName(user == null ? "系统" : user.getRealName());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        new AuditDao().insert(log);
    }

    /** 表单校验失败统一回到某个页面并带错误提示（不抛异常，避免 500 页面）。 */
    protected void fail(HttpServletRequest req, HttpServletResponse resp, String view, String error)
            throws ServletException, IOException {
        req.setAttribute("error", error);
        forward(req, resp, view);
    }
}
