package com.example.report.servlet;

import com.example.report.dao.AuditDao;
import com.example.report.dao.DailyReportDao;
import com.example.report.dao.DepartmentDao;
import com.example.report.dao.MessageDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.StatsDao;
import com.example.report.dao.UserDao;
import com.example.report.dto.CalendarDay;
import com.example.report.dto.Kpi;
import com.example.report.dto.ReportRow;
import com.example.report.dto.UserRow;
import com.example.report.entity.DailyReport;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作台：登录后的「今天该干什么」。四个角色的页面结构完全不同：
 *
 *   员工   —— 本周节奏（7 个圆点）+ 快捷入口 + 我的最近提交
 *   负责人 —— 同上，KPI 换成团队口径，最近提交是部门的
 *   高管   —— 在管项目（立项天数 / 剩余天数）+ 竖排快捷入口
 *   管理员 —— 右上角四个行内指标 + 控制台 + 审计日志
 *
 * 页面只负责排版，所有数字在这里算好，口径写在每个 KPI 的 hint 里。
 */
public class WorkbenchServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private static final String[] WEEK_LABELS = {"一", "二", "三", "四", "五", "六", "日"};

    private final DailyReportDao reportDao = new DailyReportDao();
    private final StatsDao statsDao = new StatsDao();
    private final MessageDao messageDao = new MessageDao();
    private final ProjectDao projectDao = new ProjectDao();
    private final UserDao userDao = new UserDao();
    private final DepartmentDao deptDao = new DepartmentDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        if (user == null) {
            redirect(req, resp, "/login.jsp");
            return;
        }
        long userId = user.getId().longValue();
        LocalDate today = DateUtils.today();
        LocalDate monday = DateUtils.mondayOf(today);

        req.setAttribute("greeting", greeting());
        req.setAttribute("dateText", (today.getMonthValue()) + " 月 " + today.getDayOfMonth()
                + " 日 · " + DateUtils.weekdayCN(today));
        req.setAttribute("todayDate", today.toString());

        long unread = 0;
        long draftCount = 0;
        DailyReport todayReport = null;
        try {
            unread = messageDao.countUnread(userId);
            todayReport = reportDao.findByUserAndDate(userId, DateUtils.toSqlDate(today));
            draftCount = reportDao.countByStatus(userId, DailyReport.STATUS_DRAFT);
        } catch (RuntimeException ignored) {
            // 数据库抖动不应该让工作台整页 500
        }
        req.setAttribute("unreadMessages", Long.valueOf(unread));
        req.setAttribute("draftCount", Long.valueOf(draftCount));

        boolean todaySubmitted = todayReport != null && todayReport.getStatus() == DailyReport.STATUS_SUBMITTED;
        int todayStatus = todayReport == null ? -1 : todayReport.getStatus();

        // ---------- 本周节奏（员工 / 负责人） ----------
        int weekWorkdays = DateUtils.workdays(monday, today);
        long weekSubmitted = 0;
        int weekRate = 0;
        if (user.isFiller()) {
            weekSubmitted = reportDao.countSubmittedInRange(userId,
                    DateUtils.toSqlDate(monday), DateUtils.toSqlDate(today));
            weekRate = DateUtils.rate(weekSubmitted, weekWorkdays);
            req.setAttribute("weekDays", weekDays(userId, monday, today));
            // 已过去的工作日数（不含周末、不含未来）—— 本周节奏右上角的分母
            int passed = 0;
            for (int i = 0; i < 7; i++) {
                LocalDate d = monday.plusDays(i);
                if (!d.isAfter(today) && DateUtils.isWorkday(d)) {
                    passed++;
                }
            }
            int done = 0;
            List<DailyReport> rows = reportDao.listRange(userId,
                    DateUtils.toSqlDate(monday), DateUtils.toSqlDate(today));
            for (DailyReport r : rows) {
                if (r.getStatus() == DailyReport.STATUS_SUBMITTED) {
                    done++;
                }
            }
            req.setAttribute("weekSummary", done + "/" + passed + " 个工作日已提交");
        }

        // ---------- 分公司口径（负责人的部门范围 / 高管的公司范围） ----------
        if (user.isDeptLeader() || user.isExecutive()) {
            Long scope = deptScope(user);
            req.setAttribute("scopeDept", scope);
            long fillers = statsDao.countFillers(scope);
            long submittedToday = statsDao.submittedToday(scope);
            int teamRate = DateUtils.rate(submittedToday, fillers);
            List<UserRow> pending = statsDao.pendingToday(scope);

            req.setAttribute("teamRate", Integer.valueOf(teamRate));
            req.setAttribute("teamFillers", Long.valueOf(fillers));
            req.setAttribute("teamSubmittedToday", Long.valueOf(submittedToday));
            req.setAttribute("pendingList", pending);
            req.setAttribute("remindCount", Integer.valueOf(pending.size()));

            // 逾期人次：应提交人天 − 已提交条数；顺带算「较昨日」的差
            long overdue = statsDao.missingPersonDays(DateUtils.toSqlDate(monday), DateUtils.toSqlDate(today), scope);
            long overdueYesterday = statsDao.missingPersonDays(DateUtils.toSqlDate(monday),
                    DateUtils.toSqlDate(today.minusDays(1)), scope);
            req.setAttribute("overdueCount", Long.valueOf(overdue));
            req.setAttribute("overdueDelta", Long.valueOf(overdue - overdueYesterday));
        } else {
            req.setAttribute("overdueCount", Long.valueOf(0));
            req.setAttribute("overdueDelta", Long.valueOf(0));
        }

        // ---------- 各角色的 KPI ----------
        req.setAttribute("kpis", kpis(user, req, weekRate, weekSubmitted, weekWorkdays, unread, draftCount));

        // ---------- 问候副标题 ----------
        req.setAttribute("heroSub", heroSub(user, todayStatus, todaySubmitted, weekSubmitted, weekWorkdays));

        // ---------- 最近提交（员工 / 负责人） ----------
        if (user.isFiller()) {
            List<ReportRow> all = reportDao.listByUser(userId, null);
            List<ReportRow> recent = new ArrayList<ReportRow>();
            for (ReportRow row : all) {
                if (recent.size() >= 4) {
                    break;
                }
                recent.add(row);
            }
            req.setAttribute("recentReports", recent);
            req.setAttribute("todayReport", todayReport);
        }

        // ---------- 高管：在管项目 ----------
        if (user.isExecutive()) {
            req.setAttribute("projects", activeProjects(5));
            req.setAttribute("projectCount", Long.valueOf(projectDao.countAll()));
        }

        // ---------- 管理员：系统指标 + 控制台 + 审计日志 ----------
        if (user.isAdmin()) {
            req.setAttribute("totalUsers", Long.valueOf(userDao.countAll()));
            req.setAttribute("deptCount", Long.valueOf(deptDao.countAll()));
            req.setAttribute("projectCount", Long.valueOf(projectDao.countAll()));
            req.setAttribute("todayActive", Long.valueOf(statsDao.activeUsers(
                    DateUtils.toSqlDate(today), DateUtils.toSqlDate(today), null)));
            req.setAttribute("recentAudit", new AuditDao().list(null, null, 4));
        }

        forward(req, resp, "workbench/index.jsp");
    }

    /** 本周 7 天：状态口径与原型一致（已交 / 未交 / 逾期 / 今天 / 休息日 / 未到）。 */
    private List<CalendarDay> weekDays(long userId, LocalDate monday, LocalDate today) {
        List<DailyReport> rows = reportDao.listRange(userId,
                DateUtils.toSqlDate(monday), DateUtils.toSqlDate(monday.plusDays(6)));
        List<CalendarDay> days = new ArrayList<CalendarDay>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = monday.plusDays(i);
            CalendarDay cell = new CalendarDay();
            cell.setDay(d.getDayOfMonth());
            cell.setDateText(d.toString());
            cell.setLabel(WEEK_LABELS[i]);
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

    /** 在管项目：进行中 + 按剩余天数升序（没设完成日的排最后）。 */
    private List<Project> activeProjects(int limit) {
        List<Project> all = projectDao.listAll();
        List<Project> active = new ArrayList<Project>();
        for (Project p : all) {
            if (p.getStatus() == 0) {
                active.add(p);
            }
        }
        active.sort((a, b) -> {
            int av = a.getPlannedEndDate() == null ? 9999 : a.getRemainingDays();
            int bv = b.getPlannedEndDate() == null ? 9999 : b.getRemainingDays();
            return av - bv;
        });
        return active.size() > limit ? active.subList(0, limit) : active;
    }

    private List<Kpi> kpis(User user, HttpServletRequest req, int weekRate, long weekSubmitted,
                           int weekWorkdays, long unread, long draftCount) {
        List<Kpi> list = new ArrayList<Kpi>();

        if (user.isExecutive()) {
            long members = statsDao.countFillers(null);
            long submitted = statsDao.submittedToday(null);
            long overdue = ((Long) req.getAttribute("overdueCount")).longValue();
            long delta = ((Long) req.getAttribute("overdueDelta")).longValue();
            list.add(new Kpi("团队今日提交", String.valueOf(DateUtils.rate(submitted, members)), "%",
                    submitted + " / " + members + " 人已提交"));
            list.add(new Kpi("未读消息", String.valueOf(unread), "条",
                    unread > 0 ? "有新的催报或系统通知" : "消息都看完了"));
            list.add(new Kpi("公司项目", String.valueOf(projectDao.countAll()), "个", "全公司项目数"));
            Kpi late = new Kpi("全公司逾期", String.valueOf(overdue), "份",
                    delta < 0 ? "较昨日减少 " + (-delta) + " 份"
                            : (delta > 0 ? "较昨日增加 " + delta + " 份" : "与昨日持平"));
            if (overdue > 0) {
                late.tone("danger");
            }
            list.add(late);
            return list;
        }

        if (user.isDeptLeader()) {
            long members = ((Long) req.getAttribute("teamFillers")).longValue();
            long submitted = ((Long) req.getAttribute("teamSubmittedToday")).longValue();
            int remind = ((Integer) req.getAttribute("remindCount")).intValue();
            list.add(new Kpi("团队今日提交", String.valueOf(DateUtils.rate(submitted, members)), "%",
                    submitted + " / " + members + " 人已提交"));
            list.add(new Kpi("本周提交率", String.valueOf(weekRate), "%",
                    "已提交 " + weekSubmitted + "/" + weekWorkdays + " 个工作日"));
            Kpi remindKpi = new Kpi("今日未交", String.valueOf(remind), "人",
                    remind > 0 ? "点开看是谁还没交" : "今天全员已交");
            if (remind > 0) {
                remindKpi.tone("warm").dialog("pendingDialog");
            }
            list.add(remindKpi);
            list.add(new Kpi("未读消息", String.valueOf(unread), "条",
                    unread > 0 ? "有新的催报或系统通知" : "消息都看完了"));
            return list;
        }

        // 员工
        list.add(new Kpi("本周提交率", String.valueOf(weekRate), "%",
                "已提交 " + weekSubmitted + "/" + weekWorkdays + " 个工作日"));
        Kpi drafts = new Kpi("待提交草稿", String.valueOf(draftCount), "份",
                draftCount > 0 ? "有草稿未提交，建议尽快补全" : "没有堆积的草稿");
        if (draftCount > 0) {
            drafts.tone("warm");
        }
        list.add(drafts);
        list.add(new Kpi("未读消息", String.valueOf(unread), "条",
                unread > 0 ? "有新的催报或系统通知" : "消息都看完了"));
        long mine = projectDao.listSelectable(user.getId(), user.getDeptId()).size();
        list.add(new Kpi("我的项目", String.valueOf(mine), "个", "正在参与的项目数"));
        return list;
    }

    private String heroSub(User user, int todayStatus, boolean todaySubmitted,
                           long weekSubmitted, int weekWorkdays) {
        if (user.isAdmin()) {
            return "系统运行状态良好。请在这里完成日常管理配置。";
        }
        if (user.isExecutive()) {
            long members = statsDao.countFillers(null);
            long submitted = statsDao.submittedToday(null);
            return "全公司今天已有 " + submitted + " 人提交，提交率 " + DateUtils.rate(submitted, members) + "%";
        }
        if (todaySubmitted) {
            int remain = Math.max(weekWorkdays - (int) weekSubmitted, 0);
            return remain > 0
                    ? "今日日报已提交 · 本周还有 " + remain + " 个工作日待填"
                    : "今日日报已提交 · 本周工作日已全部完成";
        }
        return todayStatus == 0 ? "今日日报还是草稿，记得提交" : "今日日报还没开始写";
    }

    private String greeting() {
        int hour = java.time.LocalTime.now().getHour();
        if (hour < 5) {
            return "夜深了";
        }
        if (hour < 9) {
            return "早上好";
        }
        if (hour < 12) {
            return "上午好";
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
