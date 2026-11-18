package com.example.report.servlet.admin;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 系统设置 - 项目管理（仅 ADMIN）。
 * 项目同时是数据权限的锚点：负责人、所属部门、成员名单决定"谁能选到这个项目来填报"。
 */
public class AdminProjectServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ProjectDao projectDao = new ProjectDao();
    private final DepartmentDao deptDao = new DepartmentDao();
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        List<Project> projects = projectDao.listAll();
        req.setAttribute("rows", projects);
        req.setAttribute("depts", deptDao.listAll());
        req.setAttribute("fillers", userDao.listFillers());

        Long editId = Web.lng(req, "editId");
        if (editId != null) {
            req.setAttribute("editProject", projectDao.findById(editId.longValue()));
            req.setAttribute("memberIds", projectDao.memberIds(editId.longValue()));
        }
        forward(req, resp, "admin/projects.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = Web.str(req, "action");
        if (action == null) {
            action = "create";
        }

        if ("delete".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id == null) {
                redirect(req, resp, "/admin/projects?msg=err_param");
                return;
            }
            Project project = projectDao.findById(id.longValue());
            projectDao.delete(id.longValue());
            audit(req, "DELETE_PROJECT", "PROJECT", id,
                    "删除项目「" + (project == null ? id : project.getProjectName()) + "」");
            redirect(req, resp, "/admin/projects?msg=deleted");
            return;
        }

        String name = Web.str(req, "projectName");
        Long leaderId = Web.lng(req, "leaderId");
        Long deptId = Web.lng(req, "deptId");
        String description = Web.str(req, "description");
        String endText = Web.str(req, "plannedEndDate");
        int status = Web.integer(req, "status", 0);

        if (Web.blank(name) || leaderId == null || deptId == null) {
            redirect(req, resp, "/admin/projects?msg=err_param");
            return;
        }
        User leader = userDao.findById(leaderId.longValue());
        if (leader == null || User.ROLE_ADMIN.equals(leader.getRole())) {
            redirect(req, resp, "/admin/projects?msg=err_leader");
            return;
        }

        Project project = new Project();
        project.setProjectName(name);
        project.setLeaderId(leaderId);
        project.setDeptId(deptId);
        project.setDescription(description);
        project.setPlannedEndDate(DateUtils.parse(endText));
        project.setStatus(status);

        List<Long> members = parseIds(req.getParameterValues("members"));

        if ("update".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id == null) {
                redirect(req, resp, "/admin/projects?msg=err_param");
                return;
            }
            project.setId(id);
            projectDao.update(project);
            projectDao.replaceMembers(id.longValue(), members);
            audit(req, "UPDATE_PROJECT", "PROJECT", id,
                    "修改项目「" + name + "」，负责人=" + leader.getRealName() + "，成员 " + members.size() + " 人");
            redirect(req, resp, "/admin/projects?msg=updated");
            return;
        }

        // 新建时把负责人也自动加进成员，避免"项目没有负责人参与"这种脏数据
        if (!members.contains(leaderId)) {
            members.add(leaderId);
        }
        long id = projectDao.insert(project);
        projectDao.replaceMembers(id, members);
        audit(req, "CREATE_PROJECT", "PROJECT", Long.valueOf(id),
                "新建项目「" + name + "」，负责人=" + leader.getRealName() + "，成员 " + members.size() + " 人");
        redirect(req, resp, "/admin/projects?msg=created");
    }

    private List<Long> parseIds(String[] values) {
        List<Long> ids = new ArrayList<Long>();
        if (values == null) {
            return ids;
        }
        for (String v : values) {
            try {
                ids.add(Long.valueOf(v));
            } catch (NumberFormatException ignored) {
                // 非法值直接忽略，不让一个脏参数把整个请求打挂
            }
        }
        return ids;
    }
}
