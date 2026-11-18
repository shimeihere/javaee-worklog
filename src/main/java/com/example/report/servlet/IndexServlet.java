package com.example.report.servlet;

import com.example.report.entity.User;
import com.example.report.util.RoleRouter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 首页分流：已登录按角色二次跳转，未登录回登录页。 */
public class IndexServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        if (user == null) {
            redirect(req, resp, "/login.jsp");
            return;
        }
        redirect(req, resp, RoleRouter.home(user));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
