package com.example.report.servlet;

import javax.servlet.ServletConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 生命周期演示 Servlet（实验一）。
 * <p>
 * 重写 init / doGet / destroy，各阶段打一条 System.out 日志，用来观察：
 * <ul>
 *   <li>初始化在<b>第一次请求时</b>发生（默认 load-on-startup 未配置），而不是 Tomcat 启动时；</li>
 *   <li>init 只执行一次，之后所有请求复用同一个实例（Servlet 是单例多线程，成员变量不线程安全）；</li>
 *   <li>destroy 在应用卸载 / Tomcat 正常关闭时执行，而不是页面关闭时。</li>
 * </ul>
 * <b>注意：本类没有 @WebServlet 注解，注册完全靠 web.xml。</b>
 * 题目禁止框架注解，servlet-api 3.0+ 的注解同样属于「注解式配置」，一律不用。
 */
public class LifecycleServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 实例变量：所有请求共享，只用于演示「单例」特性，业务代码不要这么写 */
    private int requestCount = 0;

    private String initParamValue;

    @Override
    public void init(ServletConfig config) throws ServletException {
        // 必须调用父类，否则 getServletContext() / getServletConfig() 全部失效
        super.init(config);
        this.initParamValue = config.getInitParameter("servletName");
        System.out.println("[Lifecycle] ===== init() 执行，实例被创建 =====");
        System.out.println("[Lifecycle] init 时间: " + now()
                + " | init-param servletName=" + initParamValue
                + " | 线程: " + Thread.currentThread().getName()
                + " | 实例 hashCode: " + this.hashCode());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // 成员变量自增：并发访问时不是原子操作，正好用来演示「Servlet 单例非线程安全」
        int current;
        synchronized (this) {
            current = ++requestCount;
        }

        System.out.println("[Lifecycle] doGet() 执行，第 " + current + " 次请求"
                + " | 时间: " + now()
                + " | 线程: " + Thread.currentThread().getName()
                + " | 实例 hashCode: " + this.hashCode());

        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.write("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">"
                + "<title>Servlet 生命周期</title></head><body>");
        out.write("<h2>Servlet 生命周期验证</h2>");
        out.write("<p>本次为第 <b>" + current + "</b> 次请求</p>");
        out.write("<p>实例 hashCode：<b>" + this.hashCode() + "</b>（多次刷新不变 = 单例）</p>");
        out.write("<p>当前时间：" + now() + "</p>");
        out.write("<p>init-param servletName：" + initParamValue + "</p>");
        out.write("<p>刷新页面观察控制台日志；关闭 Tomcat 观察 destroy() 日志。</p>");
        out.write("</body></html>");
        out.flush();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }

    @Override
    public void destroy() {
        System.out.println("[Lifecycle] ===== destroy() 执行，实例被销毁 =====");
        System.out.println("[Lifecycle] destroy 时间: " + now()
                + " | 累计请求次数: " + requestCount
                + " | 实例 hashCode: " + this.hashCode());
        super.destroy();
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
    }
}
