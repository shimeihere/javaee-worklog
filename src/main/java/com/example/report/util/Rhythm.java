package com.example.report.util;

import com.example.report.dto.CalendarDay;
import com.example.report.entity.DailyReport;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 「本周节奏」的七格：工作台和我的看板都要画，口径必须一致，所以抽出来。
 *
 * 状态判定顺序有讲究：
 *   已提交 > 休息日 > 逾期/缺失 > 今天 > 未来
 * 先判「已提交」是因为有人在周末补交，那格应该显示"已交"而不是"休息"；
 * 先判「休息日」是因为周末没交不算欠账，不能标成逾期。
 */
public final class Rhythm {

    private static final String[] LABELS = {"一", "二", "三", "四", "五", "六", "日"};

    private Rhythm() {
    }

    /**
     * @param rows   本周的日报（含草稿），用来判断每天交没交
     * @param monday 本周周一
     * @param today  今天
     */
    public static List<CalendarDay> week(List<DailyReport> rows, LocalDate monday, LocalDate today) {
        List<CalendarDay> days = new ArrayList<CalendarDay>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = monday.plusDays(i);
            CalendarDay cell = new CalendarDay();
            cell.setDay(d.getDayOfMonth());
            cell.setDateText(d.toString());
            cell.setLabel(LABELS[i]);
            cell.setToday(d.isEqual(today));
            cell.setWorkday(DateUtils.isWorkday(d));
            cell.setFuture(d.isAfter(today));

            DailyReport hit = null;
            for (DailyReport r : rows) {
                if (r.getReportDate().toLocalDate().equals(d)) {
                    hit = r;
                    break;
                }
            }
            if (hit != null && hit.getStatus() == DailyReport.STATUS_SUBMITTED) {
                cell.setState("done");
            } else if (!DateUtils.isWorkday(d)) {
                cell.setState("rest");
            } else if (d.isBefore(today)) {
                cell.setState(hit != null ? "overdue" : "missing");
            } else if (d.isEqual(today)) {
                cell.setState("today");
            } else {
                cell.setState("future");
            }
            days.add(cell);
        }
        return days;
    }

    /** 已经过去的工作日数（不含周末、不含未来），「3/4 个工作日已提交」的分母。 */
    public static int passedWorkdays(LocalDate monday, LocalDate today) {
        int passed = 0;
        for (int i = 0; i < 7; i++) {
            LocalDate d = monday.plusDays(i);
            if (!d.isAfter(today) && DateUtils.isWorkday(d)) {
                passed++;
            }
        }
        return passed;
    }
}
