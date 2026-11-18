package com.example.report.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.io.IOException;

/**
 * 统一编码过滤器（实验二）：把请求体与响应体都固定成 UTF-8，避免 POST 中文乱码。
 * <p>
 * 注册方式：web.xml 里 <filter-mapping> 放在所有过滤器最前面，
 * 因为一旦后面的过滤器或 Servlet 读过 request.getParameter()，再设编码就无效了。
 */
public class EncodingFilter implements Filter {

    private static final String DEFAULT_ENCODING = "UTF-8";

    private String encoding = DEFAULT_ENCODING;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String configured = filterConfig.getInitParameter("encoding");
        if (configured != null && configured.trim().length() > 0) {
            this.encoding = configured.trim();
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 只对请求体生效（GET 的 query string 由 Tomcat 的 URIEncoding 决定，Tomcat 8+ 默认已是 UTF-8）
        request.setCharacterEncoding(encoding);
        // 响应编码只设字符集，不设 contentType，避免把静态资源（图片/JS）也改成 text/html
        response.setCharacterEncoding(encoding);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无资源需要释放
    }
}
