package com.example.report.dao;

import com.example.report.entity.Department;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** 部门 Dao：两级树，parent_id = 0 为顶级。 */
public class DepartmentDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT d.id, d.parent_id, d.dept_name, d.sort_order, "
          + "       (SELECT COUNT(*) FROM sys_user u WHERE u.dept_id = d.id) AS user_count "
          + "FROM department d ";

    private Department map(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(Long.valueOf(rs.getLong("id")));
        d.setParentId(rs.getLong("parent_id"));
        d.setDeptName(rs.getString("dept_name"));
        d.setSortOrder(rs.getInt("sort_order"));
        d.setUserCount(rs.getInt("user_count"));
        return d;
    }

    public List<Department> listAll() {
        return queryList(BASE_SELECT + "ORDER BY d.parent_id, d.sort_order, d.id", this::map);
    }

    public Department findById(long id) {
        return queryOne(BASE_SELECT + "WHERE d.id = ?", this::map, Long.valueOf(id));
    }

    /**
     * 按名称查部门。dept_name 上有唯一键 uk_dept_name（全局唯一，不是同级唯一），
     * 新增 / 改名之前必须先查，否则直接撞唯一键抛异常，用户看到的是一张 500 页。
     */
    public Department findByName(String name) {
        return queryOne(BASE_SELECT + "WHERE d.dept_name = ? LIMIT 1", this::map, name);
    }

    public long insert(long parentId, String name, int sortOrder) {
        return insertReturnKey("INSERT INTO department (parent_id, dept_name, sort_order) VALUES (?,?,?)",
                Long.valueOf(parentId), name, Integer.valueOf(sortOrder));
    }

    public int update(long id, long parentId, String name, int sortOrder) {
        return update("UPDATE department SET parent_id = ?, dept_name = ?, sort_order = ? WHERE id = ?",
                Long.valueOf(parentId), name, Integer.valueOf(sortOrder), Long.valueOf(id));
    }

    public int delete(long id) {
        return update("DELETE FROM department WHERE id = ?", Long.valueOf(id));
    }

    public long countUsers(long deptId) {
        return queryLong("SELECT COUNT(*) FROM sys_user WHERE dept_id = ?", Long.valueOf(deptId));
    }

    public long countChildren(long parentId) {
        return queryLong("SELECT COUNT(*) FROM department WHERE parent_id = ?", Long.valueOf(parentId));
    }

    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM department WHERE parent_id > 0");
    }
}
