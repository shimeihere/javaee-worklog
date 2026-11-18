package com.example.report.dao;

import com.example.report.util.JDBCUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 所有 Dao 的基类：连接获取、资源关闭、手写事务（含回滚）、以及通用模板方法。
 *
 * 为什么事务要靠 ThreadLocal 绑定连接？
 * 把 Connection 存成 static 字段时，线程 A 的 commit 会把线程 B 尚未完成的半截事务一起提交，
 * 线程 B 的 rollback 又会把线程 A 已写入的数据撤销 —— 这就是并发提交异常。
 * 正确做法：一条线程一个 Connection，用 ThreadLocal 绑定，commit / rollback 只作用于本线程。
 */
public abstract class BaseDao {

    /** 当前线程绑定的事务连接；不在事务中时为 null。 */
    private static final ThreadLocal<Connection> TX_CONNECTION = new ThreadLocal<Connection>();

    // ==================================================================
    // 一、连接与关闭
    // ==================================================================

    /** 事务内复用 ThreadLocal 里的那条连接；非事务场景从 Druid 池新取一条。 */
    protected Connection getConnection() throws SQLException {
        Connection txConn = TX_CONNECTION.get();
        if (txConn != null && !txConn.isClosed()) {
            return txConn;
        }
        return JDBCUtils.getConnection();
    }

    /**
     * 按 ResultSet -> Statement -> Connection 的顺序关闭。
     * 事务连接不在这里关闭，由 releaseTransaction() 统一归还；
     * 否则事务中途一句 close 就把连接还回池里，后面的 SQL 会跑到别的连接上，事务静默失效。
     */
    protected void close(Connection conn, Statement stmt, ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
                // 释放失败不抛，避免覆盖真正的业务异常
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException ignored) {
                // ignored
            }
        }
        if (conn != null && conn != TX_CONNECTION.get()) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // ignored
            }
        }
    }

    // ==================================================================
    // 二、手动事务：begin / commit / rollback / release
    // ==================================================================

    /** 开启事务：取连接、关自动提交、绑定当前线程。重复开启视为编码错误。 */
    protected void beginTransaction() throws SQLException {
        if (TX_CONNECTION.get() != null) {
            throw new IllegalStateException("当前线程已存在未结束的事务，禁止嵌套开启");
        }
        Connection conn = JDBCUtils.getConnection();
        conn.setAutoCommit(false);   // 关键：手动提交
        TX_CONNECTION.set(conn);
    }

    /** 提交事务（不归还连接，最后统一由 releaseTransaction 归还）。 */
    protected void commit() {
        Connection conn = TX_CONNECTION.get();
        if (conn == null) {
            return;
        }
        try {
            conn.commit();
        } catch (SQLException e) {
            rollback();
            throw new DaoException("事务提交失败，已尝试回滚", e);
        }
    }

    /** 回滚事务：只回滚本线程自己的连接。 */
    protected void rollback() {
        Connection conn = TX_CONNECTION.get();
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException e) {
            System.err.println("[BaseDao] 事务回滚失败: " + e.getMessage());
        }
    }

    /** 归还事务连接：先解绑 ThreadLocal，再复位 autoCommit，最后关闭（还池）。顺序不能颠倒。 */
    protected void releaseTransaction() {
        Connection conn = TX_CONNECTION.get();
        if (conn == null) {
            return;
        }
        TX_CONNECTION.remove();
        try {
            if (!conn.isClosed()) {
                conn.setAutoCommit(true);
                conn.close();
            }
        } catch (SQLException e) {
            System.err.println("[BaseDao] 事务连接归还失败: " + e.getMessage());
        }
    }

    /** 模板方法：开事务 -> 执行业务 -> 提交 / 回滚 -> 归还连接。 */
    public <T> T executeInTransaction(TransactionCallback<T> callback) {
        try {
            beginTransaction();
            T result = callback.doInTransaction();
            commit();
            return result;
        } catch (RuntimeException e) {
            rollback();
            throw e;
        } catch (Exception e) {
            rollback();
            throw new DaoException("事务执行失败，已回滚", e);
        } finally {
            releaseTransaction();
        }
    }

    // ==================================================================
    // 三、通用模板方法
    // ==================================================================

    /** 执行 INSERT / UPDATE / DELETE，返回受影响行数。 */
    protected int update(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            bindParams(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("执行更新失败: " + sql, e);
        } finally {
            close(conn, ps, null);
        }
    }

    /** 执行 INSERT 并返回自增主键（填项目、填日报都要拿到新 id）。 */
    protected long insertReturnKey(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            bindParams(ps, params);
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DaoException("插入失败: " + sql, e);
        } finally {
            close(conn, ps, rs);
        }
    }

    /** 查询多行。 */
    protected <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<T> list = new ArrayList<T>();
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            bindParams(ps, params);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapper.map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DaoException("执行查询失败: " + sql, e);
        } finally {
            close(conn, ps, rs);
        }
    }

    /** 查询单行，无结果返回 null。 */
    protected <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = queryList(sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 聚合查询：COUNT / SUM 这类单值结果。 */
    protected long queryLong(String sql, Object... params) {
        Long value = queryOne(sql, new RowMapper<Long>() {
            public Long map(ResultSet rs) throws SQLException {
                return Long.valueOf(rs.getLong(1));
            }
        }, params);
        return value == null ? 0L : value.longValue();
    }

    /** 聚合查询：AVG / SUM(小数) 这类单值结果。 */
    protected double queryDouble(String sql, Object... params) {
        Double value = queryOne(sql, new RowMapper<Double>() {
            public Double map(ResultSet rs) throws SQLException {
                return Double.valueOf(rs.getDouble(1));
            }
        }, params);
        return value == null ? 0D : value.doubleValue();
    }

    /** 生成 "?,?,?" 占位符，供 IN (...) 动态条件使用。 */
    protected static String marks(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('?');
        }
        return sb.toString();
    }

    /** 按顺序绑定占位符参数，全部走 PreparedStatement，天然防注入。 */
    private void bindParams(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }
}
