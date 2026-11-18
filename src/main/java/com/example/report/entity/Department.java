package com.example.report.entity;

import java.io.Serializable;

/** 部门（两级树，parentId = 0 为顶级）。 */
public class Department implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private long parentId;
    private String deptName;
    private int sortOrder;
    /** 联表统计出的部门人数，非表字段。 */
    private int userCount;

    public Department() {
    }

    public Department(Long id, String deptName, long parentId) {
        this.id = id;
        this.deptName = deptName;
        this.parentId = parentId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getParentId() {
        return parentId;
    }

    public void setParentId(long parentId) {
        this.parentId = parentId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public int getUserCount() {
        return userCount;
    }

    public void setUserCount(int userCount) {
        this.userCount = userCount;
    }

    public boolean isRoot() {
        return parentId == 0L;
    }
}
