package com.example.report.servlet.weekly;

import com.example.report.dao.WeeklyReportDao;
import com.example.report.entity.User;
import com.example.report.entity.WeeklyReport;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * 填写 / 修改周报（一周一份，start_date 恒为周一）。
 *
 * 参数：
 *   /weekly/edit                 本周
 *   /weekly/edit?week=yyyy-MM-dd 指定周（任意一天，自动归到周一）
 *   /weekly/edit?id=xx           某条周报（带 user_id 校验，改 URL 拿不到别人的）
 *   /weekly/edit?month=yyyy-MM   只翻左侧月份列表，不换选中周
 */
public class WeeklyEditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        long userId = user.getId().longValue();
        WeeklyReport report = null;

        Long id = Web.lng(req, "id");
        LocalDate monday;
        if (id != null) {
            report = weeklyDao.findById(id.longValue());
            if (report == null || report.getUserId().longValue() != userId) {
                redirect(req, resp, "/weekly/edit?msg=notfound");
                return;
            }
            monday = report.getStartDate().toLocalDate();
        } else {
            String week = Web.str(req, "week");
            java.sql.Date parsed = week == null ? null : DateUtils.parse(week);
            LocalDate any = parsed == null ? DateUtils.today() : parsed.toLocalDate();
            if (any == null) {
                redirect(req, resp, "/weekly/edit?msg=baddate");
                return;
            }
            monday = DateUtils.mondayOf(any);
        }

        YearMonth viewMonth;
        String monthText = Web.str(req, "month");
        try {
            viewMonth = monthText == null ? YearMonth.from(monday) : YearMonth.parse(monthText);
        } catch (Exception e) {
            viewMonth = YearMonth.from(monday);
        }

        WeeklyFormSupport.prepare(req, user, monday, viewMonth);
        forward(req, resp, "weekly/edit.jsp");
    }
}
