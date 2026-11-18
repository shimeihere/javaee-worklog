package com.example.report.util;

import com.example.report.entity.User;

/**
 * 角色路由：把「登录后该去哪」收敛到一处，登录成功与访问 /index 共用同一套规则。
 * 四个角色四个落地页，本身就是一次「按角色分流」的演示。
 */
public final class RoleRouter {

    private RoleRouter() {
    }

    /** @return 相对上下文根的路径，调用方负责拼 contextPath */
    public static String home(User user) {
        if (user == null) {
            return "/login.jsp";
        }
        if (user.isAdmin()) {
            return "/admin/users";
        }
        if (user.isExecutive()) {
            return "/board";
        }
        if (user.isDeptLeader()) {
            return "/summary";
        }
        return "/workbench";
    }

    public static String homeLabel(User user) {
        if (user == null) {
            return "登录";
        }
        if (user.isAdmin()) {
            return "用户管理";
        }
        if (user.isExecutive()) {
            return "数据看板";
        }
        if (user.isDeptLeader()) {
            return "汇总中心";
        }
        return "工作台";
    }
}
