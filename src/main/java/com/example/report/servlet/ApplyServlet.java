package com.example.report.servlet;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.MessageDao;
import com.example.report.dao.UserDao;
import com.example.report.entity.Department;
import com.example.report.entity.SysMessage;
import com.example.report.entity.User;
import com.example.report.filter.FormTokenFilter;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 登录页两个出口的服务端：申请企业账号（页面）与找回密码（弹窗）。
 *
 *  GET  /apply            公开页，渲染申请表单（AuthFilter 白名单放行）
 *  POST /apply            kind=APPLY 建号申请 / kind=RESET 重置密码申请
 *
 * 落库方式刻意不新开表：一条申请 = 给每个系统管理员投一条站内信（msg_type=2 系统通知），
 * 管理员登录后在「消息中心」直接能看到「账号申请 · 张三（技术中心 / 员工）」，
 * 点开就是联系方式、理由、申请时间。这样演示时提交完就能立刻被验收看到，
 * 也不用为了一个低频功能加表、加 DAO、加一套管理界面。
 *
 * 两个入口共用同一个地址，靠 kind 分流：表单被防重复提交过滤器管着（一次性令牌），
 * 所以 AJAX 提交成功后要把新令牌回写给页面，否则第二次提交会被挡成 403。
 */
public class ApplyServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private static final int NAME_MAX = 32;
    private static final int CONTACT_MAX = 64;
    private static final int REASON_MAX = 200;

    /** 可申请的角色：管理员不开放申请，由信息中心直接开通。 */
    private static final String[][] ROLE_OPTIONS = {
            {User.ROLE_EMPLOYEE, "员工"},
            {User.ROLE_DEPT_LEADER, "部门负责人"},
            {User.ROLE_EXECUTIVE, "高管"}
    };

    private final MessageDao messageDao = new MessageDao();
    private final UserDao userDao = new UserDao();
    private final DepartmentDao deptDao = new DepartmentDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        prepare(req);
        req.setAttribute("ok", Web.str(req, "ok"));
        forward(req, resp, "apply.jsp");
    }

    /** 整页渲染前要备好的数据：部门下拉、角色选项、左边那行日期 */
    private void prepare(HttpServletRequest req) {
        req.setAttribute("depts", deptDao.listAll());
        req.setAttribute("roleOptions", ROLE_OPTIONS);
        req.setAttribute("todayLabel", Web.todayLabel());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // 弹窗里的表单用 fetch 提交，靠这个头区分「要 JSON」还是「要整页」
        boolean ajax = "fetch".equalsIgnoreCase(req.getHeader("X-Requested-With"));
        String kind = Web.str(req, "kind");
        if (Web.blank(kind)) {
            kind = "APPLY";
        }

        String error;
        String title;
        String content;

        if ("RESET".equalsIgnoreCase(kind)) {
            String username = Web.str(req, "username");
            String contact = Web.str(req, "contact");
            error = checkReset(username, contact);
            title = "密码重置申请 · " + username;
            content = "申请账号：" + username
                    + "；联系方式：" + blankTo(contact, "未填写")
                    + "；申请时间：" + now();
        } else {
            String realName = Web.str(req, "realName");
            String contact = Web.str(req, "contact");
            Long deptId = Web.lng(req, "deptId");
            String roleParam = Web.str(req, "role");
            String role = roleParam == null ? null : roleParam.toUpperCase();
            String reason = Web.str(req, "reason");
            String deptName = deptName(deptId);
            error = checkApply(realName, contact, deptId, role, reason);
            title = "账号申请 · " + realName + "（" + blankTo(deptName, "未指定部门")
                    + " / " + roleLabel(role) + "）";
            content = "姓名：" + realName
                    + "；部门：" + blankTo(deptName, "未指定")
                    + "；期望角色：" + roleLabel(role)
                    + "；联系方式：" + contact
                    + "；理由：" + reason
                    + "；申请时间：" + now();
        }

        if (error != null) {
            if (ajax) {
                writeJson(resp, false, error, req);
            } else {
                // 整页提交失败：原样回填，不让申请人重敲一遍
                req.setAttribute("error", error);
                prepare(req);
                forward(req, resp, "apply.jsp");
            }
            return;
        }

        List<User> admins = userDao.listByRole(User.ROLE_ADMIN);
        int sent = notifyAdmins(admins, title, content);
        String message;
        if (admins.isEmpty()) {
            message = "已记录，但当前没有可接收的管理员账号，请联系信息中心";
        } else if (sent > 0) {
            message = "已提交，系统管理员会尽快核验并处理";
        } else {
            message = "你今天提交过相同的申请，管理员会一并处理";
        }

        if (ajax) {
            writeJson(resp, true, message, req);
        } else {
            redirect(req, resp, "/apply?ok=1");
        }
    }

    /* ------------------------------------------------------------------ */
    /* 校验                                                               */
    /* ------------------------------------------------------------------ */

    private String checkReset(String username, String contact) {
        if (Web.blank(username)) {
            return "请输入需要找回的企业账号";
        }
        if (username.length() > NAME_MAX) {
            return "账号长度不能超过 " + NAME_MAX + " 个字符";
        }
        if (!username.matches("[A-Za-z0-9_]+")) {
            return "账号只能包含字母、数字和下划线";
        }
        if (!Web.blank(contact) && contact.length() > CONTACT_MAX) {
            return "联系方式太长了";
        }
        return null;
    }

    private String checkApply(String realName, String contact, Long deptId, String role, String reason) {
        if (Web.blank(realName) || realName.length() < 2) {
            return "请填写真实姓名（至少 2 个字）";
        }
        if (realName.length() > NAME_MAX) {
            return "姓名长度不能超过 " + NAME_MAX + " 个字符";
        }
        if (Web.blank(contact) || contact.length() < 5) {
            return "请填写手机号或邮箱，管理员要靠它联系你";
        }
        if (contact.length() > CONTACT_MAX) {
            return "联系方式太长了";
        }
        if (deptId == null || deptName(deptId) == null) {
            return "请选择所属部门";
        }
        if (roleLabel(role) == null) {
            return "请选择期望角色";
        }
        if (Web.blank(reason) || reason.length() < 5) {
            return "请简单说明申请理由（至少 5 个字）";
        }
        if (reason.length() > REASON_MAX) {
            return "申请理由请控制在 " + REASON_MAX + " 字以内";
        }
        return null;
    }

    /* ------------------------------------------------------------------ */
    /* 落库：给每个管理员投一条系统通知                                    */
    /* ------------------------------------------------------------------ */

    /**
     * 投递：每个管理员一条系统通知。
     * 复用 DAO 里「同人同日同标题只发一条」的去重（原本给催报用的），
     * 于是同一个人反复点提交不会把消息中心刷满 —— 公开表单总得防一手。
     */
    private int notifyAdmins(List<User> admins, String title, String content) {
        int sent = 0;
        for (User admin : admins) {
            String safeTitle = brief(title, 100);
            if (messageDao.existsToday(admin.getId().longValue(), safeTitle)) {
                continue;
            }
            SysMessage msg = new SysMessage();
            msg.setUserId(admin.getId());
            msg.setTitle(safeTitle);
            msg.setContent(brief(content, 500));
            msg.setMsgType(SysMessage.TYPE_SYSTEM);
            msg.setIsRead(0);
            messageDao.insert(msg);
            sent++;
        }
        return sent;
    }

    /* ------------------------------------------------------------------ */
    /* 小工具                                                             */
    /* ------------------------------------------------------------------ */

    private String deptName(Long deptId) {
        if (deptId == null) {
            return null;
        }
        List<Department> all = deptDao.listAll();
        for (Department d : all) {
            if (d.getId() != null && d.getId().equals(deptId)) {
                return d.getDeptName();
            }
        }
        return null;
    }

    private String roleLabel(String role) {
        if (role == null) {
            return null;
        }
        for (String[] pair : ROLE_OPTIONS) {
            if (pair[0].equals(role)) {
                return pair[1];
            }
        }
        return null;
    }

    private static String blankTo(String value, String fallback) {
        return Web.blank(value) ? fallback : value;
    }

    private static String brief(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
    }

    /** 手写一个小 JSON：只有一个布尔、一条提示、一个新令牌，不值得引库。 */
    private void writeJson(HttpServletResponse resp, boolean ok, String message,
                           HttpServletRequest req) throws IOException {
        HttpSession session = req.getSession();
        Object token = session.getAttribute(FormTokenFilter.SESSION_KEY);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        PrintWriter out = resp.getWriter();
        out.write("{\"ok\":" + ok
                + ",\"message\":\"" + jsonEscape(message) + "\""
                + ",\"token\":\"" + jsonEscape(token == null ? "" : token.toString()) + "\"}");
        out.flush();
    }

    private static String jsonEscape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
