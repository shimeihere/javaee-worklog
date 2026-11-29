package com.example.report.servlet.weekly;

import com.example.report.dao.ProjectDao;
import com.example.report.dao.WeeklyReportDao;
import com.example.report.dto.WeeklyRow;
import com.example.report.entity.User;
import com.example.report.entity.WeeklyReport;
import com.example.report.util.DateUtils;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 周报页面装配：左侧「按周列表」+ 右侧表单。
 *
 * 口径与原型一致：
 *   1. 一周恒为周一 ~ 周日，start_date 是唯一键；
 *   2. 列表按自然月切分，跨月的周归到「周一所在月」；
 *   3. 状态：已提交 / 草稿 / 逾期（整周都已过去且一条都没有）/ 未填。
 */
public final class WeeklyFormSupport {

    private WeeklyFormSupport() {
    }

    public static void prepare(HttpServletRequest req, User user, LocalDate monday, YearMonth viewMonth) {
        long userId = user.getId().longValue();
        WeeklyReportDao weeklyDao = new WeeklyReportDao();
        LocalDate today = DateUtils.today();
        LocalDate currentMonday = DateUtils.mondayOf(today);

        WeeklyReport report = weeklyDao.findByUserAndWeek(userId, DateUtils.toSqlDate(monday));

        if (viewMonth == null) {
            viewMonth = YearMonth.from(monday);
        }

        // 已有周报 -> 按 start_date 建索引，供左列表取状态
        Map<String, WeeklyRow> byStart = new HashMap<String, WeeklyRow>();
        for (WeeklyRow row : weeklyDao.listByUser(userId, null)) {
            byStart.put(row.getStartDate().toString(), row);
        }

        List<Map<String, Object>> weeks = new ArrayList<Map<String, Object>>();
        LocalDate firstDay = viewMonth.atDay(1);
        LocalDate lastDay = viewMonth.atEndOfMonth();
        for (LocalDate cursor = DateUtils.mondayOf(firstDay); !cursor.isAfter(lastDay); cursor = cursor.plusDays(7)) {
            LocalDate end = cursor.plusDays(6);
            WeeklyRow row = byStart.get(cursor.toString());

            String state;
            if (row != null && row.getStatus() == WeeklyReport.STATUS_SUBMITTED) {
                state = "done";
            } else if (row != null) {
                state = "draft";
            } else if (end.isBefore(today)) {
                state = "overdue";
            } else {
                state = "empty";
            }

            Map<String, Object> week = new HashMap<String, Object>();
            week.put("start", cursor.toString());
            week.put("end", end.toString());
            week.put("label", (cursor.getMonthValue()) + "/" + cursor.getDayOfMonth()
                    + " - " + end.getMonthValue() + "/" + end.getDayOfMonth());
            week.put("state", state);
            week.put("active", Boolean.valueOf(cursor.equals(monday)));
            week.put("current", Boolean.valueOf(cursor.equals(currentMonday)));
            weeks.add(week);
        }

        req.setAttribute("weeks", weeks);
        req.setAttribute("monthTitle", viewMonth.getYear() + " 年 " + viewMonth.getMonthValue() + " 月");
        req.setAttribute("monthValue", viewMonth.toString());
        req.setAttribute("prevMonth", viewMonth.minusMonths(1).toString());
        req.setAttribute("nextMonth", viewMonth.plusMonths(1).toString());

        req.setAttribute("report", report);
        req.setAttribute("reportId", report == null ? null : report.getId());
        req.setAttribute("mondayText", monday.toString());
        req.setAttribute("sundayText", monday.plusDays(6).toString());
        req.setAttribute("weekLabel", weekText(monday) + (monday.equals(currentMonday) ? " · 本周" : ""));

        int state = report == null ? -1 : report.getStatus();
        req.setAttribute("stateKey", state == 1 ? "done" : (state == 0 ? "draft" : "empty"));
        req.setAttribute("stateLabel", state == 1 ? "已提交" : (state == 0 ? "草稿" : "未填写"));
        // 已提交且落在「本周 + 上周」窗口内才允许撤回；页面据此渲染按钮或置灰
        req.setAttribute("canWithdraw", Boolean.valueOf(state == 1
                && !monday.isBefore(DateUtils.weeklyWithdrawFrom())));

        req.setAttribute("projectIdValue", report == null ? null : report.getProjectId());
        req.setAttribute("summaryValue", report == null ? "" : report.getSummary());
        req.setAttribute("planValue", report == null ? "" : report.getPlan());
        req.setAttribute("projects", new ProjectDao().listSelectable(user.getId(), user.getDeptId()));
    }

    /** "11/10 - 11/16"，与原型 week.label 相同格式。 */
    private static String weekText(LocalDate monday) {
        LocalDate sunday = monday.plusDays(6);
        return monday.getMonthValue() + "/" + monday.getDayOfMonth()
                + " - " + sunday.getMonthValue() + "/" + sunday.getDayOfMonth();
    }
}
