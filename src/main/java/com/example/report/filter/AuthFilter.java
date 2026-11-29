package com.example.report.filter;

import com.example.report.dao.MessageDao;
import com.example.report.entity.User;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 登录 + 越权拦截过滤器（实验三核心）。
 *
 * 两条职责：
 *   1. 认证：session 里没有 loginUser，且访问的不是白名单地址 -> 重定向到 login.jsp；
 *   2. 授权：按「模块 -> 允许角色」矩阵统一判定，越权直接 403。
 *
 * 为什么把权限全放在过滤器里：Servlet 有 20 个，逐个写判断必然漏；
 * 集中成一张矩阵，看一眼就知道谁能进哪个模块，验收时也好讲。
 */
public class AuthFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(AuthFilter.class.getName());

    /**
     * 免登录入口：登录页、登录接口、静态资源。
     * 注意 /lifecycle（实验一的 Servlet 生命周期演示）不在这里 —— 它必须登录后才能看，
     * 否则任何人拿到地址就能翻看服务端内部状态。
     */
    private static final Set<String> WHITE_LIST = new HashSet<String>(Arrays.asList(
            "/login.jsp",
            "/login",
            "/logout",
            "/apply",           // 申请开通账号 / 找回密码：还没账号的人也要能提交
            "/favicon.ico"
    ));

    private static final String[] STATIC_PREFIXES = {
            "/css/", "/js/", "/fonts/", "/images/"
    };

    /**
     * 模块 -> 允许角色。没列出的模块（/workbench、/message、/profile）登录即可访问。
     * 注意：ADMIN 刻意不在业务模块里 —— 系统管理员看不到任何业务数据，防内部泄密。
     */
    private static final Map<String, Set<String>> MODULE_ROLES = new LinkedHashMap<String, Set<String>>();

    static {
        MODULE_ROLES.put("/report", roles(User.ROLE_EMPLOYEE, User.ROLE_DEPT_LEADER));
        MODULE_ROLES.put("/weekly", roles(User.ROLE_EMPLOYEE, User.ROLE_DEPT_LEADER));
        MODULE_ROLES.put("/summary", roles(User.ROLE_EXECUTIVE, User.ROLE_DEPT_LEADER));
        MODULE_ROLES.put("/board", roles(User.ROLE_EXECUTIVE, User.ROLE_DEPT_LEADER));
        // 我的看板只读「自己的」数据，所以对填日报的两类人开放；
        // 高管看公司、管理员看系统，都不需要这一页
        MODULE_ROLES.put("/mine", roles(User.ROLE_EMPLOYEE, User.ROLE_DEPT_LEADER));
        MODULE_ROLES.put("/admin", roles(User.ROLE_ADMIN));
    }

    private static Set<String> roles(String... names) {
        return new HashSet<String>(Arrays.asList(names));
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // 矩阵为常量，无需外部配置
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        // 1. 白名单与静态资源直接放行
        if (isWhiteListed(path)) {
            chain.doFilter(request, response);
            return;
        }

        // 2. 认证：getSession(false) 不创建新会话，匿名访问不产生垃圾 session
        HttpSession session = req.getSession(false);
        Object loginUser = (session == null) ? null : session.getAttribute("loginUser");
        if (!(loginUser instanceof User)) {
            if (session != null) {
                session.invalidate();
            }
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }

        // 3. 授权：命中模块就按矩阵判定
        User user = (User) loginUser;
        for (Map.Entry<String, Set<String>> entry : MODULE_ROLES.entrySet()) {
            if (isUnder(path, entry.getKey())) {
                if (!entry.getValue().contains(user.getRole())) {
                    writeForbidden(req, resp, moduleName(entry.getKey())
                            + "仅对「" + roleNames(entry.getValue()) + "」开放，当前角色："
                            + user.getRoleLabel());
                    return;
                }
                break;
            }
        }

        // 顶栏的未读角标与消息浮层：每个页面请求顺带刷一次，避免登录时那个数字一直不变
        long userId = user.getId().longValue();
        try {
            MessageDao messageDao = new MessageDao();
            long unread = messageDao.countUnread(userId);
            session.setAttribute("unreadCount", Long.valueOf(unread));
            req.setAttribute("navUnread", Long.valueOf(unread));
            req.setAttribute("navMessages", messageDao.recentUnread(userId, 5));
        } catch (RuntimeException e) {
            // 消息表异常不应该把整页拖挂，但必须留痕：否则角标恒为 0 且没有任何线索可排查
            LOG.log(Level.WARNING, "刷新未读消息角标失败，userId=" + userId, e);
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }

    private boolean isWhiteListed(String path) {
        if (WHITE_LIST.contains(path)) {
            return true;
        }
        for (String prefix : STATIC_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** 同时兼顾 /report 与 /report/xxx，避免漏掉模块根路径。 */
    private boolean isUnder(String path, String module) {
        return path.equals(module) || path.startsWith(module + "/");
    }

    private String moduleName(String module) {
        if ("/report".equals(module)) {
            return "日报填报";
        }
        if ("/weekly".equals(module)) {
            return "周报填报";
        }
        if ("/summary".equals(module)) {
            return "汇总中心";
        }
        if ("/board".equals(module)) {
            return "数据看板";
        }
        if ("/mine".equals(module)) {
            return "我的看板";
        }
        if ("/admin".equals(module)) {
            return "管理后台";
        }
        return module;
    }

    private String roleNames(Set<String> roles) {
        StringBuilder sb = new StringBuilder();
        for (String role : roles) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            if (User.ROLE_EMPLOYEE.equals(role)) {
                sb.append("员工");
            } else if (User.ROLE_DEPT_LEADER.equals(role)) {
                sb.append("部门负责人");
            } else if (User.ROLE_EXECUTIVE.equals(role)) {
                sb.append("高管");
            } else {
                sb.append("系统管理员");
            }
        }
        return sb.toString();
    }

    /** 直接写页面而不是 sendError，保证中文提示按 UTF-8 输出，不被 Tomcat 默认错误页覆盖成乱码。 */
    private void writeForbidden(HttpServletRequest req, HttpServletResponse resp, String reason)
            throws IOException {
        resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">"
                + "<title>403 无权访问</title>"
                + "<style>body{margin:0;height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:#f7f6f3;font-family:'Microsoft YaHei',sans-serif;color:#282624}"
                + ".box{background:#fff;border:1px solid #e7e4de;border-radius:16px;padding:40px 48px;"
                + "box-shadow:0 12px 32px -24px rgba(40,38,36,.4);text-align:center}"
                + "h1{margin:0;font-size:52px;letter-spacing:-2px;color:#3f4a5a}"
                + "p{margin:10px 0 22px;font-size:14px;color:rgba(40,38,36,.56)}"
                + "a{display:inline-block;padding:9px 20px;border-radius:8px;background:#3f4a5a;color:#fff;"
                + "text-decoration:none;font-size:13px}</style></head><body><div class=\"box\">"
                + "<h1>403</h1><p>" + reason + "</p>"
                + "<a href=\"" + req.getContextPath() + "/index\">回到我的首页</a>"
                + "</div></body></html>");
        out.flush();
    }
}
