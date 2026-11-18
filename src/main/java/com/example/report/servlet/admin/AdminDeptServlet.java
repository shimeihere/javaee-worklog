package com.example.report.servlet.admin;

import com.example.report.dao.DaoException;
import com.example.report.dao.DepartmentDao;
import com.example.report.dto.DeptNode;
import com.example.report.entity.Department;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统设置 - 部门管理（仅 ADMIN）。
 * 两级树：parent_id = 0 是顶级（周览科技），其余挂在它下面。
 * 删除保护：部门下还有人或还有子部门时不允许删 —— 和真实企业系统一样，先迁移再删。
 */
public class AdminDeptServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 与 department.dept_name VARCHAR(64) 对齐 */
    private static final int NAME_MAX = 64;

    private final DepartmentDao deptDao = new DepartmentDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        List<Department> all = deptDao.listAll();
        req.setAttribute("rows", flatten(all));
        req.setAttribute("depts", all);
        Long editId = Web.lng(req, "editId");
        if (editId != null) {
            req.setAttribute("editDept", deptDao.findById(editId.longValue()));
        }
        forward(req, resp, "admin/depts.jsp");
    }

    /** 把树拍平成「带 depth 的列表」，JSP 只要按 depth 缩进，不用写递归标签。 */
    private List<DeptNode> flatten(List<Department> all) {
        Map<Long, List<Department>> children = new LinkedHashMap<Long, List<Department>>();
        List<Department> roots = new ArrayList<Department>();
        for (Department d : all) {
            if (d.getParentId() == 0L) {
                roots.add(d);
                continue;
            }
            List<Department> list = children.get(Long.valueOf(d.getParentId()));
            if (list == null) {
                list = new ArrayList<Department>();
                children.put(Long.valueOf(d.getParentId()), list);
            }
            list.add(d);
        }
        List<DeptNode> flat = new ArrayList<DeptNode>();
        for (Department root : roots) {
            append(flat, root, children, 0);
        }
        return flat;
    }

    private void append(List<DeptNode> flat, Department dept, Map<Long, List<Department>> children, int depth) {
        DeptNode node = new DeptNode();
        node.setId(dept.getId());
        node.setParentId(dept.getParentId());
        node.setName(dept.getDeptName());
        node.setUserCount(dept.getUserCount());
        node.setSortOrder(dept.getSortOrder());
        node.setDepth(depth);
        flat.add(node);
        List<Department> kids = children.get(dept.getId());
        if (kids != null) {
            for (Department kid : kids) {
                append(flat, kid, children, depth + 1);
            }
        }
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
                redirect(req, resp, "/admin/depts?msg=err_param");
                return;
            }
            if (deptDao.countUsers(id.longValue()) > 0) {
                redirect(req, resp, "/admin/depts?msg=err_hasuser");
                return;
            }
            if (deptDao.countChildren(id.longValue()) > 0) {
                redirect(req, resp, "/admin/depts?msg=err_haschild");
                return;
            }
            Department dept = deptDao.findById(id.longValue());
            deptDao.delete(id.longValue());
            audit(req, "DELETE_DEPT", "DEPT", id,
                    "删除部门「" + (dept == null ? id : dept.getDeptName()) + "」");
            redirect(req, resp, "/admin/depts?msg=deleted");
            return;
        }

        String name = Web.str(req, "deptName");
        long parentId = Web.lng(req, "parentId", 0);
        int sortOrder = Web.integer(req, "sortOrder", 0);
        if (Web.blank(name)) {
            redirect(req, resp, "/admin/depts?msg=err_param");
            return;
        }
        // 部门名是 VARCHAR(64) 上的唯一键：超长会抛 "Data too long"，重名会撞 uk_dept_name，
        // 两种情况都在这里拦掉，用户看到的是一句提示而不是 500 页。
        if (name.length() > NAME_MAX) {
            redirect(req, resp, "/admin/depts?msg=err_long");
            return;
        }
        if (parentId != 0L && deptDao.findById(parentId) == null) {
            redirect(req, resp, "/admin/depts?msg=err_param");
            return;
        }
        Department same = deptDao.findByName(name);

        if ("update".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id == null) {
                redirect(req, resp, "/admin/depts?msg=err_param");
                return;
            }
            if (parentId == id.longValue()) {
                redirect(req, resp, "/admin/depts?msg=err_self");
                return;
            }
            if (same != null && same.getId().longValue() != id.longValue()) {
                redirect(req, resp, "/admin/depts?msg=err_dup");
                return;
            }
            try {
                deptDao.update(id.longValue(), parentId, name, sortOrder);
            } catch (DaoException e) {
                // 并发下"查的时候没有、写的时候被别人占了"，兜底成同一句提示
                redirect(req, resp, "/admin/depts?msg=err_dup");
                return;
            }
            audit(req, "UPDATE_DEPT", "DEPT", id, "修改部门「" + name + "」，上级=" + parentId);
            redirect(req, resp, "/admin/depts?msg=updated");
            return;
        }

        if (same != null) {
            redirect(req, resp, "/admin/depts?msg=err_dup");
            return;
        }
        long newId;
        try {
            newId = deptDao.insert(parentId, name, sortOrder);
        } catch (DaoException e) {
            redirect(req, resp, "/admin/depts?msg=err_dup");
            return;
        }
        audit(req, "CREATE_DEPT", "DEPT", Long.valueOf(newId), "新建部门「" + name + "」，上级=" + parentId);
        redirect(req, resp, "/admin/depts?msg=created");
    }
}
