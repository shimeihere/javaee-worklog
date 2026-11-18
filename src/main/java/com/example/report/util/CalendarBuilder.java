package com.example.report.util;

import com.example.report.dao.DailyReportDao;
import com.example.report.dto.CalendarDay;
import com.example.report.entity.DailyReport;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 月历构造器：日报填报页左侧的日历、以及独立的日历页共用同一套口径。
 *
 * 口径（答辩要能讲）：
 *   1. 一周从周一开始，月初前面补空格子、月末后面补齐整行；
 *   2. 已提交 = status 1；草稿 = status 0；逾期 = 工作日 + 已过去 + 一条都没有；
 *   3. 未来的日子一律算 future，不参与「应提交」分母；
 *   4. 应提交工作日只统计「今天及以前」的工作日。
 */
public class CalendarBuilder {

    private CalendarBuilder() {
    }

    public static Map<String, Object> build(long userId, YearMonth month, DailyReportDao dao, LocalDate today) {
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        List<DailyReport> rows = dao.listRange(userId,
                DateUtils.toSqlDate(first), DateUtils.toSqlDate(last));

        Map<String, DailyReport> byDate = new HashMap<String, DailyReport>();
        for (DailyReport r : rows) {
            byDate.put(r.getReportDate().toString(), r);
        }

        List<CalendarDay> cells = new ArrayList<CalendarDay>();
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
            boolean workday = DateUtils.isWorkday(d);
            cell.setWorkday(workday);
            cell.setToday(d.isEqual(today));
            cell.setFuture(d.isAfter(today));

            DailyReport r = byDate.get(d.toString());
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
        while (cells.size() % 7 != 0) {
            CalendarDay blank = new CalendarDay();
            blank.setInMonth(false);
            cells.add(blank);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("cells", cells);
        result.put("monthText", month.getYear() + " 年 " + month.getMonthValue() + " 月");
        result.put("monthValue", month.toString());
        result.put("prevMonth", month.minusMonths(1).toString());
        result.put("nextMonth", month.plusMonths(1).toString());
        result.put("submitted", Integer.valueOf(submitted));
        result.put("overdue", Integer.valueOf(overdue));
        result.put("workdays", Integer.valueOf(workdays));
        result.put("hours", Double.valueOf(hours));
        return result;
    }
}
