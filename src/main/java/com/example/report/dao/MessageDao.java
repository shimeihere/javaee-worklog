package com.example.report.dao;

import com.example.report.dto.MessageRow;
import com.example.report.entity.SysMessage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 站内信 Dao。 */
public class MessageDao extends BaseDao {

    private MessageRow map(ResultSet rs) throws SQLException {
        MessageRow m = new MessageRow();
        m.setId(Long.valueOf(rs.getLong("id")));
        m.setTitle(rs.getString("title"));
        m.setContent(rs.getString("content"));
        m.setMsgType(rs.getInt("msg_type"));
        m.setIsRead(rs.getInt("is_read"));
        m.setCreatedAt(rs.getTimestamp("created_at"));
        return m;
    }

    public List<MessageRow> listByUser(long userId, boolean onlyUnread) {
        String sql = "SELECT * FROM sys_message WHERE user_id = ? ";
        if (onlyUnread) {
            sql += "AND is_read = 0 ";
        }
        sql += "ORDER BY is_read ASC, created_at DESC LIMIT 100";
        return queryList(sql, this::map, Long.valueOf(userId));
    }

    public List<MessageRow> recentUnread(long userId, int limit) {
        return queryList("SELECT * FROM sys_message WHERE user_id = ? AND is_read = 0 "
                + "ORDER BY created_at DESC LIMIT " + limit, this::map, Long.valueOf(userId));
    }

    /** 消息中心分页列表：isRead / msgType 为空表示不限。 */
    public List<MessageRow> page(long userId, Integer isRead, Integer msgType, int offset, int limit) {
        List<Object> params = new ArrayList<Object>();
        String where = where(userId, isRead, msgType, params);
        params.add(Integer.valueOf(offset));
        params.add(Integer.valueOf(limit));
        return queryList("SELECT * FROM sys_message " + where
                + " ORDER BY is_read ASC, created_at DESC LIMIT ?, ?", this::map, params.toArray());
    }

    public long countFiltered(long userId, Integer isRead, Integer msgType) {
        List<Object> params = new ArrayList<Object>();
        String where = where(userId, isRead, msgType, params);
        return queryLong("SELECT COUNT(*) FROM sys_message " + where, params.toArray());
    }

    private String where(long userId, Integer isRead, Integer msgType, List<Object> params) {
        StringBuilder sql = new StringBuilder("WHERE user_id = ? ");
        params.add(Long.valueOf(userId));
        if (isRead != null) {
            sql.append("AND is_read = ? ");
            params.add(isRead);
        }
        if (msgType != null) {
            sql.append("AND msg_type = ? ");
            params.add(msgType);
        }
        return sql.toString();
    }

    public long countUnread(long userId) {
        return queryLong("SELECT COUNT(*) FROM sys_message WHERE user_id = ? AND is_read = 0", Long.valueOf(userId));
    }

    public int markRead(long id, long userId) {
        return update("UPDATE sys_message SET is_read = 1 WHERE id = ? AND user_id = ?",
                Long.valueOf(id), Long.valueOf(userId));
    }

    public int markAllRead(long userId) {
        return update("UPDATE sys_message SET is_read = 1 WHERE user_id = ? AND is_read = 0", Long.valueOf(userId));
    }

    public long insert(SysMessage msg) {
        return insertReturnKey("INSERT INTO sys_message (user_id, title, content, msg_type, is_read) "
                + "VALUES (?,?,?,?,0)", msg.getUserId(), msg.getTitle(), msg.getContent(),
                Integer.valueOf(msg.getMsgType()));
    }

    /** 催报去重：同一人同一天同标题只发一条，避免负责人连点几次刷屏。 */
    public boolean existsToday(long userId, String title) {
        return queryLong("SELECT COUNT(*) FROM sys_message WHERE user_id = ? AND title = ? "
                + "AND DATE(created_at) = CURDATE()", Long.valueOf(userId), title) > 0;
    }
}
