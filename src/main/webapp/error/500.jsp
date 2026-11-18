<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%--
  统一 500 页。
  刻意不输出 exception.getMessage()：异常信息里常带 SQL 片段、表名、文件路径，
  直接回显给浏览器等于把内部结构送给访问者。错误细节只进 catalina 日志。
--%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>500 服务器开小差了 · 周览 Worklog</title>
    <style>
        body { margin:0; height:100vh; display:flex; align-items:center; justify-content:center;
               background:#f7f6f3; font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif; color:#282624; }
        .box { background:#fff; border:1px solid #e7e4de; border-radius:16px; padding:40px 48px;
               text-align:center; box-shadow:0 12px 32px -24px rgba(40,38,36,.4); max-width:520px; }
        h1 { margin:0; font-size:52px; letter-spacing:-2px; color:#3f4a5a; }
        p { margin:12px 0 4px; font-size:14px; color:rgba(40,38,36,.62); }
        small { display:block; margin:0 0 24px; font-size:12px; color:rgba(40,38,36,.42); }
        a { display:inline-block; padding:9px 20px; border-radius:8px; background:#3f4a5a;
            color:#fff; text-decoration:none; font-size:13px; }
    </style>
</head>
<body>
<div class="box">
    <h1>500</h1>
    <p>服务端处理这个请求时出错了，请稍后重试。</p>
    <small>错误详情已写入 Tomcat 的 logs/catalina 日志，排查时按时间点检索即可。</small>
    <a href="${pageContext.request.contextPath}/index">回到我的首页</a>
</div>
</body>
</html>
