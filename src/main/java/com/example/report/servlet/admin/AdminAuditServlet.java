package com.example.report.servlet.admin;

import com.example.report.dao.AuditDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.ReportUnlock;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;

/**
 * 系统设置 - 操作审计（仅 ADMIN）：谁在什么时候改了谁，只读不可改。
 *
 * 页面上另有一个「跨周日报解锁」的兜底入口。正常路径是部门负责人在汇总下钻里放行
 * （/summary/unlock）；这里只处理够不着负责人的情况：负责人本人就是当事人、跨部门、或负责人不在。
 * 两条路径共用 ReportUnlock 的同一份实现，所以审计明细与站内通知完全一致。
 */
public class AdminAuditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AuditDao auditDao = new AuditDao();
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = Web.str(req, "keyword");
        String targetType = Web.str(req, "targetType");
        req.setAttribute("rows", auditDao.list(keyword, targetType, 200));
        req.setAttribute("total", Long.valueOf(auditDao.count(keyword, targetType)));
        req.setAttribute("keyword", keyword);
        req.setAttribute("targetType", targetType);
        // 解锁表单的用户下拉：只有会写日报的人（员工 / 负责人）
        req.setAttribute("fillers", userDao.listFillers());
        req.setAttribute("maxDate", DateUtils.today().toString());
        forward(req, resp, "admin/audit.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!"unlock".equals(Web.str(req, "action"))) {
            redirect(req, resp, "/admin/audit");
            return;
        }

        Long userId = Web.lng(req, "userId");
        Date day = DateUtils.parse(Web.str(req, "reportDate"));
        if (userId == null || day == null) {
            redirect(req, resp, "/admin/audit?msg=err_param");
            return;
        }

        User target = userDao.findById(userId.longValue());
        if (target == null) {
            redirect(req, resp, "/admin/audit?msg=" + ReportUnlock.NOT_FOUND);
            return;
        }
        redirect(req, resp, "/admin/audit?msg=" + ReportUnlock.unlock(me(req), target, day));
    }
}
