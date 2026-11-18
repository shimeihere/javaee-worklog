package com.example.report.servlet;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.StatsDao;
import com.example.report.dao.WeeklyReportDao;
import com.example.report.dto.CalendarDay;
import com.example.report.dto.Kpi;
import com.example.report.dto.ReportRow;
import com.example.report.dto.TimelineNode;
import com.example.report.dto.WeeklyRow;
import com.example.report.entity.DailyReport;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;
import com.example.report.util.Rhythm;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 我的看板（/mine）：员工视角的个人数据页。
 *
 * 和 /board 的分工是本页存在的理由：
 *   /board 看「组织」——全公司或本部门的提交率、排行，越权口径由 deptScope 控制；
 *   /mine  看「自己」——我参与的项目还剩几天、我自己的日报周报。
 * 员工没有组织级权限，但需要知道自己的项目进度，所以给一个只读自己数据的页面，
 * 而不是把 /board 的权限放给员工 —— 那等于把全公司排行一起给了。
 *
 * 页面主体是「项目时间线」：横向可拖拽的轴，节点位置按「距今天数」排布。
 * 坐标全在 layout() 里算好，JSP 只把 left 拼进 style；前端 JS 只负责拖拽与滚轮，
 * 不参与布局 —— 断网或禁用 JS 时，整条时间线依旧完整可见。
 */
public class MyBoardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 时间轴卡片宽度，与 pages.css 里 .mtl-card 的 width 保持一致 */
    private static final int CARD_W = 268;
    /** 相邻节点的最小水平间距：卡片之间至少空 26px，不然上下交错也会顶到一起 */
    private static final int NODE_GAP = CARD_W + 26;
    /** 一天折算多少像素，跨度大的项目自然会拉得更开 */
    private static final int PX_PER_DAY = 3;
    /** 轴左端留白，保证「今天」节点不贴着容器边缘 */
    private static final int PAD_LEFT = 150;
    /** 项目节点离「今天」的最小距离：再近，节点旁那行日期就会被「今天」两个字压住 */
    private static final int MIN_FROM_TODAY = 92;
    /** 近 8 周的柱子 */
    private static final int WEEKS = 8;
    /** 个人统计的滚动窗口 */
    private static final int WINDOW_DAYS = 90;

    private final ProjectDao projectDao = new ProjectDao();
    private final DailyReportDao reportDao = new DailyReportDao();
    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();
    private final StatsDao statsDao = new StatsDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        // AuthFilter 的矩阵已经挡住高管与管理员，这里是兜底：
        // 不填日报的人进这一页只会看到四个 0，不如回工作台
        if (!user.isFiller()) {
            redirect(req, resp, "/workbench");
            return;
        }

        long userId = user.getId().longValue();
        LocalDate today = DateUtils.today();
        LocalDate monday = DateUtils.mondayOf(today);

        req.setAttribute("dateText", Web.todayLabel());
        req.setAttribute("todayDate", today.toString());
        req.setAttribute("greeting", greeting());

        // ---------- 我的项目与时间线 ----------
        List<Project> mine = projectDao.listMine(userId);
        Timeline layout = layout(mine);
        req.setAttribute("nodes", layout.nodes);
        req.setAttribute("axisWidth", Integer.valueOf(layout.width));
        req.setAttribute("todayX", Integer.valueOf(layout.todayX));
        req.setAttribute("projectCount", Integer.valueOf(mine.size()));

        // 最近到期：剩余天数最小的那个（没设完成日的不参与比较）
        Project nearest = null;
        int dueSoon = 0;
        for (Project p : mine) {
            if (p.getPlannedEndDate() == null) {
                continue;
            }
            if (p.getRemainingDays() >= 0 && p.getRemainingDays() <= 30) {
                dueSoon++;
            }
            if (nearest == null || p.getRemainingDays() < nearest.getRemainingDays()) {
                nearest = p;
            }
        }
        req.setAttribute("nearest", nearest);
        req.setAttribute("dueSoon", Integer.valueOf(dueSoon));
        req.setAttribute("heroSub", heroSub(mine, nearest));

        // ---------- 我的日报：近 8 周一次查回来 ----------
        LocalDate windowStart = monday.minusWeeks(WEEKS - 1L);
        List<DailyReport> rows = reportDao.listRange(userId,
                DateUtils.toSqlDate(windowStart), DateUtils.toSqlDate(today));

        List<DailyReport> thisWeek = new ArrayList<DailyReport>();
        for (DailyReport r : rows) {
            if (!r.getReportDate().toLocalDate().isBefore(monday)) {
                thisWeek.add(r);
            }
        }
        List<CalendarDay> weekDays = Rhythm.week(thisWeek, monday, today);
        int passed = Rhythm.passedWorkdays(monday, today);
        int done = 0;
        for (DailyReport r : thisWeek) {
            if (r.getStatus() == DailyReport.STATUS_SUBMITTED) {
                done++;
            }
        }
        req.setAttribute("weekDays", weekDays);
        req.setAttribute("weekSummary", done + "/" + passed + " 个工作日已提交");
        req.setAttribute("weekRate", Integer.valueOf(DateUtils.rate(done, passed)));
        req.setAttribute("weekBars", weeklyBars(rows, monday, today));

        // ---------- 近 90 天：日报篇数与工时 ----------
        LocalDate winFrom = today.minusDays(WINDOW_DAYS - 1L);
        Map<String, Object> stat = statsDao.userRange(userId,
                DateUtils.toSqlDate(winFrom), DateUtils.toSqlDate(today));
        req.setAttribute("stat", stat);
        req.setAttribute("windowDays", Integer.valueOf(WINDOW_DAYS));

        List<ReportRow> recent = reportDao.listByUser(userId, null);
        req.setAttribute("recentReports", head(recent, 5));

        // ---------- 我的周报 ----------
        List<WeeklyRow> weeklies = weeklyDao.listByUser(userId, null);
        req.setAttribute("recentWeeklies", head(weeklies, 4));
        int weeklySubmitted = 0;
        for (WeeklyRow w : weeklies) {
            if (w.isSubmitted() && w.getStartDate() != null
                    && !w.getStartDate().toLocalDate().isBefore(winFrom)) {
                weeklySubmitted++;
            }
        }
        req.setAttribute("weeklyCount", Integer.valueOf(weeklySubmitted));

        String latestWeekly = "这段时间还没写周报";
        if (!weeklies.isEmpty()) {
            WeeklyRow first = weeklies.get(0);
            latestWeekly = "最近一期 " + (first.getStartDate() == null ? "—"
                    : first.getStartDate().toString().substring(5))
                    + (first.isSubmitted() ? " 已提交" : " 还是草稿");
        }
        req.setAttribute("kpis", kpis(mine.size(), dueSoon, nearest, stat, weeklySubmitted, latestWeekly));
        forward(req, resp, "mine/index.jsp");
    }

    /** layout() 的产物：轴宽、今天节点位置、所有项目节点。 */
    private static final class Timeline {
        private final List<TimelineNode> nodes = new ArrayList<TimelineNode>();
        /** 轴宽只由最后一个节点算出；项目少时靠 CSS 的 min-width:100% 铺满容器，
         *  否则会凭空多出一截"看起来能滚、滚过去却是空的"的轴 */
        private int width = 0;
        private int todayX = PAD_LEFT;
    }

    /**
     * 时间轴布局：把「还剩几天」翻译成像素。
     *
     * 三条规则，缺一不可：
     *   1. 今天固定在 PAD_LEFT，未来的项目往右、超期的项目往左 —— 超期是真的"已经过去了"，
     *      画到右边会误导；
     *   2. 相邻节点至少隔 NODE_GAP：两个项目同期截止时按真实天数算会完全重叠，
     *      这里做一次「向右推挤」，保证卡片永远可读（轴因此不是严格等比，但趋势是对的）；
     *   3. 推挤后最左可能为负，整体平移回 PAD_LEFT 以内。
     */
    private Timeline layout(List<Project> projects) {
        Timeline t = new Timeline();
        int n = projects.size();
        if (n == 0) {
            return t;
        }

        // 以「今天」为界分两段排：超期项目从右往左推，未到期项目从左往右推。
        // 两条游标各自独立，跨过今天的那个节点还要额外让开 MIN_FROM_TODAY，
        // 否则最近的节点会贴在「今天」上，日期标签糊成一团。
        int[] x = new int[n];
        int overdue = 0;
        for (int i = 0; i < n; i++) {
            if (projects.get(i).getPlannedEndDate() != null && projects.get(i).getRemainingDays() < 0) {
                overdue++;
            }
        }

        // 超期段：从最靠右的一个开始往左排
        int cursor = -MIN_FROM_TODAY;
        for (int i = overdue - 1; i >= 0; i--) {
            int natural = projects.get(i).getRemainingDays() * PX_PER_DAY;
            x[i] = Math.min(natural, cursor);
            cursor = x[i] - NODE_GAP;
        }

        // 未到期段：从今天的右侧开始往右排
        int rightCursor = overdue > 0 ? Math.max(x[overdue - 1] + NODE_GAP, MIN_FROM_TODAY)
                : MIN_FROM_TODAY;
        for (int i = overdue; i < n; i++) {
            Project p = projects.get(i);
            // 没设计划完成日的排最后：不参与天数换算，跟着游标走
            int natural = p.getPlannedEndDate() == null ? rightCursor
                    : p.getRemainingDays() * PX_PER_DAY;
            x[i] = Math.max(natural, rightCursor);
            rightCursor = x[i] + NODE_GAP;
        }

        // 整体右移，让最靠左的节点也落在 PAD_LEFT 右边
        int min = 0;
        for (int i = 0; i < n; i++) {
            min = Math.min(min, x[i]);
        }
        int shift = PAD_LEFT - min;
        t.todayX = shift;

        int maxRight = 0;
        for (int i = 0; i < n; i++) {
            Project p = projects.get(i);
            TimelineNode node = new TimelineNode(p);
            node.setX(x[i] + shift);
            node.setLane(i % 2);
            node.setDayOffset(p.getPlannedEndDate() == null ? 0 : p.getRemainingDays());
            node.setMarkText(p.getPlannedEndDate() == null ? "未定"
                    : p.getPlannedEndDate().toString().substring(5));
            // 首尾卡片的左边界收敛在轴内，否则会被横向滚动容器裁掉
            node.setLeft(Math.max(node.getX() - CARD_W / 2, 8));
            t.nodes.add(node);
            maxRight = Math.max(maxRight, node.getX() + CARD_W / 2);
        }
        t.width = maxRight + 40;
        return t;
    }

    /**
     * 近 8 周的提交柱：一周一根，高度 = 已提交工作日 / 应提交工作日。
     * 本周只算到今天 —— 否则周三打开会看到一根"才 60% 就已经差了"的柱子。
     */
    private List<Map<String, Object>> weeklyBars(List<DailyReport> rows, LocalDate monday, LocalDate today) {
        List<Map<String, Object>> bars = new ArrayList<Map<String, Object>>();
        for (int w = WEEKS - 1; w >= 0; w--) {
            LocalDate ws = monday.minusWeeks(w);
            LocalDate we = (w == 0) ? today : ws.plusDays(4);
            int workdays = DateUtils.workdays(ws, we);
            int submitted = 0;
            for (DailyReport r : rows) {
                LocalDate d = r.getReportDate().toLocalDate();
                if (r.getStatus() == DailyReport.STATUS_SUBMITTED
                        && !d.isBefore(ws) && !d.isAfter(we)) {
                    submitted++;
                }
            }
            Map<String, Object> bar = new LinkedHashMap<String, Object>();
            bar.put("label", ws.getMonthValue() + "/" + ws.getDayOfMonth());
            bar.put("submitted", Integer.valueOf(submitted));
            bar.put("workdays", Integer.valueOf(workdays));
            bar.put("rate", Integer.valueOf(DateUtils.rate(submitted, workdays)));
            // 柱高最小 4%：全空的一周也要看得见"这周没交"，不能是一根看不见的线
            bar.put("height", Integer.valueOf(workdays == 0 ? 0
                    : Math.max((int) Math.round(submitted * 100.0 / workdays), 4)));
            bar.put("current", Boolean.valueOf(w == 0));
            bar.put("full", Boolean.valueOf(workdays > 0 && submitted >= workdays));
            bars.add(bar);
        }
        return bars;
    }

    private List<Kpi> kpis(int projectCount, int dueSoon, Project nearest, Map<String, Object> stat,
                           int weeklyCount, String latestWeekly) {
        List<Kpi> list = new ArrayList<Kpi>();

        list.add(new Kpi("在跟项目", String.valueOf(projectCount), "个",
                dueSoon == 0 ? "没有 30 天内到期的" : dueSoon + " 个 30 天内到期"));

        if (nearest == null) {
            list.add(new Kpi("最近截止", "—", "", "项目都还没设计划完成日"));
        } else {
            Kpi due = new Kpi("最近截止", String.valueOf(Math.abs(nearest.getRemainingDays())), "天",
                    (nearest.isOverdue() ? "「" : "「") + Web.brief(nearest.getProjectName(), 12)
                            + (nearest.isOverdue() ? "」已超期"
                            : "」计划 " + nearest.getPlannedEndDate().toString().substring(5) + " 完成"));
            if (nearest.isOverdue() || nearest.getRemainingDays() <= 7) {
                due.tone("warm");
            }
            list.add(due);
        }

        long submitted = ((Long) stat.get("submitted")).longValue();
        double hours = ((Double) stat.get("hours")).doubleValue();
        list.add(new Kpi(WINDOW_DAYS + " 天日报", String.valueOf(submitted), "篇",
                "累计 " + trimHours(hours) + " h"));

        list.add(new Kpi(WINDOW_DAYS + " 天周报", String.valueOf(weeklyCount), "篇", latestWeekly));
        return list;
    }

    private String heroSub(List<Project> mine, Project nearest) {
        if (mine.isEmpty()) {
            return "你还没有参与任何项目，需要的话找管理员把你加进项目成员。";
        }
        if (nearest == null) {
            return "你在 " + mine.size() + " 个项目里，这些项目都还没定计划完成日。";
        }
        if (nearest.isOverdue()) {
            return "你在 " + mine.size() + " 个项目里，最近的一个已经超期 "
                    + Math.abs(nearest.getRemainingDays()) + " 天。";
        }
        return "你在 " + mine.size() + " 个项目里，最近的一个还有 "
                + nearest.getRemainingDays() + " 天到期。";
    }

    /** 1 位小数的工时文本，整数时不带 .0 */
    private String trimHours(double hours) {
        if (hours == Math.rint(hours)) {
            return String.valueOf((long) hours);
        }
        return String.format(Locale.ROOT, "%.1f", hours);
    }

    private <T> List<T> head(List<T> list, int limit) {
        return list.size() <= limit ? list : new ArrayList<T>(list.subList(0, limit));
    }

    private String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 6) {
            return "夜深了";
        }
        if (hour < 12) {
            return "早上好";
        }
        if (hour < 14) {
            return "中午好";
        }
        if (hour < 18) {
            return "下午好";
        }
        return "晚上好";
    }
}
