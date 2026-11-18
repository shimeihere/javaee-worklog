package com.example.report.util;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;

/**
 * 请求参数读取工具：把「空串当 null」「数字解析失败给默认值」这些脏活收敛到一处，
 * Servlet 里只关心业务分支，不再遍地 try-catch NumberFormatException。
 */
public final class Web {

    private static final String[] WEEK = {"一", "二", "三", "四", "五", "六", "日"};

    private Web() {
    }

    /**
     * 登录页左上角那行日期：「11月18日 · 周三」。
     * 和后台工作台顶部用的是同一种写法，服务端渲染，不依赖 JS。
     */
    public static String todayLabel() {
        LocalDate today = LocalDate.now();
        // 带年份：跨年复习 / 答辩在次年 1 月时，「11月18日」会让人分不清是哪一年
        return today.getYear() + "年" + today.getMonthValue() + "月" + today.getDayOfMonth() + "日 · 周"
                + WEEK[today.getDayOfWeek().getValue() - 1];
    }

    public static String str(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    public static Long lng(HttpServletRequest req, String name) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Long.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static long lng(HttpServletRequest req, String name, long def) {
        Long v = lng(req, name);
        return v == null ? def : v.longValue();
    }

    public static Integer integer(HttpServletRequest req, String name) {
        String v = str(req, name);
        if (v == null) {
            return null;
        }
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int integer(HttpServletRequest req, String name, int def) {
        Integer v = integer(req, name);
        return v == null ? def : v.intValue();
    }

    public static double dbl(HttpServletRequest req, String name, double def) {
        String v = str(req, name);
        if (v == null) {
            return def;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 列表页只要摘要：超长内容截断，避免一行把表格撑爆。 */
    public static String brief(String text, int max) {
        if (text == null) {
            return "";
        }
        String one = text.replace("\r", " ").replace("\n", " ").trim();
        return one.length() <= max ? one : one.substring(0, max) + "…";
    }
}
