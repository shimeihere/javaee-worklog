package com.example.report.servlet.admin;

import com.example.report.dao.AuditDao;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 系统设置 - 操作审计（仅 ADMIN）：谁在什么时候改了谁，只读不可改。 */
public class AdminAuditServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AuditDao auditDao = new AuditDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = Web.str(req, "keyword");
        String targetType = Web.str(req, "targetType");
        req.setAttribute("rows", auditDao.list(keyword, targetType, 200));
        req.setAttribute("total", Long.valueOf(auditDao.count(keyword, targetType)));
        req.setAttribute("keyword", keyword);
        req.setAttribute("targetType", targetType);
        forward(req, resp, "admin/audit.jsp");
    }
}
