package com.example.report.dao;

import com.example.report.dto.AuditRow;
import com.example.report.entity.AuditLog;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** 操作审计 Dao：只写不删，管理员可查。 */
public class AuditDao extends BaseDao {

    /**
     * 明文密码兜底脱敏：审计日志长期保留、后台人人可查，密码一旦写进去就收不回来了。
     * 调用方都应该只写"重置了谁的密码"，这里再兜一层，防止以后新增的写操作漏改。
     * 只匹配「密码 + 可选连接词 + 4 位以上 ASCII 串」，不会误伤"密码规则""密码不符"这类说明文字。
     */
    private static final Pattern PASSWORD = Pattern.compile(
            "(密码\\s*(?:为|是|改成|改为|=|:|：)?\\s*)[A-Za-z0-9_@#$%^&*.!\\-]{4,}");

    private static String maskPassword(String detail) {
        if (detail == null || detail.isEmpty()) {
            return detail;
        }
        return PASSWORD.matcher(detail).replaceAll("$1******");
    }

    private AuditRow map(ResultSet rs) throws SQLException {
        AuditRow a = new AuditRow();
        a.setId(Long.valueOf(rs.getLong("id")));
        a.setOperatorName(rs.getString("operator_name"));
        a.setAction(rs.getString("action"));
        a.setTargetType(rs.getString("target_type"));
        long tid = rs.getLong("target_id");
        a.setTargetId(rs.wasNull() ? null : Long.valueOf(tid));
        a.setDetail(rs.getString("detail"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        return a;
    }

    public void insert(AuditLog log) {
        update("INSERT INTO sys_audit_log (operator_id, operator_name, action, target_type, target_id, detail) "
                + "VALUES (?,?,?,?,?,?)", log.getOperatorId(), log.getOperatorName(), log.getAction(),
                log.getTargetType(), log.getTargetId(), maskPassword(log.getDetail()));
    }

    public List<AuditRow> list(String keyword, String targetType, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM sys_audit_log WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (operator_name LIKE ? OR detail LIKE ?) ");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }
        if (targetType != null && !targetType.isEmpty()) {
            sql.append("AND target_type = ? ");
            params.add(targetType);
        }
        sql.append("ORDER BY created_at DESC, id DESC LIMIT ").append(limit);
        return queryList(sql.toString(), this::map, params.toArray());
    }

    public long count(String keyword, String targetType) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM sys_audit_log WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (operator_name LIKE ? OR detail LIKE ?) ");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }
        if (targetType != null && !targetType.isEmpty()) {
            sql.append("AND target_type = ? ");
            params.add(targetType);
        }
        return queryLong(sql.toString(), params.toArray());
    }
}
