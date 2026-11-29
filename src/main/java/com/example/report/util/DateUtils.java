package com.example.report.util;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;

/**
 * 日期工具：全站统一在这里算「周一起点 / 工作日天数 / 展示格式」，
 * 避免每个 Servlet 各写一套 Calendar 逻辑，口径不一致。
 */
public final class DateUtils {

    private DateUtils() {
    }

    /** 今天（服务器时区）。 */
    public static LocalDate today() {
        return LocalDate.now();
    }

    /** LocalDate -> java.sql.Date，用于 PreparedStatement。 */
    public static java.sql.Date toSqlDate(LocalDate date) {
        return date == null ? null : java.sql.Date.valueOf(date);
    }

    /** "yyyy-MM-dd" -> java.sql.Date；空串或非法格式返回 null（由调用方给出校验提示）。 */
    public static java.sql.Date parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return java.sql.Date.valueOf(text.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 统一展示格式 yyyy-MM-dd。 */
    public static String format(Date date) {
        return date == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    /** 统一展示格式 yyyy-MM-dd HH:mm。 */
    public static String formatTime(Timestamp time) {
        return time == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(time);
    }

    /** 周一作为一周起点（周日算本周最后一天）。 */
    public static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static LocalDate sundayOf(LocalDate date) {
        return mondayOf(date).plusDays(6);
    }

    /**
     * 周报撤回窗口的下界：上周一。
     *
     * <p>周报以「周一」为 start_date，一份周报天然在周末写；如果窗口只开「该周本身」，
     * 周日晚上提交、周一发现错字就改不了，等于 0 天窗口。所以给到「本周 + 上周」，
     * 即 start_date &gt;= 上周一 的周报可撤回，更早的只读。</p>
     */
    public static LocalDate weeklyWithdrawFrom() {
        return mondayOf(today()).minusWeeks(1);
    }

    /**
     * 是否落在本周（周一 ~ 周日）。
     * 日报的撤回窗口用它：本周内的已提交日报可以自己撤回重填，跨周只能管理员解锁。
     */
    public static boolean inCurrentWeek(LocalDate day) {
        if (day == null) {
            return false;
        }
        return !day.isBefore(mondayOf(today())) && !day.isAfter(sundayOf(today()));
    }

    public static LocalDate monthStart(LocalDate date) {
        return date.withDayOfMonth(1);
    }

    /** 含首尾的工作日天数（周末不计入应提交天数）。 */
    public static int workdays(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            return 0;
        }
        int days = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days++;
            }
        }
        return days;
    }

    public static boolean isWorkday(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    /** 周一/周二…… 给趋势图 X 轴用。 */
    public static String weekdayCN(LocalDate date) {
        switch (date.getDayOfWeek()) {
            case MONDAY: return "周一";
            case TUESDAY: return "周二";
            case WEDNESDAY: return "周三";
            case THURSDAY: return "周四";
            case FRIDAY: return "周五";
            case SATURDAY: return "周六";
            default: return "周日";
        }
    }

    /** "3 分钟前 / 2 小时前 / 昨天 18:20" 这类相对时间，消息中心用。 */
    public static String timeAgo(Timestamp time) {
        if (time == null) {
            return "";
        }
        long diff = System.currentTimeMillis() - time.getTime();
        if (diff < 60L * 1000) {
            return "刚刚";
        }
        if (diff < 3600L * 1000) {
            return (diff / (60L * 1000)) + " 分钟前";
        }
        if (diff < 24L * 3600 * 1000) {
            return (diff / (3600L * 1000)) + " 小时前";
        }
        if (diff < 48L * 3600 * 1000) {
            return "昨天 " + new SimpleDateFormat("HH:mm").format(time);
        }
        return new SimpleDateFormat("MM-dd HH:mm").format(time);
    }

    /** 百分比：0 分母返回 0，四舍五入到整数。 */
    public static int rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return 0;
        }
        int rate = (int) Math.round(numerator * 100.0 / denominator);
        // 周末也填报的人会出现"提交天数 > 应提交天数"，展示上封顶 100%
        return Math.min(rate, 100);
    }
}
