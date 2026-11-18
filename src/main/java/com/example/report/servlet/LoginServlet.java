package com.example.report.servlet;

import com.example.report.dao.MessageDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.User;
import com.example.report.filter.FormTokenFilter;
import com.example.report.util.RoleRouter;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.UUID;

/**
 * 登录 Servlet。
 *
 * 安全点（都是课上要讲的）：
 *   1. 用户名 / 密码走 PreparedStatement，输入 ' or '1'='1 只是普通字符串；
 *   2. 「账号不存在」与「密码错误」返回同一句提示，不泄露账号是否存在；
 *   3. 登录成功先 invalidate() 旧会话再新建，防会话固定攻击；
 *   4. 密码字段用完立刻置 null，不进 session。
 */
public class LoginServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        if (user != null) {
            redirect(req, resp, RoleRouter.home(user));
            return;
        }
        showLogin(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String username = Web.str(req, "username");
        String password = Web.str(req, "password");

        if (Web.blank(username) || Web.blank(password)) {
            req.setAttribute("error", "请输入用户名和密码");
            req.setAttribute("username", username);
            showLogin(req, resp);
            return;
        }

        User user = userDao.findByUsername(username);
        if (user == null || !password.equals(user.getPassword())) {
            req.setAttribute("error", "用户名或密码错误");
            req.setAttribute("username", username);
            showLogin(req, resp);
            return;
        }
        if (user.getStatus() == User.STATUS_DISABLED) {
            req.setAttribute("error", "账号已被禁用，请联系系统管理员");
            req.setAttribute("username", username);
            showLogin(req, resp);
            return;
        }

        // 防会话固定：旧 session 一把废掉，再建新的
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        user.setPassword(null);                 // 密码不进 session
        session.setAttribute("loginUser", user);
        session.setAttribute("unreadCount",
                Long.valueOf(new MessageDao().countUnread(user.getId().longValue())));
        session.setMaxInactiveInterval(30 * 60);

        redirect(req, resp, RoleRouter.home(user));
    }

    /**
     * 登录页在 webapp 根目录（不在 WEB-INF/views 下），所以不能用 BaseServlet.forward
     * （那个方法固定拼 /WEB-INF/views/ 前缀）。
     */
    private void showLogin(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // 登录页上的「找回密码」弹窗要 POST 到 /apply，而 /login 被排除在令牌生成之外，
        // 这里补发一次，保证弹窗里的 hidden 域永远有值（否则第一次提交会被防重放过滤器挡成 403）
        HttpSession session = req.getSession();
        if (session.getAttribute(FormTokenFilter.SESSION_KEY) == null) {
            session.setAttribute(FormTokenFilter.SESSION_KEY, UUID.randomUUID().toString());
        }
        // 左栏那行「11月18日 · 周三」在服务端算，页面不依赖 JS 也有内容
        req.setAttribute("todayLabel", Web.todayLabel());
        req.getRequestDispatcher("/login.jsp").forward(req, resp);
    }
}
