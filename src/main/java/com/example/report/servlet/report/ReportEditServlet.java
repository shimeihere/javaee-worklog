package com.example.report.servlet.report;

import com.example.report.dao.DailyReportDao;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.time.YearMonth;

/**
 * 日报填报页（左侧日历 + 右侧表单）。
 *
 * 参数：
 *   /report/edit              今天
 *   /report/edit?date=xxx     指定日期（点日历格子、补填历史都走这里）
 *   /report/edit?id=xx        某条日报（带 user_id 校验，改 URL 拿不到别人的）
 *   /report/edit?month=yyyy-MM 只翻日历月份，不换选中日期
 */
public class ReportEditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DailyReportDao reportDao = new DailyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        long userId = user.getId().longValue();
        DailyReport report = null;

        Long id = Web.lng(req, "id");
        if (id != null) {
            report = reportDao.findById(id.longValue());
            if (report == null || report.getUserId().longValue() != userId) {
                redirect(req, resp, "/report/edit?msg=notfound");
                return;
            }
        }

        Date date;
        if (report != null) {
            date = report.getReportDate();
        } else {
            date = Web.str(req, "date") == null ? DateUtils.toSqlDate(DateUtils.today())
                    : DateUtils.parse(Web.str(req, "date"));
            if (date == null) {
                redirect(req, resp, "/report/edit?msg=baddate");
                return;
            }
            if (date.toLocalDate().isAfter(DateUtils.today())) {
                redirect(req, resp, "/report/edit?msg=future");
                return;
            }
        }

        // 日历显示的月份：优先 ?month=，否则跟着选中日期走
        YearMonth month;
        String monthText = Web.str(req, "month");
        try {
            month = monthText == null ? YearMonth.from(date.toLocalDate()) : YearMonth.parse(monthText);
        } catch (Exception e) {
            month = YearMonth.from(date.toLocalDate());
        }

        ReportFormSupport.prepare(req, user, date.toLocalDate(), month);
        forward(req, resp, "report/edit.jsp");
    }
}
