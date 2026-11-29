package com.example.report.servlet.weekly;

import com.example.report.dao.ProjectDao;
import com.example.report.dao.WeeklyReportDao;
import com.example.report.entity.User;
import com.example.report.entity.WeeklyReport;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;

/** 周报写入口：保存草稿 / 提交 / 撤回。防重复提交逻辑与日报完全一致。 */
public class WeeklySaveServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        final long userId = user.getId().longValue();
        String action = Web.str(req, "action");
        if (action == null) {
            action = "save";
        }

        // ---------- 撤回 ----------
        if ("withdraw".equals(action)) {
            Long id = Web.lng(req, "id");
            WeeklyReport target = id == null ? null : weeklyDao.findById(id.longValue());
            String backWeek = target == null ? DateUtils.today().toString()
                    : target.getStartDate().toString();
            final boolean backMine = "mine".equals(Web.str(req, "back"));
            // 窗口 = 本周 + 上周。下界同时写进 SQL（DAO 层），页面上的置灰只是提示，不是防线。
            Date minStart = DateUtils.toSqlDate(DateUtils.weeklyWithdrawFrom());
            int rows = id == null ? 0 : weeklyDao.withdraw(id.longValue(), userId, minStart);
            if (rows > 0) {
                redirect(req, resp, backMine
                        ? "/mine?tab=weekly&msg=withdrawn#records"
                        : "/weekly/edit?week=" + backWeek + "&msg=withdrawn");
                return;
            }
            // 没撤成：区分「过了窗口」与「已不是可撤回状态」，提示文案不一样
            boolean outOfWindow = target != null
                    && target.getStatus() == WeeklyReport.STATUS_SUBMITTED
                    && target.getStartDate().toLocalDate().isBefore(DateUtils.weeklyWithdrawFrom());
            String msg = outOfWindow ? "weeklylocked" : "locked";
            redirect(req, resp, backMine
                    ? "/mine?tab=weekly&msg=" + msg + "#records"
                    : "/weekly/edit?week=" + backWeek + "&msg=" + msg);
            return;
        }

        // ---------- 保存 / 提交 ----------
        String weekText = Web.str(req, "week");
        Date weekDate = DateUtils.parse(weekText);
        LocalDate monday = DateUtils.mondayOf(weekDate == null ? DateUtils.today() : weekDate.toLocalDate());
        Date start = DateUtils.toSqlDate(monday);
        Date end = DateUtils.toSqlDate(monday.plusDays(6));
        String summary = Web.str(req, "summary");
        String plan = Web.str(req, "plan");
        Long projectId = Web.lng(req, "projectId");

        String error = null;
        if (monday.isAfter(DateUtils.mondayOf(DateUtils.today()))) {
            // 未来周没有任何意义，而且会让左列表出现「未来已提交」的怪状态；日报挡了未来，周报同样要挡
            error = "还没到的周不能填写，周报最早只能写本周";
        } else if (Web.blank(summary) || summary.length() < 5) {
            error = "本周总结至少写 5 个字";
        } else if (summary.length() > 3000) {
            error = "本周总结不能超过 3000 字";
        } else if (projectId != null
                && !projectDao.existsInScope(projectId.longValue(), user.getDeptId(), user.getId())) {
            error = "所选项目不在你的可选范围内";
        }
        if (error != null) {
            // 校验失败：内容原样带回，不能让他重敲一遍
            WeeklyFormSupport.prepare(req, user, monday, YearMonth.from(monday));
            req.setAttribute("error", error);
            req.setAttribute("summaryValue", summary);
            req.setAttribute("planValue", plan);
            req.setAttribute("projectIdValue", projectId);
            forward(req, resp, "weekly/edit.jsp");
            return;
        }

        final boolean submit = "submit".equals(action);
        final Long finalProject = projectId;
        final String finalSummary = summary;
        final String finalPlan = plan;

        Boolean ok = weeklyDao.executeInTransaction(() -> {
            WeeklyReport existing = weeklyDao.findByUserAndWeek(userId, start);
            if (existing == null) {
                WeeklyReport w = new WeeklyReport();
                w.setUserId(Long.valueOf(userId));
                w.setProjectId(finalProject);
                w.setStartDate(start);
                w.setEndDate(end);
                w.setSummary(finalSummary);
                w.setPlan(finalPlan);
                w.setStatus(submit ? WeeklyReport.STATUS_SUBMITTED : WeeklyReport.STATUS_DRAFT);
                weeklyDao.insert(w);
                return Boolean.TRUE;
            }
            if (existing.isSubmitted()) {
                return Boolean.FALSE;
            }
            int rows = submit
                    ? weeklyDao.submitWithContent(existing.getId().longValue(), userId, finalProject,
                            finalSummary, finalPlan)
                    : weeklyDao.updateDraft(existing.getId().longValue(), userId, finalProject,
                            finalSummary, finalPlan);
            return Boolean.valueOf(rows > 0);
        });

        if (ok == null || !ok.booleanValue()) {
            redirect(req, resp, "/weekly/edit?week=" + start + "&msg=locked");
            return;
        }
        redirect(req, resp, "/weekly/edit?week=" + start + "&msg=" + (submit ? "submitted" : "saved"));
    }
}
