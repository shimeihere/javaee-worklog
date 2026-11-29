package com.example.report.servlet.report;

import com.example.report.servlet.BaseServlet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 旧地址 /report/list 的重定向器。
 *
 * 「日报记录」曾是一个独立菜单页，和「我的看板」里那块日报周报高度重复，
 * 现已撤掉、功能并入 /mine。这条路由只留一个 302：
 *   - 旧书签、旧文档里的链接不会 404；
 *   - 也不留第二套界面，避免两处各维护一份列表。
 *
 * 原来的 ?status=0/1 转成新页面的筛选参数，语义保持不变。
 */
public class ReportListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        StringBuilder to = new StringBuilder("/mine?tab=daily");
        String status = req.getParameter("status");
        if ("1".equals(status)) {
            to.append("&st=done");
        } else if (status != null && !status.isEmpty()) {
            to.append("&st=draft");
        }
        to.append("#records");
        redirect(req, resp, to.toString());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
