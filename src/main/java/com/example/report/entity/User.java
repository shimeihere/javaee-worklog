package com.example.report.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 系统用户（纯 POJO，无任何框架注解）。
 * role 用 String 承载，业务代码一律与常量比较，不在 Servlet / JSP 里硬编码 "ADMIN"。
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ROLE_EMPLOYEE = "EMPLOYEE";
    public static final String ROLE_DEPT_LEADER = "DEPT_LEADER";
    public static final String ROLE_EXECUTIVE = "EXECUTIVE";
    public static final String ROLE_ADMIN = "ADMIN";

    public static final int STATUS_NORMAL = 0;
    public static final int STATUS_DISABLED = 1;

    /** 新建 / 重置后的统一初始密码（演示期明文，正式环境应存 BCrypt 摘要）。 */
    public static final String DEFAULT_PASSWORD = "123456";

    private Long id;
    private String username;
    private String password;
    private String realName;
    private String role;
    private Long deptId;
    private int status;
    private Timestamp createdAt;
    /** 联表带出的部门名称，非表字段。 */
    private String deptName;

    public User() {
    }

    // ---------------- 角色判断（供 Filter / JSP 复用） ----------------

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean isEmployee() {
        return ROLE_EMPLOYEE.equals(role);
    }

    public boolean isDeptLeader() {
        return ROLE_DEPT_LEADER.equals(role);
    }

    public boolean isExecutive() {
        return ROLE_EXECUTIVE.equals(role);
    }

    /** 能填报日报 / 周报：员工与部门负责人。 */
    public boolean isFiller() {
        return isEmployee() || isDeptLeader();
    }

    /** 能看汇总与数据看板：高管（全公司）与部门负责人（本部门）。 */
    public boolean canAnalyze() {
        return isExecutive() || isDeptLeader();
    }

    public String getRoleLabel() {
        if (isAdmin()) {
            return "系统管理员";
        }
        if (isEmployee()) {
            return "员工";
        }
        if (isDeptLeader()) {
            return "部门负责人";
        }
        if (isExecutive()) {
            return "高管";
        }
        return "未知角色";
    }

    /** 头像用的姓名首字。 */
    public String getInitial() {
        return realName == null || realName.isEmpty() ? "?" : realName.substring(0, 1);
    }

    // ---------------- getter / setter ----------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "', role='" + role + "', deptId=" + deptId + '}';
    }
}
