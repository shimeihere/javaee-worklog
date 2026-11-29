package com.example.report.servlet.weekly;

import com.example.report.servlet.BaseServlet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 旧地址 /weekly/list 的重定向器。
 *
 * 周报列表和「我的看板」里的「我的周报」是同一份数据、同一套筛选，留着就是第二套界面，
 * 所以并进 /mine?tab=weekly，这条路由只负责把旧链接送过去。
 * 原来的 ?status=0/1 转成新页面的筛选参数，语义不变。
 */
public class WeeklyListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        StringBuilder to = new StringBuilder("/mine?tab=weekly");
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
