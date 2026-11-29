package com.example.report.servlet;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.DailyReport;
import com.example.report.entity.User;
import com.example.report.util.ReportUnlock;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 跨周日报解锁 —— 由部门负责人发起（下钻明细里的「解锁修改」按钮，POST 过来）。
 *
 * 为什么是负责人不是管理员：日报的读者是负责人，他要在汇总里看本部门的填报情况、
 * 在消息中心催没交的人；「这个人上周的记录要不要让他改」是业务判断，不是系统运维。
 * 管理员保留兜底入口（/admin/audit），用于负责人本人就是当事人、或跨部门的情况。
 *
 * 权限：只对「本部门成员」生效；高管能看全公司数据，但放行权不在他手上（只看不改）。
 * 返回纯文本 msg 码，前端拿到后整页刷新由 flash 统一出文案。
 */
public class SummaryUnlockServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();
    private final DailyReportDao reportDao = new DailyReportDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        if (user == null) {
            deny(resp, HttpServletResponse.SC_UNAUTHORIZED, "noperm");
            return;
        }
        if (!user.isDeptLeader()) {
            deny(resp, HttpServletResponse.SC_FORBIDDEN, "noperm");
            return;
        }

        Long id = Web.lng(req, "id");
        if (id == null) {
            deny(resp, HttpServletResponse.SC_BAD_REQUEST, ReportUnlock.NOT_FOUND);
            return;
        }

        DailyReport report = reportDao.findById(id.longValue());
        if (report == null) {
            deny(resp, HttpServletResponse.SC_NOT_FOUND, ReportUnlock.NOT_FOUND);
            return;
        }

        User target = userDao.findById(report.getUserId().longValue());
        if (target == null) {
            deny(resp, HttpServletResponse.SC_NOT_FOUND, ReportUnlock.NOT_FOUND);
            return;
        }

        Long scope = deptScope(user);
        if (scope != null && !scope.equals(target.getDeptId())) {
            deny(resp, HttpServletResponse.SC_FORBIDDEN, "noperm");
            return;
        }

        write(resp, HttpServletResponse.SC_OK, ReportUnlock.unlock(user, target, report.getReportDate()));
    }

    private void deny(HttpServletResponse resp, int status, String code) throws IOException {
        write(resp, status, code);
    }

    private void write(HttpServletResponse resp, int status, String code) throws IOException {
        resp.setStatus(status);
        resp.setContentType("text/plain;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write(code);
        out.flush();
    }
}
