package com.example.report.servlet;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.Department;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * 汇总中心下钻第一层：项目 / 部门 -> 成员名单。
 *
 * 只返回 HTML 片段（summary/_roster.jsp），由前端 fetch 塞进 400px 弹窗，
 * 这样名单里的姓名仍然走 JSP 的 &lt;c:out&gt; 转义，不把用户输入拼进 innerHTML。
 *
 * 越权在这里收口，不信任前端传来的任何范围参数：
 *   负责人（deptScope 非空）只能取本部门的项目 / 本部门名单，
 *   传别人的 deptId 或别的部门的 projectId 一律 403 + 纯文本原因，前端据此弹警告。
 */
public class SummaryRosterServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();
    private final ProjectDao projectDao = new ProjectDao();
    private final DepartmentDao deptDao = new DepartmentDao();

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

        String kind = Web.str(req, "kind");
        if (!"dept".equals(kind)) {
            kind = "project";
        }
        Long id = Web.lng(req, "id");
        if (id == null) {
            deny(resp, HttpServletResponse.SC_BAD_REQUEST, "缺少名单对象 id");
            return;
        }

        String title;
        List<User> members = new ArrayList<User>();

        if ("dept".equals(kind)) {
            if (scope != null && !scope.equals(id)) {
                deny(resp, HttpServletResponse.SC_FORBIDDEN,
                        "你只能查看本部门的成员名单（" + safe(user.getDeptName()) + "）");
                return;
            }
            Department dept = deptDao.findById(id.longValue());
            if (dept == null) {
                deny(resp, HttpServletResponse.SC_NOT_FOUND, "这个部门不存在或已被删除");
                return;
            }
            title = dept.getDeptName();
            for (User member : userDao.listByDept(id.longValue())) {
                if (member.isFiller() && member.getStatus() == User.STATUS_NORMAL) {
                    members.add(member);
                }
            }
        } else {
            Project project = projectDao.findById(id.longValue());
            if (project == null) {
                deny(resp, HttpServletResponse.SC_NOT_FOUND, "这个项目不存在或已被删除");
                return;
            }
            if (scope != null && !scope.equals(project.getDeptId())) {
                deny(resp, HttpServletResponse.SC_FORBIDDEN,
                        "这个项目不属于" + safe(user.getDeptName()) + "，无权查看其成员");
                return;
            }
            title = project.getProjectName();
            for (User member : userDao.listByProject(id.longValue())) {
                // 项目成员跨部门时，负责人只看到本部门那几位；高管（scope 为空）看全部
                if (member.isFiller() && (scope == null || scope.equals(member.getDeptId()))) {
                    members.add(member);
                }
            }
        }

        req.setAttribute("rosterKind", kind);
        req.setAttribute("rosterTitle", title);
        req.setAttribute("rosterKindLabel", "dept".equals(kind) ? "部门" : "项目");
        req.setAttribute("rosterMembers", members);
        forward(req, resp, "summary/_roster.jsp");
    }

    /** 片段请求不走错误页：直接给状态码 + 一句中文原因，前端拿去弹窗。 */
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
