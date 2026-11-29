package com.example.report.servlet.report;

import com.example.report.dao.DailyReportDao;
import com.example.report.dto.CalendarDay;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 日报日历：一月一格，颜色表示「已提交 / 草稿 / 逾期 / 未填」。
 * 逾期口径：工作日 + 已过去 + 没有已提交记录。
 */
public class ReportCalendarServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DailyReportDao reportDao = new DailyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        long userId = user.getId().longValue();
        LocalDate today = DateUtils.today();

        YearMonth month;
        String text = Web.str(req, "month");
        try {
            month = text == null ? YearMonth.from(today) : YearMonth.parse(text);
        } catch (Exception e) {
            month = YearMonth.from(today);
        }

        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        List<DailyReport> rows = reportDao.listRange(userId,
                DateUtils.toSqlDate(first), DateUtils.toSqlDate(last));

        Map<String, DailyReport> byDate = new HashMap<String, DailyReport>();
        for (DailyReport r : rows) {
            byDate.put(r.getReportDate().toString(), r);
        }

        List<CalendarDay> cells = new ArrayList<CalendarDay>();
        // 周一为一周第一天：前面补空白格
        int lead = first.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < lead; i++) {
            CalendarDay blank = new CalendarDay();
            blank.setInMonth(false);
            cells.add(blank);
        }

        int submitted = 0;
        int overdue = 0;
        int workdays = 0;
        double hours = 0;
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) {
            CalendarDay cell = new CalendarDay();
            cell.setDay(d.getDayOfMonth());
            cell.setDateText(d.toString());
            DailyReport r = byDate.get(d.toString());
            boolean workday = DateUtils.isWorkday(d);
            // 视图层要按「今天 / 周末 / 未来」上不同的样式，统一在这里算好，JSP 里不再写判断逻辑
            cell.setToday(d.isEqual(today));
            cell.setWorkday(workday);
            cell.setFuture(d.isAfter(today));
            // 应提交口径：只算"已经过去的工作日（含今天）"，未来的日子不该算逾期
            if (workday && !d.isAfter(today)) {
                workdays++;
            }
            if (r != null) {
                cell.setHours(r.getHours());
                cell.setReportId(r.getId());
                cell.setStatus(r.getStatus() == DailyReport.STATUS_SUBMITTED
                        ? CalendarDay.SUBMITTED : CalendarDay.DRAFT);
                if (r.getStatus() == DailyReport.STATUS_SUBMITTED) {
                    submitted++;
                }
                hours += r.getHours();
            } else if (workday && d.isBefore(today)) {
                cell.setStatus(CalendarDay.OVERDUE);
                overdue++;
            } else if (!workday || d.isAfter(today)) {
                cell.setStatus(CalendarDay.FUTURE);
            } else {
                cell.setStatus(CalendarDay.NONE);
            }
            cells.add(cell);
        }
        // 结尾补齐，保证最后一行也有 7 格
        while (cells.size() % 7 != 0) {
            CalendarDay blank = new CalendarDay();
            blank.setInMonth(false);
            cells.add(blank);
        }

        req.setAttribute("cells", cells);
        req.setAttribute("monthText", month.toString());
        req.setAttribute("prevMonth", month.minusMonths(1).toString());
        req.setAttribute("nextMonth", month.plusMonths(1).toString());
        req.setAttribute("submitted", Integer.valueOf(submitted));
        req.setAttribute("overdue", Integer.valueOf(overdue));
        req.setAttribute("workdays", Integer.valueOf(workdays));
        req.setAttribute("rate", Integer.valueOf(DateUtils.rate(submitted, workdays)));
        req.setAttribute("hours", Double.valueOf(hours));
        forward(req, resp, "report/calendar.jsp");
    }
}
