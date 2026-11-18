package com.example.report.dao;

import com.example.report.dto.StatItem;
import com.example.report.dto.SummaryRow;
import com.example.report.dto.UserRow;
import com.example.report.util.DateUtils;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计聚合 Dao（只读）。
 *
 * 为什么单独一个类：工作台 / 汇总中心 / 数据看板都是 GROUP BY 聚合，
 * 和「按 id 取一行」的日报 Dao 关注点完全不同，混在一起会越来越难读。
 *
 * 口径（与原型一致，必须能讲清楚）：
 *   1. 提交率分母 = 应提交人天 = 人数 × 区间内已过去的工作日数（周末不算）；
 *   2. 只统计 EMPLOYEE 与 DEPT_LEADER 两类人的日报（管理员 / 高管不填日报）；
 *   3. 部门负责人看本部门，高管看全公司 —— 通过 deptId 是否为空来控制。
 */
public class StatsDao extends BaseDao {

    /** 概览：总条数 / 已提交 / 草稿 / 工时 / 活跃人数。 */
    public Map<String, Object> overview(Date from, Date to, Long deptId) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total, "
              + "       COALESCE(SUM(CASE WHEN r.status = 1 THEN 1 ELSE 0 END),0) AS submitted, "
              + "       COALESCE(SUM(CASE WHEN r.status = 0 THEN 1 ELSE 0 END),0) AS drafts, "
              + "       COALESCE(SUM(r.hours),0) AS hours, "
              + "       COUNT(DISTINCT r.user_id) AS active "
              + "FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        final Map<String, Object> holder = result;
        queryList(sql.toString(), rs -> {
            holder.put("total", Long.valueOf(rs.getLong("total")));
            holder.put("submitted", Long.valueOf(rs.getLong("submitted")));
            holder.put("drafts", Long.valueOf(rs.getLong("drafts")));
            holder.put("hours", Double.valueOf(rs.getDouble("hours")));
            holder.put("active", Long.valueOf(rs.getLong("active")));
            return null;
        }, params.toArray());
        if (!result.containsKey("total")) {
            result.put("total", Long.valueOf(0));
            result.put("submitted", Long.valueOf(0));
            result.put("drafts", Long.valueOf(0));
            result.put("hours", Double.valueOf(0));
            result.put("active", Long.valueOf(0));
        }
        return result;
    }

    /** 按部门统计工时（看板柱状图）。 */
    public List<StatItem> hoursByDept(Date from, Date to) {
        return queryList("SELECT d.dept_name, COALESCE(SUM(r.hours),0) AS hours, "
                + "       COUNT(DISTINCT CASE WHEN r.status = 1 THEN r.user_id END) AS people "
                + "FROM department d "
                + "LEFT JOIN sys_user u ON u.dept_id = d.id AND u.role IN ('EMPLOYEE','DEPT_LEADER') "
                + "                       AND u.status = 0 "
                + "LEFT JOIN daily_report r ON r.user_id = u.id AND r.report_date BETWEEN ? AND ? "
                + "WHERE d.parent_id > 0 GROUP BY d.id, d.dept_name ORDER BY hours DESC",
                rs -> {
                    StatItem item = new StatItem(rs.getString("dept_name"), rs.getDouble("hours"));
                    item.setCount(rs.getLong("people"));
                    item.setExtra(rs.getLong("people") + " 人参与");
                    return item;
                }, from, to);
    }

    /** 按项目统计工时（看板环形图）。 */
    public List<StatItem> hoursByProject(Date from, Date to, Long deptScope, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.project_name, COALESCE(SUM(r.hours),0) AS hours, "
              + "       COUNT(DISTINCT r.user_id) AS people "
              + "FROM project p "
              + "LEFT JOIN daily_report r ON r.project_id = p.id AND r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        sql.append("WHERE 1 = 1 ");
        if (deptScope != null) {
            sql.append("AND p.dept_id = ? ");
            params.add(deptScope);
        }
        if (projectId != null) {
            sql.append("AND p.id = ? ");
            params.add(projectId);
        }
        sql.append("GROUP BY p.id, p.project_name ORDER BY hours DESC");
        return queryList(sql.toString(),
                rs -> {
                    StatItem item = new StatItem(rs.getString("project_name"), rs.getDouble("hours"));
                    item.setCount(rs.getLong("people"));
                    item.setExtra(rs.getLong("people") + " 人参与");
                    return item;
                }, params.toArray());
    }

    /** 按天趋势：把区间内没有数据的日子补 0，折线图不会断。 */
    public List<StatItem> trend(Date from, Date to, Long deptId, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.report_date, COUNT(*) AS total, "
              + "       SUM(CASE WHEN r.status = 1 THEN 1 ELSE 0 END) AS submitted, "
              + "       COALESCE(SUM(r.hours),0) AS hours "
              + "FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        if (projectId != null) {
            sql.append("AND r.project_id = ? ");
            params.add(projectId);
        }
        sql.append("GROUP BY r.report_date ORDER BY r.report_date");
        final Map<String, StatItem> map = new LinkedHashMap<String, StatItem>();
        queryList(sql.toString(), rs -> {
            java.sql.Date day = rs.getDate("report_date");
            StatItem item = new StatItem(day.toString().substring(5), rs.getLong("submitted"));
            item.setCount(rs.getLong("total"));
            item.setExtra(String.format("%.1f h", rs.getDouble("hours")));
            map.put(day.toString(), item);
            return item;
        }, params.toArray());

        List<StatItem> result = new ArrayList<StatItem>();
        java.time.LocalDate start = from.toLocalDate();
        java.time.LocalDate end = to.toLocalDate();
        for (java.time.LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            String key = d.toString();
            StatItem item = map.get(key);
            if (item == null) {
                item = new StatItem(key.substring(5), 0);
                item.setCount(0);
                item.setExtra("0 h");
            }
            result.add(item);
        }
        return result;
    }

    /** 工时排行榜：谁这段时间投得最多。 */
    public List<StatItem> ranking(Date from, Date to, Long deptId, int limit, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.real_name, COALESCE(SUM(r.hours),0) AS hours, "
              + "       COUNT(DISTINCT CASE WHEN r.status = 1 THEN r.report_date END) AS days "
              + "FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        if (projectId != null) {
            sql.append("AND r.project_id = ? ");
            params.add(projectId);
        }
        sql.append("GROUP BY u.id, u.real_name ORDER BY hours DESC LIMIT ").append(limit);
        return queryList(sql.toString(), rs -> {
            StatItem item = new StatItem(rs.getString("real_name"), rs.getDouble("hours"));
            item.setCount(rs.getLong("days"));
            item.setExtra(rs.getLong("days") + " 天有日报");
            return item;
        }, params.toArray());
    }

    /** 汇总中心 - 按人。deptId 为数据范围（null = 全公司），projectId 为可选的项目筛选。 */
    public List<SummaryRow> byUser(Date from, Date to, Long deptId, final int workdays, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.id, u.real_name, u.role, d.dept_name, "
              + "       COUNT(DISTINCT CASE WHEN r.status = 1 THEN r.report_date END) AS submitted, "
              + "       COALESCE(SUM(r.hours),0) AS hours, "
              + "       MAX(CASE WHEN r.status = 1 THEN r.report_date END) AS last_date "
              + "FROM sys_user u "
              + "LEFT JOIN department d ON d.id = u.dept_id "
              + "LEFT JOIN daily_report r ON r.user_id = u.id AND r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (projectId != null) {
            sql.append("AND r.project_id = ? ");
            params.add(projectId);
        }
        sql.append("WHERE u.role IN ('EMPLOYEE','DEPT_LEADER') AND u.status = 0 ");
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        sql.append("GROUP BY u.id, u.real_name, u.role, d.dept_name ORDER BY submitted DESC, hours DESC");
        return queryList(sql.toString(), rs -> {
            SummaryRow row = new SummaryRow();
            row.setId(Long.valueOf(rs.getLong("id")));
            row.setName(rs.getString("real_name"));
            row.setRoleCode(rs.getString("role"));
            row.setSub(rs.getString("dept_name") == null ? "—" : rs.getString("dept_name"));
            row.setMemberCount(1);
            row.setExpect(workdays);
            row.setSubmitted(rs.getInt("submitted"));
            row.setHours(rs.getDouble("hours"));
            row.setRate(DateUtils.rate(rs.getInt("submitted"), workdays));
            row.setAvgHours(workdays == 0 ? 0 : rs.getDouble("hours") / workdays);
            return row;
        }, params.toArray());
    }

    /** 汇总中心 - 按部门。deptScope 为数据范围（null = 全公司）。 */
    public List<SummaryRow> byDept(Date from, Date to, final int workdays, Long deptScope, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT d.id, d.dept_name, COUNT(DISTINCT u.id) AS members, "
              + "       COUNT(DISTINCT CASE WHEN r.status = 1 THEN CONCAT(r.user_id, ':', r.report_date) END) AS submitted, "
              + "       COALESCE(SUM(r.hours),0) AS hours "
              + "FROM department d "
              + "LEFT JOIN sys_user u ON u.dept_id = d.id AND u.role IN ('EMPLOYEE','DEPT_LEADER') "
              + "                      AND u.status = 0 "
              + "LEFT JOIN daily_report r ON r.user_id = u.id AND r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (projectId != null) {
            sql.append("AND r.project_id = ? ");
            params.add(projectId);
        }
        sql.append("WHERE d.parent_id > 0 ");
        if (deptScope != null) {
            sql.append("AND d.id = ? ");
            params.add(deptScope);
        }
        sql.append("GROUP BY d.id, d.dept_name ORDER BY hours DESC");
        return queryList(sql.toString(), rs -> {
                    SummaryRow row = new SummaryRow();
                    int members = rs.getInt("members");
                    int expect = members * workdays;
                    row.setId(Long.valueOf(rs.getLong("id")));
                    row.setName(rs.getString("dept_name"));
                    row.setMemberCount(members);
                    row.setExpect(expect);
                    row.setSubmitted(rs.getInt("submitted"));
                    row.setHours(rs.getDouble("hours"));
                    row.setRate(DateUtils.rate(rs.getInt("submitted"), expect));
                    row.setAvgHours(members == 0 ? 0 : rs.getDouble("hours") / members);
                    row.setSub(members + " 人在岗");
                    return row;
                }, params.toArray());
    }

    /** 汇总中心 - 按项目。sub = 负责人，extra = 所属部门。 */
    public List<SummaryRow> byProject(Date from, Date to, final int workdays, Long deptScope, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.id, p.project_name, d.dept_name, u2.real_name AS leader_name, "
              + "       COUNT(DISTINCT r.user_id) AS members, "
              + "       COUNT(DISTINCT CASE WHEN r.status = 1 THEN CONCAT(r.user_id, ':', r.report_date) END) AS submitted, "
              + "       COALESCE(SUM(r.hours),0) AS hours "
              + "FROM project p "
              + "LEFT JOIN department d ON d.id = p.dept_id "
              + "LEFT JOIN sys_user u2 ON u2.id = p.leader_id "
              + "LEFT JOIN daily_report r ON r.project_id = p.id AND r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        sql.append("WHERE 1 = 1 ");
        if (deptScope != null) {
            sql.append("AND p.dept_id = ? ");
            params.add(deptScope);
        }
        if (projectId != null) {
            sql.append("AND p.id = ? ");
            params.add(projectId);
        }
        sql.append("GROUP BY p.id, p.project_name, d.dept_name, u2.real_name ORDER BY hours DESC");
        return queryList(sql.toString(), rs -> {
                    SummaryRow row = new SummaryRow();
                    int members = rs.getInt("members");
                    row.setId(Long.valueOf(rs.getLong("id")));
                    row.setName(rs.getString("project_name"));
                    row.setMemberCount(members);
                    row.setExpect(members * workdays);
                    row.setSubmitted(rs.getInt("submitted"));
                    row.setHours(rs.getDouble("hours"));
                    row.setRate(DateUtils.rate(rs.getInt("submitted"), members * workdays));
                    row.setAvgHours(members == 0 ? 0 : rs.getDouble("hours") / members);
                    row.setSub(rs.getString("leader_name") == null ? "—" : rs.getString("leader_name"));
                    row.setExtra(rs.getString("dept_name"));
                    return row;
                }, params.toArray());
    }

    /** 汇总中心 - 按日。 */
    public List<SummaryRow> byDate(Date from, Date to, Long deptId, final int fillers, Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.report_date, COUNT(DISTINCT r.user_id) AS active, "
              + "       SUM(CASE WHEN r.status = 1 THEN 1 ELSE 0 END) AS submitted, "
              + "       COALESCE(SUM(r.hours),0) AS hours "
              + "FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        if (projectId != null) {
            sql.append("AND r.project_id = ? ");
            params.add(projectId);
        }
        sql.append("GROUP BY r.report_date ORDER BY r.report_date DESC");
        return queryList(sql.toString(), rs -> {
            SummaryRow row = new SummaryRow();
            java.sql.Date day = rs.getDate("report_date");
            row.setName(day.toString());
            row.setSub(DateUtils.weekdayCN(day.toLocalDate())
                    + (DateUtils.isWorkday(day.toLocalDate()) ? "（工作日）" : "（周末）"));
            row.setMemberCount(rs.getInt("active"));
            row.setExpect(fillers);
            row.setSubmitted(rs.getInt("submitted"));
            row.setHours(rs.getDouble("hours"));
            row.setRate(DateUtils.rate(rs.getInt("submitted"), fillers));
            row.setAvgHours(rs.getInt("active") == 0 ? 0 : rs.getDouble("hours") / rs.getInt("active"));
            return row;
        }, params.toArray());
    }

    /** 今天该交没交的人（负责人催报名单 / 高管逾期人数）。 */
    public List<UserRow> pendingToday(Long deptId) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.id, u.username, u.real_name, u.role, u.dept_id, d.dept_name "
              + "FROM sys_user u LEFT JOIN department d ON d.id = u.dept_id "
              + "WHERE u.role IN ('EMPLOYEE','DEPT_LEADER') AND u.status = 0 "
              + "AND NOT EXISTS (SELECT 1 FROM daily_report r WHERE r.user_id = u.id "
              + "                AND r.report_date = CURDATE() AND r.status = 1) ");
        List<Object> params = new ArrayList<Object>();
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        sql.append("ORDER BY u.dept_id, u.id");
        return queryList(sql.toString(), rs -> {
            UserRow row = new UserRow();
            row.setId(Long.valueOf(rs.getLong("id")));
            row.setUsername(rs.getString("username"));
            row.setRealName(rs.getString("real_name"));
            row.setRole(rs.getString("role"));
            long did = rs.getLong("dept_id");
            row.setDeptId(rs.wasNull() ? null : Long.valueOf(did));
            row.setDeptName(rs.getString("dept_name"));
            return row;
        }, params.toArray());
    }

    /** 今天已提交人数。 */
    public long submittedToday(Long deptId) {
        String sql = "SELECT COUNT(DISTINCT r.user_id) FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
                + "WHERE r.report_date = CURDATE() AND r.status = 1 "
                + (deptId == null ? "" : "AND u.dept_id = " + deptId.longValue());
        return queryLong(sql);
    }

    /** 周期内实际有填报动作的人数。 */
    public long activeUsers(Date from, Date to, Long deptId) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(DISTINCT r.user_id) FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        return queryLong(sql.toString(), params.toArray());
    }

    /** 应提交人数：员工 + 部门负责人。 */
    public long countFillers(Long deptId) {
        if (deptId == null) {
            return queryLong("SELECT COUNT(*) FROM sys_user WHERE role IN ('EMPLOYEE','DEPT_LEADER') AND status = 0");
        }
        return queryLong("SELECT COUNT(*) FROM sys_user WHERE role IN ('EMPLOYEE','DEPT_LEADER') "
                + "AND status = 0 AND dept_id = ?", deptId);
    }

    /** 逾期人天：人数 × 已过去工作日 - 已提交条数。 */
    public long missingPersonDays(Date from, Date to, Long deptId) {
        long fillers = countFillers(deptId);
        int workdays = DateUtils.workdays(from.toLocalDate(), to.toLocalDate());
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM daily_report r JOIN sys_user u ON u.id = r.user_id "
              + "WHERE r.report_date BETWEEN ? AND ? AND r.status = 1 ");
        List<Object> params = new ArrayList<Object>();
        params.add(from);
        params.add(to);
        if (deptId != null) {
            sql.append("AND u.dept_id = ? ");
            params.add(deptId);
        }
        long submitted = queryLong(sql.toString(), params.toArray());
        long expect = fillers * workdays;
        return Math.max(expect - submitted, 0L);
    }

    /** 某用户区间内的日报条数与工时（工作台"我的本周"）。 */
    public Map<String, Object> userRange(long userId, Date from, Date to) {
        final Map<String, Object> map = new LinkedHashMap<String, Object>();
        queryList("SELECT COUNT(*) AS total, "
                + "SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS submitted, "
                + "COALESCE(SUM(hours),0) AS hours FROM daily_report "
                + "WHERE user_id = ? AND report_date BETWEEN ? AND ?",
                (ResultSet rs) -> {
                    map.put("total", Long.valueOf(rs.getLong("total")));
                    map.put("submitted", Long.valueOf(rs.getLong("submitted")));
                    map.put("hours", Double.valueOf(rs.getDouble("hours")));
                    return null;
                }, Long.valueOf(userId), from, to);
        if (!map.containsKey("total")) {
            map.put("total", Long.valueOf(0));
            map.put("submitted", Long.valueOf(0));
            map.put("hours", Double.valueOf(0));
        }
        return map;
    }
}
