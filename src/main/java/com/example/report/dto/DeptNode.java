package com.example.report.dto;

import java.util.ArrayList;
import java.util.List;

/** 部门树节点（部门管理页按层级缩进渲染）。 */
public class DeptNode {

    private Long id;
    private long parentId;
    private String name;
    private int userCount;
    private int sortOrder;
    private int depth;
    private List<DeptNode> children = new ArrayList<DeptNode>();

    public boolean hasChildren() {
        return !children.isEmpty();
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getUserCount() {
        return userCount;
    }

    public void setUserCount(int userCount) {
        this.userCount = userCount;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public List<DeptNode> getChildren() {
        return children;
    }

    public void setChildren(List<DeptNode> children) {
        this.children = children;
    }
}
