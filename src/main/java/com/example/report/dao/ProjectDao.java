package com.example.report.dao;

import com.example.report.entity.Project;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 项目 Dao：列表要带负责人 / 部门名 / 成员数，所以统一走联表查询。 */
public class ProjectDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT p.id, p.project_name, p.leader_id, p.dept_id, p.description, p.planned_end_date, p.status, "
          + "       p.created_at, "
          + "       l.real_name AS leader_name, d.dept_name, "
          + "       (SELECT COUNT(*) FROM project_member m WHERE m.project_id = p.id) AS member_count "
          + "FROM project p "
          + "LEFT JOIN sys_user l ON l.id = p.leader_id "
          + "LEFT JOIN department d ON d.id = p.dept_id ";

    private Project map(ResultSet rs) throws SQLException {
        Project p = new Project();
        p.setId(Long.valueOf(rs.getLong("id")));
        p.setProjectName(rs.getString("project_name"));
        p.setLeaderId(Long.valueOf(rs.getLong("leader_id")));
        p.setDeptId(Long.valueOf(rs.getLong("dept_id")));
        p.setDescription(rs.getString("description"));
        p.setPlannedEndDate(rs.getDate("planned_end_date"));
        p.setStatus(rs.getInt("status"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        p.setLeaderName(rs.getString("leader_name"));
        p.setDeptName(rs.getString("dept_name"));
        p.setMemberCount(rs.getInt("member_count"));
        return p;
    }

    public List<Project> listAll() {
        return queryList(BASE_SELECT + "ORDER BY p.status, p.id", this::map);
    }

    public List<Project> listByDept(long deptId) {
        return queryList(BASE_SELECT + "WHERE p.dept_id = ? ORDER BY p.id", this::map, Long.valueOf(deptId));
    }

    public Project findById(long id) {
        return queryOne(BASE_SELECT + "WHERE p.id = ?", this::map, Long.valueOf(id));
    }

    /**
     * 填报时可选的项目：自己参与的（project_member）或本部门的。
     * 只取进行中的项目，已归档的不再出现在下拉框里。
     */
    public List<Project> listSelectable(Long userId, Long deptId) {
        if (deptId == null) {
            return queryList(BASE_SELECT
                    + "WHERE p.status = 0 AND EXISTS (SELECT 1 FROM project_member m "
                    + "WHERE m.project_id = p.id AND m.user_id = ?) ORDER BY p.id", this::map, userId);
        }
        return queryList(BASE_SELECT
                + "WHERE p.status = 0 AND (p.dept_id = ? OR EXISTS (SELECT 1 FROM project_member m "
                + "WHERE m.project_id = p.id AND m.user_id = ?)) ORDER BY p.id", this::map, deptId, userId);
    }

    public long insert(Project p) {
        return insertReturnKey(
                "INSERT INTO project (project_name, leader_id, dept_id, description, planned_end_date, status) "
              + "VALUES (?,?,?,?,?,?)",
                p.getProjectName(), p.getLeaderId(), p.getDeptId(), p.getDescription(),
                p.getPlannedEndDate(), Integer.valueOf(p.getStatus()));
    }

    public int update(Project p) {
        return update("UPDATE project SET project_name = ?, leader_id = ?, dept_id = ?, description = ?, "
                    + "planned_end_date = ?, status = ? WHERE id = ?",
                p.getProjectName(), p.getLeaderId(), p.getDeptId(), p.getDescription(),
                p.getPlannedEndDate(), Integer.valueOf(p.getStatus()), p.getId());
    }

    public int delete(long id) {
        return update("DELETE FROM project WHERE id = ?", Long.valueOf(id));
    }

    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM project");
    }

    public long countByDept(long deptId) {
        return queryLong("SELECT COUNT(*) FROM project WHERE dept_id = ? AND status = 0", Long.valueOf(deptId));
    }

    /** 项目成员 id 列表，用于编辑时回填复选框。 */
    public List<Long> memberIds(long projectId) {
        return queryList("SELECT user_id FROM project_member WHERE project_id = ? ORDER BY user_id",
                rs -> Long.valueOf(rs.getLong(1)), Long.valueOf(projectId));
    }

    /** 全量替换项目成员：先删后插，同一个事务里完成，避免中途失败留下半套成员。 */
    public void replaceMembers(final long projectId, final List<Long> userIds) {
        executeInTransaction(() -> {
            update("DELETE FROM project_member WHERE project_id = ?", Long.valueOf(projectId));
            if (userIds != null) {
                for (Long uid : userIds) {
                    update("INSERT INTO project_member (project_id, user_id) VALUES (?,?)",
                            Long.valueOf(projectId), uid);
                }
            }
            return null;
        });
    }

    /** 某用户参与的项目名，逗号拼接，用户管理列表里展示。 */
    public String namesOfUser(long userId) {
        return queryOne("SELECT GROUP_CONCAT(p.project_name ORDER BY p.id SEPARATOR ' / ') "
                      + "FROM project_member m JOIN project p ON p.id = m.project_id WHERE m.user_id = ?",
                rs -> rs.getString(1), Long.valueOf(userId));
    }

    public List<Project> listByLeader(long leaderId) {
        return queryList(BASE_SELECT + "WHERE p.leader_id = ? ORDER BY p.id", this::map, Long.valueOf(leaderId));
    }

    /**
     * 「我的项目」：我负责的 + 我被拉进 project_member 的。
     *
     * 只取进行中的 —— 归档项目在时间线上没有"还剩几天"的意义，
     * 硬画出来只会把轴拖得很长。排序按计划完成日，没设完成日的排最后。
     */
    public List<Project> listMine(long userId) {
        return queryList(BASE_SELECT
                + "WHERE p.status = 0 AND (p.leader_id = ? OR EXISTS (SELECT 1 FROM project_member m "
                + "WHERE m.project_id = p.id AND m.user_id = ?)) "
                + "ORDER BY p.planned_end_date IS NULL, p.planned_end_date, p.id",
                this::map, Long.valueOf(userId), Long.valueOf(userId));
    }

    /**
     * 我为哪些项目写过日报或周报（去重），给「记录」的项目筛选下拉用。
     * 只列真实出现过的项目：下拉里每一个选项都筛得出东西，不会让人选完看到一片空。
     * 不按状态过滤 —— 归档项目的历史日报仍然要能查。
     */
    public List<Project> listReportedBy(long userId) {
        return queryList(BASE_SELECT
                + "WHERE p.id IN (SELECT project_id FROM daily_report WHERE user_id = ? AND project_id IS NOT NULL "
                + "UNION SELECT project_id FROM weekly_report WHERE user_id = ? AND project_id IS NOT NULL) "
                + "ORDER BY p.project_name",
                this::map, Long.valueOf(userId), Long.valueOf(userId));
    }

    /** 项目成员姓名，时间轴卡片的悬浮说明用（列表页不展示，避免一屏塞太多字）。 */
    public List<String> memberNames(long projectId) {
        return queryList("SELECT u.real_name FROM project_member m JOIN sys_user u ON u.id = m.user_id "
                + "WHERE m.project_id = ? ORDER BY u.id", rs -> rs.getString(1), Long.valueOf(projectId));
    }

    /** 校验项目是否存在（填报时防越权：不允许挂到别的部门的项目上）。 */
    public boolean existsInScope(long projectId, Long deptId, Long userId) {
        List<Project> list = listSelectable(userId, deptId);
        for (Project p : list) {
            if (p.getId().longValue() == projectId) {
                return true;
            }
        }
        return false;
    }
}
