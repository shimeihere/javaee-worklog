package com.example.report.servlet;

import com.example.report.dao.ProjectDao;
import com.example.report.dao.StatsDao;
import com.example.report.dto.StatItem;
import com.example.report.dto.SummaryRow;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据看板：环形提交率 + 近 7 日趋势折线 + 部门提交率对比 + 部门排行 + 项目周期追踪。
 *
 * 图表不引第三方库：坐标在服务端算好，页面用内联 SVG 画（
 * 折线的 points、面积图 path、柱子的 x/y/height 都是算完再输出的字符串），
 * 好处是刷新即出图、不闪白、答辩现场断网也能看。
 *
 * 时间口径跟原型一致：本周 / 上周 / 本月 / 近 30 天；
 * 趋势图固定只看最近 7 天（区间再长也只画 7 个点，否则折线挤成一团）。
 */
public class BoardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 折线图画布（viewBox 坐标，页面里等比缩放） */
    private static final double W = 660;
    private static final double H = 220;
    private static final double PAD_L = 34;
    /** 右边距要容得下最后一个日期标签的半宽，否则会被 viewBox 裁掉 */
    private static final double PAD_R = 30;
    private static final double PAD_T = 14;
    private static final double PAD_B = 26;

    /** 柱状图画布 */
    private static final double BW = 660;
    private static final double BH = 280;
    private static final double B_PAD_L = 42;
    private static final double B_PAD_R = 14;
    private static final double B_PAD_T = 18;
    private static final double B_PAD_B = 40;

    private final StatsDao statsDao = new StatsDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        Long scope = deptScope(user);
        LocalDate today = DateUtils.today();

        // 时间区间：week 本周 / last 上周 / month 本月 / d30 近 30 天
        String range = Web.str(req, "range");
        if (range == null) {
            range = "week";
        }
        LocalDate from;
        LocalDate to = today;
        String rangeLabel;
        if ("last".equals(range)) {
            from = today.minusWeeks(1).with(DayOfWeek.MONDAY);
            to = from.plusDays(6);
            rangeLabel = "上周";
        } else if ("month".equals(range)) {
            from = today.withDayOfMonth(1);
            rangeLabel = "本月";
        } else if ("d30".equals(range)) {
            from = today.minusDays(29);
            rangeLabel = "近 30 天";
        } else {
            range = "week";
            from = today.with(DayOfWeek.MONDAY);
            rangeLabel = "本周";
        }

        Date sqlFrom = DateUtils.toSqlDate(from);
        Date sqlTo = DateUtils.toSqlDate(to);
        Long projectFilter = Web.lng(req, "projectId");

        Map<String, Object> overview = statsDao.overview(sqlFrom, sqlTo, scope);
        int workdays = DateUtils.workdays(from, to);
        long fillers = statsDao.countFillers(scope);
        long submitted = ((Long) overview.get("submitted")).longValue();
        long expect = fillers * workdays;
        int submitRate = DateUtils.rate(submitted, expect);

        // ---- 部门维度：排行与柱状都用提交率，和原型口径一致 ----
        // deptScope 直接进 SQL，负责人拿不到别的部门
        List<SummaryRow> deptRank = statsDao.byDept(sqlFrom, sqlTo, workdays, scope, projectFilter);
        // byDept 的 SQL 是按工时排的，排行要看提交率，这里重排一次
        deptRank.sort((a, b) -> Integer.compare(b.getRate(), a.getRate()));
        int deptMaxRate = 0;
        for (SummaryRow row : deptRank) {
            if (row.getRate() > deptMaxRate) {
                deptMaxRate = row.getRate();
            }
        }
        req.setAttribute("deptRanking", deptRank);
        req.setAttribute("deptMaxRate", Integer.valueOf(deptMaxRate == 0 ? 1 : deptMaxRate));
        req.setAttribute("multiDept", Boolean.valueOf(deptRank.size() > 1));
        req.setAttribute("deptBars", bars(deptRank));
        req.setAttribute("barTicks", ticks(deptMaxRate));

        // ---- 趋势：固定最近 7 天 ----
        LocalDate t7 = today.minusDays(6);
        List<StatItem> trend = statsDao.trend(DateUtils.toSqlDate(t7), sqlTo, scope, projectFilter);
        req.setAttribute("linePoints", points(trend));
        req.setAttribute("lineArea", area(trend));
        req.setAttribute("lineDots", dots(trend));
        req.setAttribute("hasTrend", Boolean.valueOf(!trend.isEmpty()));

        // ---- 项目周期追踪：剩余天数最少的 4 个进行中项目 ----
        List<Project> cycle = new ArrayList<Project>();
        List<Project> all = scope == null ? projectDao.listAll() : projectDao.listByDept(scope.longValue());
        for (Project p : all) {
            if (p.getStatus() == 0 && cycle.size() < 4) {
                cycle.add(p);
            }
        }
        req.setAttribute("cycleProjects", cycle);

        req.setAttribute("range", range);
        req.setAttribute("rangeLabel", rangeLabel);
        req.setAttribute("rangeText", from + " ~ " + to);
        req.setAttribute("overview", overview);
        req.setAttribute("fillers", Long.valueOf(fillers));
        req.setAttribute("workdays", Integer.valueOf(workdays));
        req.setAttribute("submitRate", Integer.valueOf(submitRate));
        req.setAttribute("expect", Long.valueOf(expect));
        req.setAttribute("projects", scope == null ? projectDao.listAll() : projectDao.listByDept(scope.longValue()));
        req.setAttribute("projectFilter", projectFilter);
        req.setAttribute("scopeName", scope == null ? "全公司" : user.getDeptName());
        req.setAttribute("canView", Boolean.valueOf(user.canAnalyze()));
        forward(req, resp, "board/index.jsp");
    }

    /**
     * 柱状图的柱子：x 居中、height 按百分比换算成像素。
     * 数值都算好放 Map 里，JSP 只负责把属性拼到标签上。
     */
    private List<Map<String, Object>> bars(List<SummaryRow> rows) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        int n = rows.size();
        if (n == 0) {
            return list;
        }
        double usableW = BW - B_PAD_L - B_PAD_R;
        double slot = usableW / n;
        double barW = Math.min(18, slot * 0.34);
        double baseY = BH - B_PAD_B;
        int maxRate = 0;
        for (SummaryRow row : rows) {
            if (row.getRate() > maxRate) {
                maxRate = row.getRate();
            }
        }
        // 最大值的柱子占满绘图区，其余按比例
        double top = maxRate == 0 ? 0 : Math.min(maxRate, 100);
        for (int i = 0; i < n; i++) {
            SummaryRow row = rows.get(i);
            double cx = B_PAD_L + slot * i + slot / 2;
            double h = top == 0 ? 0 : (row.getRate() / top) * (BH - B_PAD_T - B_PAD_B);
            Map<String, Object> bar = new HashMap<String, Object>();
            bar.put("name", row.getName() == null ? "—" : row.getName());
            bar.put("rate", Integer.valueOf(row.getRate()));
            bar.put("x", Double.valueOf(cx - barW / 2));
            bar.put("cx", Double.valueOf(cx));
            bar.put("w", Double.valueOf(barW));
            bar.put("y", Double.valueOf(baseY - h));
            bar.put("h", Double.valueOf(h));
            bar.put("labelY", Double.valueOf(baseY - h - 8));
            bar.put("nameY", Double.valueOf(baseY + 18));
            bar.put("index", Integer.valueOf(i));
            list.add(bar);
        }
        return list;
    }

    /** 柱状图 y 轴刻度：0 / 中间值 / 最大值，三条虚线。 */
    private List<Map<String, Object>> ticks(int maxRate) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        int max = maxRate <= 0 ? 10 : maxRate;
        double baseY = BH - B_PAD_B;
        double usableH = BH - B_PAD_T - B_PAD_B;
        for (int i = 0; i <= 2; i++) {
            double ratio = i / 2.0;
            Map<String, Object> tick = new HashMap<String, Object>();
            tick.put("label", Integer.valueOf((int) Math.round(max * ratio)));
            tick.put("y", Double.valueOf(baseY - usableH * ratio));
            list.add(tick);
        }
        return list;
    }

    /** 折线的 points 串，y 轴固定 0~100%（提交率）。 */
    private String points(List<StatItem> trend) {
        StringBuilder sb = new StringBuilder();
        int n = trend.size();
        for (int i = 0; i < n; i++) {
            double x = x(i, n);
            double y = y(rateOf(trend.get(i)));
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(fmt(x)).append(',').append(fmt(y));
        }
        return sb.toString();
    }

    /** 面积图 path：折线 + 下边闭合。 */
    private String area(List<StatItem> trend) {
        if (trend.isEmpty()) {
            return "";
        }
        double bottom = H - PAD_B;
        return "M " + fmt(x(0, trend.size())) + "," + fmt(bottom)
                + " L " + points(trend).replace(" ", " L ")
                + " L " + fmt(x(trend.size() - 1, trend.size())) + "," + fmt(bottom) + " Z";
    }

    /** 每个点的坐标 + 文案，页面里画圈和 tooltip 标题用。 */
    private List<Map<String, Object>> dots(List<StatItem> trend) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        int n = trend.size();
        for (int i = 0; i < n; i++) {
            StatItem item = trend.get(i);
            int rate = rateOf(item);
            Map<String, Object> dot = new HashMap<String, Object>();
            dot.put("x", Double.valueOf(x(i, n)));
            dot.put("y", Double.valueOf(y(rate)));
            dot.put("rate", Integer.valueOf(rate));
            dot.put("label", item.getName());
            dot.put("text", item.getName() + " · " + rate + "% · " + item.getExtra());
            list.add(dot);
        }
        return list;
    }

    private int rateOf(StatItem item) {
        long total = item.getCount();
        if (total <= 0) {
            return 0;
        }
        return DateUtils.rate((long) item.getValue(), total);
    }

    private double x(int index, int count) {
        if (count <= 1) {
            return PAD_L;
        }
        return PAD_L + index * (W - PAD_L - PAD_R) / (count - 1);
    }

    private double y(int rate) {
        double usable = H - PAD_T - PAD_B;
        return PAD_T + (1 - rate / 100.0) * usable;
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
