<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>404 页面不存在 · 周览 Worklog</title>
    <style>
        body { margin:0; height:100vh; display:flex; align-items:center; justify-content:center;
               background:#f7f6f3; font-family:'Microsoft YaHei',sans-serif; color:#282624; }
        .box { background:#fff; border:1px solid #e7e4de; border-radius:16px; padding:40px 48px;
               text-align:center; box-shadow:0 12px 32px -24px rgba(40,38,36,.4); }
        h1 { margin:0; font-size:52px; letter-spacing:-2px; color:#3f4a5a; }
        p { margin:10px 0 22px; font-size:14px; color:rgba(40,38,36,.56); }
        a { display:inline-block; padding:9px 20px; border-radius:8px; background:#3f4a5a;
            color:#fff; text-decoration:none; font-size:13px; }
    </style>
</head>
<body>
<div class="box">
    <h1>404</h1>
    <p>页面不存在，可能是地址写错了，或者这个功能还没做。</p>
    <a href="${pageContext.request.contextPath}/index">回到我的首页</a>
</div>
</body>
</html>
