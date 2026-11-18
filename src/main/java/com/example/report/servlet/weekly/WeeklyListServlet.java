package com.example.report.servlet.weekly;

import com.example.report.dao.WeeklyReportDao;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 我的周报列表。 */
public class WeeklyListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        long userId = user.getId().longValue();
        Integer status = null;
        String statusParam = req.getParameter("status");
        if (statusParam != null && !statusParam.isEmpty()) {
            status = Integer.valueOf("1".equals(statusParam) ? 1 : 0);
        }
        req.setAttribute("rows", weeklyDao.listByUser(userId, status));
        req.setAttribute("status", status);
        req.setAttribute("draftCount", Long.valueOf(weeklyDao.countByUserAndStatus(userId, 0)));
        req.setAttribute("submittedCount", Long.valueOf(weeklyDao.countByUserAndStatus(userId, 1)));
        forward(req, resp, "weekly/list.jsp");
    }
}
