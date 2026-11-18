package com.example.report.filter;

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
import java.util.Set;
import java.util.UUID;

/**
 * 防重复提交过滤器（一次性表单令牌）。
 *
 * 两种「重复提交」都要防：
 *   1. 用户手快连点两次提交按钮 —— 第二次带着旧令牌，直接被这里挡掉；
 *   2. 刷新页面重发 POST —— 浏览器重发的是同一个令牌，同样被挡掉。
 *
 * 实现：GET 时把 token 放进 session（页面用 ${sessionScope.formToken} 放进 hidden 域）；
 * POST 时先比对，比对通过立刻换新 token，于是同一个 token 只能用一次。
 *
 * 注意：这只是第一道闸。真正的幂等还靠 SQL 层的 status = 0 条件与
 * daily_report 的 uk_user_date 唯一键 —— 令牌丢了/被绕过也不会写出重复数据。
 */
public class FormTokenFilter implements Filter {

    /** 登录、退出、生命周期不参与令牌校验（登录表单先于会话建立）。 */
    private static final Set<String> EXCLUDE = new HashSet<String>(Arrays.asList(
            "/login", "/logout", "/lifecycle", "/login.jsp"
    ));

    public static final String SESSION_KEY = "formToken";
    public static final String PARAM_NAME = "_token";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // 无需配置
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (EXCLUDE.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession();

        if (!"POST".equalsIgnoreCase(req.getMethod())) {
            // GET：保证会话里有令牌，供页面渲染 hidden 域
            if (session.getAttribute(SESSION_KEY) == null) {
                session.setAttribute(SESSION_KEY, UUID.randomUUID().toString());
            }
            chain.doFilter(request, response);
            return;
        }

        // POST：一次性令牌校验
        String expected = (String) session.getAttribute(SESSION_KEY);
        String actual = req.getParameter(PARAM_NAME);
        if (expected == null || actual == null || !expected.equals(actual)) {
            writeDuplicate(req, resp);
            return;
        }
        // 校验通过就作废，下一次提交必须用页面上新渲染的令牌
        session.setAttribute(SESSION_KEY, UUID.randomUUID().toString());
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }

    private void writeDuplicate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">"
                + "<title>重复提交</title>"
                + "<style>body{margin:0;height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:#f7f6f3;font-family:'Microsoft YaHei',sans-serif;color:#282624}"
                + ".box{background:#fff;border:1px solid #e7e4de;border-radius:16px;padding:40px 48px;"
                + "box-shadow:0 12px 32px -24px rgba(40,38,36,.4);text-align:center}"
                + "h1{margin:0 0 8px;font-size:20px;color:#3f4a5a}"
                + "p{margin:0 0 22px;font-size:13px;color:rgba(40,38,36,.56)}"
                + "a{display:inline-block;padding:9px 20px;border-radius:8px;background:#3f4a5a;color:#fff;"
                + "text-decoration:none;font-size:13px}</style></head><body><div class=\"box\">"
                + "<h1>这次提交已经处理过了</h1>"
                + "<p>页面令牌已失效（重复提交 / 回退后重发 / 会话超时）。请回到列表页刷新后再操作。</p>"
                + "<a href=\"" + req.getContextPath() + "/index\">回到首页</a>"
                + "</div></body></html>");
        out.flush();
    }
}
