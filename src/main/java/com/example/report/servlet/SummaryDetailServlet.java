package com.example.report.servlet;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.UserDao;
import com.example.report.dao.WeeklyReportDao;
import com.example.report.dto.ReportRow;
import com.example.report.dto.WeeklyRow;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 汇总中心下钻第二层：某个人 -> 日报 / 周报明细（720px 弹窗的 HTML 片段）。
 *
 * 参数：userId、tab=daily|weekly、from、to
 * 权限：范围从 session 推导，负责人查外部门成员直接 403；
 *      前端只管把状态码翻成一句提醒，判断逻辑一行都不放在浏览器里。
 *
 * 只要已提交的记录：草稿属于填写人自己的半成品，汇总侧不该看到（和「日报数」口径一致）。
 */
public class SummaryDetailServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();
    private final DailyReportDao reportDao = new DailyReportDao();
    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        if (user == null) {
            deny(resp, HttpServletResponse.SC_UNAUTHORIZED, "登录状态已失效，请重新登录");
            return;
        }
        if (!user.canAnalyze()) {
            deny(resp, HttpServletResponse.SC_FORBIDDEN, "当前角色没有汇总中心权限");
            return;
        }

        Long scope = deptScope(user);

        Long userId = Web.lng(req, "userId");
        if (userId == null) {
            deny(resp, HttpServletResponse.SC_BAD_REQUEST, "缺少成员 id");
            return;
        }

        User target = userDao.findById(userId.longValue());
        if (target == null) {
            deny(resp, HttpServletResponse.SC_NOT_FOUND, "这个成员不存在或已被删除");
            return;
        }
        if (scope != null && !scope.equals(target.getDeptId())) {
            deny(resp, HttpServletResponse.SC_FORBIDDEN,
                    "你只能查看本部门成员的明细（" + safe(user.getDeptName()) + "），"
                            + safe(target.getRealName()) + " 不在你的范围内");
            return;
        }

        LocalDate today = DateUtils.today();
        LocalDate from = DateUtils.parse(Web.str(req, "from")) != null
                ? DateUtils.parse(Web.str(req, "from")).toLocalDate()
                : today.withDayOfMonth(1);
        LocalDate to = DateUtils.parse(Web.str(req, "to")) != null
                ? DateUtils.parse(Web.str(req, "to")).toLocalDate()
                : today;
        if (from.isAfter(to)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        Date sqlFrom = DateUtils.toSqlDate(from);
        Date sqlTo = DateUtils.toSqlDate(to);

        String tab = "weekly".equals(Web.str(req, "tab")) ? "weekly" : "daily";

        List<ReportRow> daily = reportDao.listSubmittedByUserRange(userId.longValue(), sqlFrom, sqlTo);
        List<WeeklyRow> weekly = weekliesInRange(userId.longValue(), sqlFrom, sqlTo);

        int count = "weekly".equals(tab) ? weekly.size() : daily.size();
        double hours = 0;
        for (ReportRow row : daily) {
            hours += row.getHours();
        }

        req.setAttribute("detailUser", target);
        req.setAttribute("detailTab", tab);
        req.setAttribute("detailDaily", daily);
        req.setAttribute("detailWeekly", weekly);
        req.setAttribute("detailCount", Integer.valueOf(count));
        req.setAttribute("detailDailyCount", Integer.valueOf(daily.size()));
        req.setAttribute("detailWeeklyCount", Integer.valueOf(weekly.size()));
        req.setAttribute("detailHoursText", hours == Math.rint(hours)
                ? String.valueOf((int) hours) : String.valueOf(Math.round(hours * 10) / 10.0));
        req.setAttribute("detailFrom", from.toString());
        req.setAttribute("detailTo", to.toString());
        forward(req, resp, "summary/_detail.jsp");
    }

    /** 周报按「周一落在区间内」筛选，与汇总中心的口径一致。 */
    private List<WeeklyRow> weekliesInRange(long userId, Date from, Date to) {
        List<WeeklyRow> result = new ArrayList<WeeklyRow>();
        LocalDate start = from.toLocalDate();
        LocalDate end = to.toLocalDate();
        for (WeeklyRow row : weeklyDao.listByUser(userId, Integer.valueOf(1))) {
            LocalDate monday = row.getStartDate().toLocalDate();
            if (!monday.isBefore(start) && !monday.isAfter(end)) {
                result.add(row);
            }
        }
        return result;
    }

    private void deny(HttpServletResponse resp, int status, String reason) throws IOException {
        resp.setStatus(status);
        resp.setContentType("text/plain;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write(reason);
        out.flush();
    }

    private String safe(String value) {
        return value == null || value.isEmpty() ? "本部门" : value;
    }
}
