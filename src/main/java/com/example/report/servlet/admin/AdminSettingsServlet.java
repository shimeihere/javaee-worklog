package com.example.report.servlet.admin;

import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 系统设置的统一入口：菜单点「系统设置」进这里，按 tab 转到对应的维护页。
 *
 * 四个 tab 各自是独立的 Servlet（/admin/depts、/admin/users、/admin/projects、/admin/audit），
 * 这里只做一次 302，好处是每个页面的表单 action 仍然指向自己的地址，
 * POST 之后不会因为多了个 tab 参数而回错页面。
 */
public class AdminSettingsServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String tab = Web.str(req, "tab");
        String target;
        if ("user".equals(tab)) {
            target = "/admin/users";
        } else if ("project".equals(tab)) {
            target = "/admin/projects";
        } else if ("audit".equals(tab)) {
            target = "/admin/audit";
        } else {
            target = "/admin/depts";
        }
        redirect(req, resp, target);
    }
}
