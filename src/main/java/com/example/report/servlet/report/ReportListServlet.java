package com.example.report.servlet.report;

import com.example.report.dao.DailyReportDao;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 我的日报列表：全部 / 草稿 / 已提交。 */
public class ReportListServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DailyReportDao reportDao = new DailyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        long userId = user.getId().longValue();
        Integer status = null;
        String statusParam = req.getParameter("status");
        if (statusParam != null && !statusParam.isEmpty()) {
            status = Integer.valueOf("1".equals(statusParam) ? DailyReport.STATUS_SUBMITTED : DailyReport.STATUS_DRAFT);
        }

        req.setAttribute("rows", reportDao.listByUser(userId, status));
        req.setAttribute("status", status);
        req.setAttribute("draftCount", Long.valueOf(reportDao.countByStatus(userId, DailyReport.STATUS_DRAFT)));
        req.setAttribute("submittedCount", Long.valueOf(reportDao.countByStatus(userId, DailyReport.STATUS_SUBMITTED)));
        forward(req, resp, "report/list.jsp");
    }
}
