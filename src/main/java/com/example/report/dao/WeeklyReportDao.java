package com.example.report.dao;

import com.example.report.dto.WeeklyRow;
import com.example.report.entity.WeeklyReport;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 周报 Dao：一人一周一份，start_date 恒为周一。 */
public class WeeklyReportDao extends BaseDao {

    private static final String ROW_SELECT =
            "SELECT w.id, w.user_id, w.project_id, w.start_date, w.end_date, w.summary, w.plan, w.status, "
          + "       u.real_name, d.dept_name, p.project_name "
          + "FROM weekly_report w "
          + "LEFT JOIN sys_user u ON u.id = w.user_id "
          + "LEFT JOIN department d ON d.id = u.dept_id "
          + "LEFT JOIN project p ON p.id = w.project_id ";

    private WeeklyRow mapRow(ResultSet rs) throws SQLException {
        WeeklyRow row = new WeeklyRow();
        row.setId(Long.valueOf(rs.getLong("id")));
        row.setUserId(Long.valueOf(rs.getLong("user_id")));
        row.setStartDate(rs.getDate("start_date"));
        row.setEndDate(rs.getDate("end_date"));
        row.setSummary(rs.getString("summary"));
        row.setPlan(rs.getString("plan"));
        row.setStatus(rs.getInt("status"));
        row.setUserName(rs.getString("real_name"));
        row.setDeptName(rs.getString("dept_name"));
        row.setProjectName(rs.getString("project_name"));
        return row;
    }

    private WeeklyReport mapEntity(ResultSet rs) throws SQLException {
        WeeklyReport w = new WeeklyReport();
        w.setId(Long.valueOf(rs.getLong("id")));
        w.setUserId(Long.valueOf(rs.getLong("user_id")));
        long projectId = rs.getLong("project_id");
        w.setProjectId(rs.wasNull() ? null : Long.valueOf(projectId));
        w.setStartDate(rs.getDate("start_date"));
        w.setEndDate(rs.getDate("end_date"));
        w.setSummary(rs.getString("summary"));
        w.setPlan(rs.getString("plan"));
        w.setStatus(rs.getInt("status"));
        w.setCreatedAt(rs.getTimestamp("created_at"));
        w.setUpdatedAt(rs.getTimestamp("updated_at"));
        return w;
    }

    public WeeklyReport findByUserAndWeek(long userId, Date monday) {
        return queryOne("SELECT * FROM weekly_report WHERE user_id = ? AND start_date = ?",
                this::mapEntity, Long.valueOf(userId), monday);
    }

    public WeeklyReport findById(long id) {
        return queryOne("SELECT * FROM weekly_report WHERE id = ?", this::mapEntity, Long.valueOf(id));
    }

    public List<WeeklyRow> listByUser(long userId, Integer status) {
        if (status == null) {
            return queryList(ROW_SELECT + "WHERE w.user_id = ? ORDER BY w.start_date DESC LIMIT 40",
                    this::mapRow, Long.valueOf(userId));
        }
        return queryList(ROW_SELECT + "WHERE w.user_id = ? AND w.status = ? ORDER BY w.start_date DESC LIMIT 40",
                this::mapRow, Long.valueOf(userId), status);
    }

    /**
     * 我的看板「周报记录」：条件和日报一致，null 表示不限。
     * 时间条件卡 end_date（周日）而不是 start_date：跨在区间起点上的那一周仍然算"落在范围内"。
     */
    public List<WeeklyRow> listByUserFiltered(long userId, Integer status, Date from, Long projectId, int limit) {
        StringBuilder sql = new StringBuilder(ROW_SELECT).append("WHERE w.user_id = ?");
        List<Object> args = new ArrayList<Object>();
        args.add(Long.valueOf(userId));
        if (status != null) {
            sql.append(" AND w.status = ?");
            args.add(status);
        }
        if (from != null) {
            sql.append(" AND w.end_date >= ?");
            args.add(from);
        }
        if (projectId != null) {
            sql.append(" AND w.project_id = ?");
            args.add(projectId);
        }
        sql.append(" ORDER BY w.start_date DESC LIMIT ?");
        args.add(Integer.valueOf(limit));
        return queryList(sql.toString(), this::mapRow, args.toArray());
    }

    public List<WeeklyRow> listByDeptRange(long deptId, Date from, Date to) {
        return queryList(ROW_SELECT + "WHERE u.dept_id = ? AND w.start_date >= ? AND w.end_date <= ? "
                + "ORDER BY w.start_date DESC, u.id", this::mapRow, Long.valueOf(deptId), from, to);
    }

    public long insert(WeeklyReport w) {
        return insertReturnKey("INSERT INTO weekly_report "
                + "(user_id, project_id, start_date, end_date, summary, plan, status) VALUES (?,?,?,?,?,?,?)",
                w.getUserId(), w.getProjectId(), w.getStartDate(), w.getEndDate(), w.getSummary(), w.getPlan(),
                Integer.valueOf(w.getStatus()));
    }

    /** 草稿保存：已提交的周报不能被覆盖（status = 0 条件）。 */
    public int updateDraft(long id, long userId, Long projectId, String summary, String plan) {
        return update("UPDATE weekly_report SET project_id = ?, summary = ?, plan = ? "
                + "WHERE id = ? AND user_id = ? AND status = 0",
                projectId, summary, plan, Long.valueOf(id), Long.valueOf(userId));
    }

    public int submitWithContent(long id, long userId, Long projectId, String summary, String plan) {
        return update("UPDATE weekly_report SET project_id = ?, summary = ?, plan = ?, status = 1, updated_at = NOW() "
                + "WHERE id = ? AND user_id = ? AND status = 0",
                projectId, summary, plan, Long.valueOf(id), Long.valueOf(userId));
    }

    public int submit(long id, long userId) {
        return update("UPDATE weekly_report SET status = 1, updated_at = NOW() "
                + "WHERE id = ? AND user_id = ? AND status = 0", Long.valueOf(id), Long.valueOf(userId));
    }

    /**
     * 撤回周报。窗口下界写在 SQL 里（start_date &gt;= from），不只在 Servlet 判，
     * 避免绕过页面直接构造 POST 时把很旧的周报也撤回来 —— 下钻明细只列已提交的记录，
     * 一撤回就整条从负责人视野里消失，事后无从对账。
     */
    public int withdraw(long id, long userId, Date minStart) {
        return update("UPDATE weekly_report SET status = 0, updated_at = NOW() "
                + "WHERE id = ? AND user_id = ? AND status = 1 AND start_date >= ?",
                Long.valueOf(id), Long.valueOf(userId), minStart);
    }

    public long countByUserAndStatus(long userId, int status) {
        return queryLong("SELECT COUNT(*) FROM weekly_report WHERE user_id = ? AND status = ?",
                Long.valueOf(userId), Integer.valueOf(status));
    }
}
