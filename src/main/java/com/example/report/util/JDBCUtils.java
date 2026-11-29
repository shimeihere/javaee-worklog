package com.example.report.util;

import com.alibaba.druid.pool.DruidDataSourceFactory;

import javax.sql.DataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * JDBC 工具类：加载 druid.properties，全局唯一 DataSource，对外只暴露连接与关闭能力。
 * <p>
 * 铁律：这里只用 java.sql.* 与 Druid，不引任何 ORM / 框架。
 * 连接由 Druid 池管理，调用方拿到的一定是池化连接，close() 即为归还。
 */
public final class JDBCUtils {

    private static final String CONFIG_FILE = "druid.properties";

    private static final DataSource DATA_SOURCE;

    static {
        InputStream in = null;
        try {
            in = JDBCUtils.class.getClassLoader().getResourceAsStream(CONFIG_FILE);
            if (in == null) {
                throw new IllegalStateException("classpath 下找不到 " + CONFIG_FILE + "，请确认它在 src/main/resources 根目录");
            }
            Properties props = new Properties();
            props.load(in);
            // 部署机可用 -Dworklog.db.password=实际密码 覆盖配置文件中的密码，
            // 这样换环境不必改源码重新打包；属性不存在或为空时维持文件原值。
            String passwordOverride = System.getProperty("worklog.db.password");
            if (passwordOverride != null && !passwordOverride.trim().isEmpty()) {
                props.setProperty("password", passwordOverride.trim());
            }
            DATA_SOURCE = DruidDataSourceFactory.createDataSource(props);
        } catch (Exception e) {
            // 静态初始化失败必须立刻炸掉，否则后续拿到 null 数据源，报错点会漂移到业务层
            throw new ExceptionInInitializerError("Druid 连接池初始化失败: " + e.getMessage());
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                    // 关配置文件流失败无需处理
                }
            }
        }
    }

    private JDBCUtils() {
        // 工具类禁止实例化
    }

    public static DataSource getDataSource() {
        return DATA_SOURCE;
    }

    /**
     * 从连接池取一个连接，用完必须 close()（等价于归还池）。
     */
    public static Connection getConnection() throws SQLException {
        return DATA_SOURCE.getConnection();
    }

    /**
     * 统一释放资源。顺序固定：ResultSet -> Statement -> Connection，
     * 每个 close 独立 try-catch，保证前一个失败不影响后一个。
     */
    public static void close(Connection conn, Statement stmt, ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException ignored) {
                // 释放失败不向上抛，避免掩盖真正的业务异常
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException ignored) {
                // 同上
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // 同上
            }
        }
    }

    /**
     * 连接可用性自检：初始化完成后调用一次，能把「配置写错 / 库没建 / 账号密码不对」当场暴露出来。
     */
    public static boolean testConnection() {
        Connection conn = null;
        try {
            conn = getConnection();
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("[JDBCUtils] 数据库连接测试失败: " + e.getMessage());
            return false;
        } finally {
            close(conn, null, null);
        }
    }
}
