package com.example.report.servlet.report;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.ProjectDao;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;

/**
 * 日报的写入口：保存草稿 / 直接提交 / 撤回 / 删除草稿。
 *
 * 防并发重复提交的两道保险：
 *   1. FormTokenFilter 的一次性令牌挡掉"连点两次/刷新重发"；
 *   2. 这里的 UPDATE ... WHERE status = 0 用受影响行数判断，已被提交过就返回 0 -> 提示且不改数据。
 *
 * 提交走 executeInTransaction：先确保记录存在（INSERT），再 UPDATE 置状态，
 * 两条 SQL 在同一个事务里，任何一步失败都整体回滚。
 */
public class ReportSaveServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DailyReportDao reportDao = new DailyReportDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        long userId = user.getId().longValue();
        String action = Web.str(req, "action");
        if (action == null) {
            action = "save";
        }

        // ---------- 撤回 / 删除只需要 id ----------
        if ("withdraw".equals(action) || "delete".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id == null) {
                redirect(req, resp, "/report/edit?msg=notfound");
                return;
            }
            DailyReport target = reportDao.findById(id.longValue());
            String backDate = target == null ? DateUtils.today().toString() : target.getReportDate().toString();

            // 撤回窗口只开本周（周一 ~ 周日）：跨周的日报已经进过汇总、催报名单和月报，
            // 允许自己撤回就等于允许追溯改写已发布的统计。要改走管理员「日报解锁」，那条路会留审计。
            if ("withdraw".equals(action) && target != null && target.isSubmitted()
                    && !inWithdrawWindow(target.getReportDate().toLocalDate())) {
                redirect(req, resp, "mine".equals(Web.str(req, "back"))
                        ? "/mine?tab=daily&msg=weeklocked#records"
                        : "/report/edit?date=" + backDate + "&msg=weeklocked");
                return;
            }

            int rows = "withdraw".equals(action)
                    ? reportDao.withdraw(id.longValue(), userId)
                    : reportDao.deleteDraft(id.longValue(), userId);
            // 从「我的看板」的记录区点撤回/删除时，回到那一块，不要把人甩进编辑页
            if ("mine".equals(Web.str(req, "back"))) {
                // flash 的编码和动作名不是一对一：delete -> deleted，withdraw -> withdrawn
                String flash = rows > 0
                        ? ("delete".equals(action) ? "deleted" : "withdrawn")
                        : "locked";
                redirect(req, resp, "/mine?tab=daily&msg=" + flash + "#records");
                return;
            }
            redirect(req, resp, "/report/edit?date=" + backDate + "&msg=" + (rows > 0 ? action : "locked"));
            return;
        }

        // ---------- 保存 / 提交：先校验 ----------
        String dateText = Web.str(req, "reportDate");
        Date date = DateUtils.parse(dateText);
        String done = Web.str(req, "contentDone");
        String plan = Web.str(req, "contentPlan");
        double hours = Web.dbl(req, "hours", 0);
        Long projectId = Web.lng(req, "projectId");

        String error = validate(date, done, plan, hours);
        if (projectId != null && !projectDao.existsInScope(projectId.longValue(), user.getDeptId(), user.getId())) {
            error = "所选项目不在你的可选范围内";
        }
        if (error != null) {
            // 校验失败：把用户填的内容原样带回页面，不能让他重敲一遍
            ReportFormSupport.prepare(req, user, date == null ? DateUtils.today() : date.toLocalDate(),
                    java.time.YearMonth.from(date == null ? DateUtils.today() : date.toLocalDate()));
            req.setAttribute("error", error);
            req.setAttribute("doneValue", done);
            req.setAttribute("planValue", plan);
            req.setAttribute("hoursValue", Double.valueOf(hours));
            req.setAttribute("projectIdValue", projectId);
            forward(req, resp, "report/edit.jsp");
            return;
        }

        final long uid = userId;
        final Date finalDate = date;
        final Long finalProject = projectId;
        final String finalDone = done;
        final String finalPlan = plan;
        final double finalHours = hours;
        final boolean submit = "submit".equals(action);

        Boolean ok = reportDao.executeInTransaction(() -> {
            DailyReport existing = reportDao.findByUserAndDate(uid, finalDate);
            if (existing == null) {
                DailyReport r = new DailyReport();
                r.setUserId(Long.valueOf(uid));
                r.setProjectId(finalProject);
                r.setReportDate(finalDate);
                r.setContentDone(finalDone);
                r.setContentPlan(finalPlan);
                r.setHours(finalHours);
                r.setStatus(submit ? DailyReport.STATUS_SUBMITTED : DailyReport.STATUS_DRAFT);
                reportDao.insert(r);
                return Boolean.TRUE;
            }
            if (existing.isSubmitted()) {
                return Boolean.FALSE;   // 已提交过，事务直接回滚（什么也没写）
            }
            int rows = submit
                    ? reportDao.submitWithContent(existing.getId().longValue(), uid, finalProject,
                            finalDone, finalPlan, finalHours)
                    : reportDao.updateDraft(existing.getId().longValue(), uid, finalProject,
                            finalDone, finalPlan, finalHours);
            return Boolean.valueOf(rows > 0);
        });

        if (ok == null || !ok.booleanValue()) {
            redirect(req, resp, "/report/edit?date=" + date + "&msg=locked");
            return;
        }
        redirect(req, resp, "/report/edit?date=" + date + "&msg=" + (submit ? "submitted" : "saved"));
    }

    /** 校验规则集中一处：日期必填且不能填未来、工时 0~24、内容至少 5 字。 */
    private String validate(Date date, String done, String plan, double hours) {
        if (date == null) {
            return "请选择上报日期";
        }
        if (date.toLocalDate().isAfter(DateUtils.today())) {
            return "不能填报未来的日期";
        }        if (Web.blank(done) || done.length() < 5) {
            return "今日完成内容至少写 5 个字";
        }
        if (done.length() > 4000) {
            return "今日完成内容不能超过 4000 字";
        }
        if (plan != null && plan.length() > 4000) {
            return "明日计划不能超过 4000 字";
        }
        if (hours < 0 || hours > 24) {
            return "工时必须在 0 ~ 24 小时之间";
        }
        return null;
    }

    /** 撤回窗口：本周一 ~ 本周日。窗口外只能由管理员在审计页解锁。 */
    static boolean inWithdrawWindow(LocalDate day) {
        return DateUtils.inCurrentWeek(day);
    }
}
