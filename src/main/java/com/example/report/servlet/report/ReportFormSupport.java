package com.example.report.servlet.report;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.ProjectDao;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.util.CalendarBuilder;
import com.example.report.util.DateUtils;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

/**
 * 日报页面装配：GET 打开、校验失败回显、保存后跳回，三处都要同一份数据，
 * 抽成一个静态方法，避免三份代码各写一遍日历逻辑。
 */
public final class ReportFormSupport {

    private ReportFormSupport() {
    }

    public static void prepare(HttpServletRequest req, User user, LocalDate date, YearMonth month) {
        long userId = user.getId().longValue();
        DailyReportDao reportDao = new DailyReportDao();
        DailyReport report = reportDao.findByUserAndDate(userId, DateUtils.toSqlDate(date));
        LocalDate today = DateUtils.today();

        req.setAttribute("report", report);
        req.setAttribute("reportId", report == null ? null : report.getId());
        req.setAttribute("dateText", date.toString());
        req.setAttribute("dateLabel", date.getMonthValue() + " 月 " + date.getDayOfMonth() + " 日 · "
                + DateUtils.weekdayCN(date) + (date.equals(today) ? " · 今天" : ""));
        req.setAttribute("isToday", Boolean.valueOf(date.equals(today)));
        req.setAttribute("projects", new ProjectDao().listSelectable(user.getId(), user.getDeptId()));
        req.setAttribute("maxDate", today.toString());

        int state = report == null ? -1 : report.getStatus();
        req.setAttribute("stateKey", state == 1 ? "done" : (state == 0 ? "draft" : "empty"));
        req.setAttribute("stateLabel", state == 1 ? "已提交" : (state == 0 ? "草稿" : "未填写"));

        // 撤回窗口：本周一 ~ 本周日。跨周已提交的日报只给「查看」，要改得管理员解锁。
        LocalDate weekStart = DateUtils.mondayOf(today);
        LocalDate weekEnd = DateUtils.sundayOf(today);
        req.setAttribute("weekStart", weekStart.toString());
        req.setAttribute("weekEnd", weekEnd.toString());
        req.setAttribute("canWithdraw", Boolean.valueOf(state == 1
                && !date.isBefore(weekStart) && !date.isAfter(weekEnd)));

        // 表单初值：有记录就用记录里的，没有就留空
        req.setAttribute("projectIdValue", report == null ? null : report.getProjectId());
        req.setAttribute("doneValue", report == null ? "" : report.getContentDone());
        req.setAttribute("planValue", report == null ? "" : report.getContentPlan());
        req.setAttribute("hoursValue",
                Double.valueOf(report == null ? 0 : report.getHours()));

        if (month != null) {
            Map<String, Object> cal = CalendarBuilder.build(userId, month, reportDao, today);
            for (Map.Entry<String, Object> entry : cal.entrySet()) {
                req.setAttribute(entry.getKey(), entry.getValue());
            }
        }
    }
}
