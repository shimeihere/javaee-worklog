package com.example.report.servlet.admin;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.UserDao;
import com.example.report.dto.UserRow;
import com.example.report.entity.Department;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 系统设置 - 用户管理（仅 ADMIN）。
 * 增 / 改 / 启用禁用 / 重置密码，每次写操作都记一条审计日志。
 * 不提供物理删除：企业里账号只禁用不删除，历史日报才不会变成孤儿数据。
 */
public class AdminUserServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDao userDao = new UserDao();
    private final DepartmentDao deptDao = new DepartmentDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        loadList(req);
        Long editId = Web.lng(req, "editId");
        if (editId != null) {
            req.setAttribute("editUser", userDao.findById(editId.longValue()));
        }
        forward(req, resp, "admin/users.jsp");
    }

    private void loadList(HttpServletRequest req) {
        String keyword = Web.str(req, "keyword");
        String role = Web.str(req, "role");
        Long deptId = Web.lng(req, "deptId");
        List<User> users = userDao.search(keyword, role, deptId);
        List<UserRow> rows = new ArrayList<UserRow>();
        for (User u : users) {
            UserRow row = new UserRow();
            row.setId(u.getId());
            row.setUsername(u.getUsername());
            row.setRealName(u.getRealName());
            row.setRole(u.getRole());
            row.setDeptId(u.getDeptId());
            row.setDeptName(u.getDeptName());
            row.setStatus(u.getStatus());
            row.setCreatedAt(u.getCreatedAt());
            row.setProjectNames(projectDao.namesOfUser(u.getId().longValue()));
            rows.add(row);
        }
        req.setAttribute("rows", rows);
        req.setAttribute("depts", deptDao.listAll());
        req.setAttribute("keyword", keyword);
        req.setAttribute("role", role);
        req.setAttribute("deptId", deptId);
        req.setAttribute("totalUsers", Long.valueOf(userDao.countAll()));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = Web.str(req, "action");
        User current = me(req);
        if (action == null) {
            action = "create";
        }

        if ("create".equals(action)) {
            create(req, resp, current);
            return;
        }
        if ("update".equals(action)) {
            update(req, resp, current);
            return;
        }
        if ("status".equals(action)) {
            toggleStatus(req, resp, current);
            return;
        }
        if ("reset".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id == null) {
                redirect(req, resp, "/admin/users?msg=err_param");
                return;
            }
            userDao.updatePassword(id.longValue(), User.DEFAULT_PASSWORD);
            User target = userDao.findById(id.longValue());
            // 审计里只记"重置了谁的密码"，不记密码本身 —— 审计日志会长期保留、人人可查
            audit(req, "RESET_PASSWORD", "USER", id, "重置「" + (target == null ? id : target.getUsername())
                    + "」的登录密码");
            redirect(req, resp, "/admin/users?msg=reset");
            return;
        }
        redirect(req, resp, "/admin/users");
    }

    private void create(HttpServletRequest req, HttpServletResponse resp, User current)
            throws ServletException, IOException {
        String username = Web.str(req, "username");
        String realName = Web.str(req, "realName");
        String role = Web.str(req, "role");
        Long deptId = Web.lng(req, "deptId");
        String password = Web.str(req, "password");

        if (Web.blank(username) || Web.blank(realName) || Web.blank(role)) {
            redirect(req, resp, "/admin/users?msg=err_param");
            return;
        }
        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            redirect(req, resp, "/admin/users?msg=err_username");
            return;
        }
        if (userDao.findByUsername(username) != null) {
            redirect(req, resp, "/admin/users?msg=err_dup");
            return;
        }
        if (!User.ROLE_ADMIN.equals(role) && !User.ROLE_EXECUTIVE.equals(role) && deptId == null) {
            redirect(req, resp, "/admin/users?msg=err_dept");
            return;
        }
        // 部门和角色一样是必填外键：传了个不存在的 id 就落到脏数据上，这里必须查一次
        if (deptId != null && deptDao.findById(deptId.longValue()) == null) {
            redirect(req, resp, "/admin/users?msg=err_dept");
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setRealName(realName);
        user.setRole(role);
        user.setDeptId(deptId);
        user.setStatus(User.STATUS_NORMAL);
        user.setPassword(Web.blank(password) ? User.DEFAULT_PASSWORD : password);
        long id = userDao.insert(user);

        audit(req, "CREATE_USER", "USER", Long.valueOf(id),
                "新建账号「" + username + "」，姓名=" + realName + "，角色=" + role + "，部门=" + deptId);
        redirect(req, resp, "/admin/users?msg=created");
    }

    private void update(HttpServletRequest req, HttpServletResponse resp, User current)
            throws ServletException, IOException {
        Long id = Web.lng(req, "id");
        if (id == null) {
            redirect(req, resp, "/admin/users?msg=err_param");
            return;
        }
        User target = userDao.findById(id.longValue());
        if (target == null) {
            redirect(req, resp, "/admin/users?msg=err_param");
            return;
        }
        String role = Web.str(req, "role");
        String realName = Web.str(req, "realName");
        Long deptId = Web.lng(req, "deptId");
        int status = Web.integer(req, "status", target.getStatus());

        if (Web.blank(role) || Web.blank(realName)) {
            redirect(req, resp, "/admin/users?msg=err_param");
            return;
        }
        if (!User.ROLE_ADMIN.equals(role) && !User.ROLE_EXECUTIVE.equals(role) && deptId == null) {
            redirect(req, resp, "/admin/users?msg=err_dept");
            return;
        }
        if (deptId != null && deptDao.findById(deptId.longValue()) == null) {
            redirect(req, resp, "/admin/users?msg=err_dept");
            return;
        }
        // 不能把自己改成非管理员，也不能把自己禁用 —— 否则系统里再没人能进后台
        if (id.longValue() == current.getId().longValue()
                && (!User.ROLE_ADMIN.equals(role) || status == User.STATUS_DISABLED)) {
            redirect(req, resp, "/admin/users?msg=err_self");
            return;
        }
        target.setRealName(realName);
        target.setRole(role);
        target.setDeptId(deptId);
        target.setStatus(status);
        userDao.update(target);

        audit(req, "UPDATE_USER", "USER", id,
                "修改「" + target.getUsername() + "」：姓名=" + realName + "，角色=" + role + "，状态=" + status);
        redirect(req, resp, "/admin/users?msg=updated");
    }

    private void toggleStatus(HttpServletRequest req, HttpServletResponse resp, User current)
            throws ServletException, IOException {
        Long id = Web.lng(req, "id");
        int to = Web.integer(req, "to", 1);
        if (id == null) {
            redirect(req, resp, "/admin/users?msg=err_param");
            return;
        }
        if (id.longValue() == current.getId().longValue()) {
            redirect(req, resp, "/admin/users?msg=err_self");
            return;
        }
        userDao.updateStatus(id.longValue(), to);
        User target = userDao.findById(id.longValue());
        audit(req, to == 1 ? "DISABLE_USER" : "ENABLE_USER", "USER", id,
                (to == 1 ? "禁用" : "启用") + "账号「" + (target == null ? id : target.getUsername()) + "」");
        redirect(req, resp, "/admin/users?msg=status");
    }
}
