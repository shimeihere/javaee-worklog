package com.example.report.dao;

import com.example.report.dto.ReportRow;
import com.example.report.entity.DailyReport;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 日报 Dao。
 *
 * 防重复提交 / 并发提交的核心就在这两句 SQL 的 where 条件上：
 *   UPDATE ... SET status = 1 WHERE id = ? AND user_id = ? AND status = 0
 * 受影响行数为 1 才算提交成功；返回 0 说明已经被别的请求提交过了（或者根本不是自己的日报）。
 * 配合 BaseDao.executeInTransaction，内容和状态要么一起成功、要么一起回滚。
 */
public class DailyReportDao extends BaseDao {

    private static final String ROW_SELECT =
            "SELECT r.id, r.user_id, r.project_id, r.report_date, r.content_done, r.content_plan, r.hours, r.status, "
          + "       u.real_name, d.dept_name, p.project_name "
          + "FROM daily_report r "
          + "LEFT JOIN sys_user u ON u.id = r.user_id "
          + "LEFT JOIN department d ON d.id = u.dept_id "
          + "LEFT JOIN project p ON p.id = r.project_id ";

    private ReportRow mapRow(ResultSet rs) throws SQLException {
        ReportRow row = new ReportRow();
        row.setId(Long.valueOf(rs.getLong("id")));
        row.setUserId(Long.valueOf(rs.getLong("user_id")));
        long projectId = rs.getLong("project_id");
        row.setProjectId(rs.wasNull() ? null : Long.valueOf(projectId));
        row.setReportDate(rs.getDate("report_date"));
        row.setContentDone(rs.getString("content_done"));
        row.setContentPlan(rs.getString("content_plan"));
        row.setHours(rs.getDouble("hours"));
        row.setStatus(rs.getInt("status"));
        row.setUserName(rs.getString("real_name"));
        row.setDeptName(rs.getString("dept_name"));
        row.setProjectName(rs.getString("project_name"));
        return row;
    }

    private DailyReport mapEntity(ResultSet rs) throws SQLException {
        DailyReport r = new DailyReport();
        r.setId(Long.valueOf(rs.getLong("id")));
        r.setUserId(Long.valueOf(rs.getLong("user_id")));
        long projectId = rs.getLong("project_id");
        r.setProjectId(rs.wasNull() ? null : Long.valueOf(projectId));
        r.setReportDate(rs.getDate("report_date"));
        r.setContentDone(rs.getString("content_done"));
        r.setContentPlan(rs.getString("content_plan"));
        r.setHours(rs.getDouble("hours"));
        r.setStatus(rs.getInt("status"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        return r;
    }

    // ==================== 查询 ====================

    public DailyReport findByUserAndDate(long userId, Date date) {
        return queryOne("SELECT * FROM daily_report WHERE user_id = ? AND report_date = ?",
                this::mapEntity, Long.valueOf(userId), date);
    }

    public DailyReport findById(long id) {
        return queryOne("SELECT * FROM daily_report WHERE id = ?", this::mapEntity, Long.valueOf(id));
    }

    /** 我的日报列表，status 为 null 时不筛状态。 */
    public List<ReportRow> listByUser(long userId, Integer status) {
        if (status == null) {
            return queryList(ROW_SELECT + "WHERE r.user_id = ? ORDER BY r.report_date DESC, r.id DESC LIMIT 60",
                    this::mapRow, Long.valueOf(userId));
        }
        return queryList(ROW_SELECT + "WHERE r.user_id = ? AND r.status = ? "
                + "ORDER BY r.report_date DESC, r.id DESC LIMIT 60",
                this::mapRow, Long.valueOf(userId), status);
    }

    /**
     * 我的看板「日报记录」：状态 / 起始日 / 项目三个条件随意组合，传 null 表示不限。
     *
     * 在 SQL 里过滤而不是把全量取回来再在内存里筛：列表本身带 LIMIT，
     * 先截断再筛选会漏掉被截掉的那一段，用户会以为"我那天的日报没了"。
     */
    public List<ReportRow> listByUserFiltered(long userId, Integer status, Date from, Long projectId, int limit) {
        StringBuilder sql = new StringBuilder(ROW_SELECT).append("WHERE r.user_id = ?");
        List<Object> args = new ArrayList<Object>();
        args.add(Long.valueOf(userId));
        if (status != null) {
            sql.append(" AND r.status = ?");
            args.add(status);
        }
        if (from != null) {
            sql.append(" AND r.report_date >= ?");
            args.add(from);
        }
        if (projectId != null) {
            sql.append(" AND r.project_id = ?");
            args.add(projectId);
        }
        sql.append(" ORDER BY r.report_date DESC, r.id DESC LIMIT ?");
        args.add(Integer.valueOf(limit));
        return queryList(sql.toString(), this::mapRow, args.toArray());
    }

    /**
     * 最近一份草稿：工作台「待提交草稿」卡片要能直接落到"是哪一份"，
     * 所以按日期倒序取一条，不带整张列表。
     */
    public ReportRow findLatestDraft(long userId) {
        return queryOne(ROW_SELECT + "WHERE r.user_id = ? AND r.status = 0 "
                + "ORDER BY r.report_date DESC, r.id DESC LIMIT 1",
                this::mapRow, Long.valueOf(userId));
    }

    /** 部门汇总：本部门某时间段的所有日报明细。 */
    public List<ReportRow> listByDeptRange(long deptId, Date from, Date to) {
        return queryList(ROW_SELECT + "WHERE u.dept_id = ? AND r.report_date BETWEEN ? AND ? "
                + "ORDER BY r.report_date DESC, u.id", this::mapRow,
                Long.valueOf(deptId), from, to);
    }

    /** 全公司某时间段的日报明细（高管下钻用）。 */
    public List<ReportRow> listByRange(Date from, Date to) {
        return queryList(ROW_SELECT + "WHERE r.report_date BETWEEN ? AND ? ORDER BY r.report_date DESC, u.id",
                this::mapRow, from, to);
    }

    /** 指定人员的明细（汇总中心点开某人时用）。 */
    public List<ReportRow> listByUserRange(long userId, Date from, Date to) {
        return queryList(ROW_SELECT + "WHERE r.user_id = ? AND r.report_date BETWEEN ? AND ? "
                + "ORDER BY r.report_date DESC", this::mapRow, Long.valueOf(userId), from, to);
    }

    /**
     * 汇总中心下钻明细：只要已提交的。
     * 草稿是填写人自己的半成品，上级不应该在汇总里看到 —— 汇总的「日报数」也只数 status = 1。
     */
    public List<ReportRow> listSubmittedByUserRange(long userId, Date from, Date to) {
        return queryList(ROW_SELECT + "WHERE r.user_id = ? AND r.status = 1 "
                + "AND r.report_date BETWEEN ? AND ? ORDER BY r.report_date DESC, r.id DESC",
                this::mapRow, Long.valueOf(userId), from, to);
    }

    /** 日历页：某月区间内的日报（只取需要的列）。 */
    public List<DailyReport> listRange(long userId, Date from, Date to) {
        return queryList("SELECT id, user_id, project_id, report_date, content_done, content_plan, hours, status, "
                + "created_at, updated_at FROM daily_report WHERE user_id = ? AND report_date BETWEEN ? AND ?",
                this::mapEntity, Long.valueOf(userId), from, to);
    }

    // ==================== 写操作 ====================

    public long insert(DailyReport r) {
        return insertReturnKey("INSERT INTO daily_report "
                + "(user_id, project_id, report_date, content_done, content_plan, hours, status) "
                + "VALUES (?,?,?,?,?,?,?)",
                r.getUserId(), r.getProjectId(), r.getReportDate(), r.getContentDone(), r.getContentPlan(),
                Double.valueOf(r.getHours()), Integer.valueOf(r.getStatus()));
    }

    /** 保存草稿：只有「自己的 + 还是草稿」的行才能被改，别人的 / 已提交的天然命中 0 行。 */
    public int updateDraft(long id, long userId, Long projectId, String done, String plan, double hours) {
        return update("UPDATE daily_report SET project_id = ?, content_done = ?, content_plan = ?, hours = ? "
                + "WHERE id = ? AND user_id = ? AND status = 0",
                projectId, done, plan, Double.valueOf(hours), Long.valueOf(id), Long.valueOf(userId));
    }

    /** 提交：内容与状态在同一条 SQL 里落库，status = 0 是乐观锁条件。 */
    public int submitWithContent(long id, long userId, Long projectId, String done, String plan, double hours) {
        return update("UPDATE daily_report SET project_id = ?, content_done = ?, content_plan = ?, hours = ?, "
                + "status = 1, updated_at = NOW() WHERE id = ? AND user_id = ? AND status = 0",
                projectId, done, plan, Double.valueOf(hours), Long.valueOf(id), Long.valueOf(userId));
    }

    /** 仅改状态（保存草稿后再点提交）。 */
    public int submit(long id, long userId) {
        return update("UPDATE daily_report SET status = 1, updated_at = NOW() "
                + "WHERE id = ? AND user_id = ? AND status = 0", Long.valueOf(id), Long.valueOf(userId));
    }

    /** 撤回：已提交 -> 草稿，同样用 status 条件防并发。 */
    public int withdraw(long id, long userId) {
        return update("UPDATE daily_report SET status = 0, updated_at = NOW() "
                + "WHERE id = ? AND user_id = ? AND status = 1", Long.valueOf(id), Long.valueOf(userId));
    }

    public int deleteDraft(long id, long userId) {
        return update("DELETE FROM daily_report WHERE id = ? AND user_id = ? AND status = 0",
                Long.valueOf(id), Long.valueOf(userId));
    }

    // ==================== 统计（工作台 / 首页小数字） ====================

    public long countByStatus(long userId, int status) {
        return queryLong("SELECT COUNT(*) FROM daily_report WHERE user_id = ? AND status = ?",
                Long.valueOf(userId), Integer.valueOf(status));
    }

    public long countSubmittedInRange(long userId, Date from, Date to) {
        return queryLong("SELECT COUNT(*) FROM daily_report WHERE user_id = ? AND status = 1 "
                + "AND report_date BETWEEN ? AND ?", Long.valueOf(userId), from, to);
    }

    public double sumHoursInRange(long userId, Date from, Date to) {
        return queryDouble("SELECT COALESCE(SUM(hours),0) FROM daily_report WHERE user_id = ? "
                + "AND report_date BETWEEN ? AND ?", Long.valueOf(userId), from, to);
    }

    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM daily_report");
    }

    public long countAllSubmitted() {
        return queryLong("SELECT COUNT(*) FROM daily_report WHERE status = 1");
    }

    public double sumAllHours() {
        return queryDouble("SELECT COALESCE(SUM(hours),0) FROM daily_report");
    }

    /** 某人最近一条日报的日期（工作台"最近填报"）。 */
    public Date lastDate(long userId) {
        return queryOne("SELECT MAX(report_date) FROM daily_report WHERE user_id = ?",
                rs -> rs.getDate(1), Long.valueOf(userId));
    }

    public boolean existsAny() {
        return queryLong("SELECT COUNT(*) FROM daily_report") > 0;
    }
}
