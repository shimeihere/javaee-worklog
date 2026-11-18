package com.example.report.servlet.admin;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.Department;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * 管理员查看「部门 / 项目下有哪些人」。
 *
 * 边界说明（这是本系统权限设计里最容易讲错的一处）：
 *   管理员能看到**组织关系**（谁属于哪个部门、哪个项目），但看不到**工作内容**
 *   （任何人的日报 / 周报）。所以这个名单里刻意不提供"点姓名看日报"的入口，
 *   与汇总中心的 /summary/roster 长得像、但少一个跳转 —— 这不是没做完，是故意的。
 *
 * 只返回 HTML 片段（admin/_members.jsp），由前端塞进 600px 原生 dialog。
 * 片段请求不走错误页：出错直接给状态码 + 一句中文原因，前端拿去弹提示。
 */
public class AdminMembersServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();
    private final DepartmentDao deptDao = new DepartmentDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User me = me(req);
        if (me == null || !me.isAdmin()) {
            deny(resp, HttpServletResponse.SC_FORBIDDEN, "只有系统管理员可以查看花名册");
            return;
        }

        String kind = Web.str(req, "kind");
        if (!"dept".equals(kind)) {
            kind = "project";
        }
        Long id = Web.lng(req, "id");
        if (id == null) {
            deny(resp, HttpServletResponse.SC_BAD_REQUEST, "缺少对象 id");
            return;
        }

        String title;
        String desc = null;
        List<User> members;
        boolean root = false;

        if ("dept".equals(kind)) {
            Department dept = deptDao.findById(id.longValue());
            if (dept == null) {
                deny(resp, HttpServletResponse.SC_NOT_FOUND, "这个部门不存在或已被删除");
                return;
            }
            title = dept.getDeptName();
            // 顶级部门（公司本身）下面通常不直接挂人，点开是空的 —— 这不是 bug，要解释清楚
            root = dept.getParentId() == 0L;
            // 管理视角要看到完整花名册：停用的人也在里面（报表统计才排除他们）
            members = userDao.listByDept(id.longValue());
        } else {
            Project project = projectDao.findById(id.longValue());
            if (project == null) {
                deny(resp, HttpServletResponse.SC_NOT_FOUND, "这个项目不存在或已被删除");
                return;
            }
            title = project.getProjectName();
            // 项目说明放弹窗里：列表那一行只有 11px，长一点的描述根本读不清
            desc = project.getDescription();
            members = userDao.listByProject(id.longValue());
        }

        int normal = 0;
        for (User m : members) {
            if (m.getStatus() == User.STATUS_NORMAL) {
                normal++;
            }
        }

        req.setAttribute("kind", kind);
        req.setAttribute("kindLabel", "dept".equals(kind) ? "部门" : "项目");
        req.setAttribute("title", title);
        req.setAttribute("desc", desc);
        req.setAttribute("root", Boolean.valueOf(root));
        req.setAttribute("members", members);
        req.setAttribute("normalCount", Integer.valueOf(normal));
        forward(req, resp, "admin/_members.jsp");
    }

    private void deny(HttpServletResponse resp, int status, String reason) throws IOException {
        resp.setStatus(status);
        resp.setContentType("text/plain;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write(reason);
        out.flush();
    }
}
