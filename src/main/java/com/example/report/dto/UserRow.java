package com.example.report.dto;

import com.example.report.util.DateUtils;

import java.sql.Timestamp;

/** 用户管理列表行。 */
public class UserRow {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private Long deptId;
    private String deptName;
    private int status;
    private Timestamp createdAt;
    private String projectNames;

    public String getRoleLabel() {
        if ("ADMIN".equals(role)) {
            return "系统管理员";
        }
        if ("EXECUTIVE".equals(role)) {
            return "高管";
        }
        if ("DEPT_LEADER".equals(role)) {
            return "部门负责人";
        }
        return "员工";
    }

    public String getStatusLabel() {
        return status == 0 ? "正常" : "已禁用";
    }

    public boolean isDisabled() {
        return status != 0;
    }

    public String getCreatedText() {
        return DateUtils.format(createdAt);
    }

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

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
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

    public String getProjectNames() {
        return projectNames;
    }

    public void setProjectNames(String projectNames) {
        this.projectNames = projectNames;
    }
}
