package com.example.report.dao;

import com.example.report.entity.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户 Dao。
 * 所有查询都走 PreparedStatement 占位符 —— 登录时输入 ' or '1'='1 也只是普通字符串。
 */
public class UserDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT u.id, u.username, u.password, u.real_name, u.role, u.dept_id, u.status, u.created_at, "
          + "       d.dept_name "
          + "FROM sys_user u LEFT JOIN department d ON d.id = u.dept_id ";

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(Long.valueOf(rs.getLong("id")));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRealName(rs.getString("real_name"));
        u.setRole(rs.getString("role"));
        long deptId = rs.getLong("dept_id");
        u.setDeptId(rs.wasNull() ? null : Long.valueOf(deptId));
        u.setStatus(rs.getInt("status"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        u.setDeptName(rs.getString("dept_name"));
        return u;
    }

    public User findByUsername(String username) {
        return queryOne(BASE_SELECT + "WHERE u.username = ?", this::map, username);
    }

    public User findById(long id) {
        return queryOne(BASE_SELECT + "WHERE u.id = ?", this::map, Long.valueOf(id));
    }

    /** 全部用户（系统设置 - 用户管理默认列表）。 */
    public List<User> listAll() {
        return queryList(BASE_SELECT + "ORDER BY u.id", this::map);
    }

    public List<User> listByDept(long deptId) {
        return queryList(BASE_SELECT + "WHERE u.dept_id = ? ORDER BY u.id", this::map, Long.valueOf(deptId));
    }

    /**
     * 项目成员：走 project_member 关联表，而不是从日报里反推 ——
     * 刚分配还没填报的成员也应该出现在名单里。
     */
    public List<User> listByProject(long projectId) {
        return queryList(BASE_SELECT + "JOIN project_member m ON m.user_id = u.id "
                + "WHERE m.project_id = ? ORDER BY u.id", this::map, Long.valueOf(projectId));
    }

    /** 能填报的人（员工 + 负责人），用于汇总中心的分母。 */
    public List<User> listFillers() {
        return queryList(BASE_SELECT + "WHERE u.role IN ('EMPLOYEE','DEPT_LEADER') ORDER BY u.dept_id, u.id", this::map);
    }

    public List<User> listByRole(String role) {
        return queryList(BASE_SELECT + "WHERE u.role = ? ORDER BY u.id", this::map, role);
    }

    /** 用户管理的关键字 + 角色 + 部门三条件筛选（动态拼 where，参数仍走占位符）。 */
    public List<User> search(String keyword, String role, Long deptId) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (u.username LIKE ? OR u.real_name LIKE ?) ");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }
        if (role != null && !role.isEmpty()) {
            sql.append("AND u.role = ? ");
            params.add(role);
        }
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        sql.append("ORDER BY u.id");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    public long insert(User user) {
        return insertReturnKey(
                "INSERT INTO sys_user (username, password, real_name, role, dept_id, status) VALUES (?,?,?,?,?,?)",
                user.getUsername(), user.getPassword(), user.getRealName(), user.getRole(),
                user.getDeptId(), Integer.valueOf(user.getStatus()));
    }

    /**
     * 批量插入（原生 JDBC 批量处理，答辩重点）：
     * 同一条 SQL 只 prepare 一次，逐行 addBatch()，最后 executeBatch() 一次性发往数据库。
     *
     * 为什么要包在事务里：executeBatch 中途某行违反唯一键会抛 BatchUpdateException，
     * 抛出时这一批已执行的行状态不确定；整批放在一个事务里，失败就回滚，
     * 再由上层决定是逐条重试还是整批放弃，数据库里不会留半截数据。
     *
     * @return 实际写入的行数
     */
    public int batchInsert(final List<User> users) {
        if (users == null || users.isEmpty()) {
            return 0;
        }
        return executeInTransaction(new TransactionCallback<Integer>() {
            public Integer doInTransaction() throws Exception {
                Connection conn = getConnection();
                PreparedStatement ps = null;
                try {
                    ps = conn.prepareStatement(
                            "INSERT INTO sys_user (username, password, real_name, role, dept_id, status) "
                          + "VALUES (?,?,?,?,?,?)");
                    for (User u : users) {
                        ps.setString(1, u.getUsername());
                        ps.setString(2, u.getPassword());
                        ps.setString(3, u.getRealName());
                        ps.setString(4, u.getRole());
                        ps.setObject(5, u.getDeptId());
                        ps.setInt(6, u.getStatus());
                        ps.addBatch();
                    }
                    int[] counts = ps.executeBatch();
                    int total = 0;
                    for (int i = 0; i < counts.length; i++) {
                        // SUCCESS_NO_INFO(-2)：驱动无法给出精确行数，但这一行确实写成功了
                        if (counts[i] > 0 || counts[i] == Statement.SUCCESS_NO_INFO) {
                            total++;
                        }
                    }
                    return Integer.valueOf(total);
                } finally {
                    close(conn, ps, null);   // 事务连接不会被这里关掉，交给 releaseTransaction
                }
            }
        }).intValue();
    }

    /**
     * 一次查出这批账号里已经存在的那些（批量导入前做去重预检）。
     * 逐个 findByUsername 会打出 N 条 SQL，这里拼一条 IN，按 200 个一组切分防止占位符过多。
     */
    public Set<String> existingUsernames(Collection<String> usernames) {
        Set<String> exists = new LinkedHashSet<String>();
        if (usernames == null || usernames.isEmpty()) {
            return exists;
        }
        List<String> all = new ArrayList<String>(usernames);
        int chunk = 200;
        for (int from = 0; from < all.size(); from += chunk) {
            List<String> part = all.subList(from, Math.min(from + chunk, all.size()));
            String sql = "SELECT username FROM sys_user WHERE username IN (" + marks(part.size()) + ")";
            List<String> hits = queryList(sql, new RowMapper<String>() {
                public String map(ResultSet rs) throws SQLException {
                    return rs.getString("username");
                }
            }, part.toArray());
            exists.addAll(hits);
        }
        return exists;
    }

    public int update(User user) {
        return update("UPDATE sys_user SET real_name = ?, role = ?, dept_id = ?, status = ? WHERE id = ?",
                user.getRealName(), user.getRole(), user.getDeptId(), Integer.valueOf(user.getStatus()),
                user.getId());
    }

    public int updateStatus(long id, int status) {
        return update("UPDATE sys_user SET status = ? WHERE id = ?", Integer.valueOf(status), Long.valueOf(id));
    }

    public int updatePassword(long id, String password) {
        return update("UPDATE sys_user SET password = ? WHERE id = ?", password, Long.valueOf(id));
    }

    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM sys_user");
    }

    public long countByDept(long deptId) {
        return queryLong("SELECT COUNT(*) FROM sys_user WHERE dept_id = ?", Long.valueOf(deptId));
    }

    public long countFillers() {
        return queryLong("SELECT COUNT(*) FROM sys_user WHERE role IN ('EMPLOYEE','DEPT_LEADER') AND status = 0");
    }

    public long countByRole(String role) {
        return queryLong("SELECT COUNT(*) FROM sys_user WHERE role = ?", role);
    }
}
