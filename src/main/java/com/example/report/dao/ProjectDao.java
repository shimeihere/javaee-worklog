package com.example.report.dao;

import com.example.report.dto.ProjectOption;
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
     * 记录区「项目」筛选的候选项：我参与的项目（进行中）∪ 我写过的项目（含已归档），各带份数。
     *
     * 早先只列"我写过记录的项目"，结果是：时间线上明明挂着 3 个项目，下拉里只有一个 ——
     * 剩下两个不是不存在，只是还没往里写过日报。筛选器的职责是"让我按项目切",
     * 不是"只列有结果的项目"，选项少到只剩一项时，人会以为数据丢了。
     *
     * 反过来也不能只列"我参与的"：项目归档后不在参与关系里出现（时间线也不画），
     * 但它在 daily_report / weekly_report 里的历史记录还在，必须还能查。
     * 所以取并集，并让调用方把「已归档」标在选项文字上 —— 归档项目为什么会出现在
     * 下拉里却不在时间线上，一眼就能对上。
     *
     * 排序：写得多在前，其次进行中优先于归档，最后按名字，保证下拉顺序稳定。
     */
    public List<ProjectOption> listFilterOptions(long userId) {
        String countExpr = "(SELECT COUNT(*) FROM daily_report r WHERE r.project_id = p.id AND r.user_id = ?) "
                + "+ (SELECT COUNT(*) FROM weekly_report w WHERE w.project_id = p.id AND w.user_id = ?)";
        return queryList("SELECT p.id, p.project_name, p.status, " + countExpr + " AS cnt FROM project p "
                + "WHERE (p.status = 0 AND (p.leader_id = ? OR EXISTS (SELECT 1 FROM project_member m "
                + "        WHERE m.project_id = p.id AND m.user_id = ?))) "
                + "   OR EXISTS (SELECT 1 FROM daily_report r WHERE r.project_id = p.id AND r.user_id = ?) "
                + "   OR EXISTS (SELECT 1 FROM weekly_report w WHERE w.project_id = p.id AND w.user_id = ?) "
                + "ORDER BY cnt DESC, p.status, p.project_name",
                rs -> new ProjectOption(rs.getLong("id"), rs.getString("project_name"),
                        rs.getInt("status") != 0, rs.getInt("cnt")),
                Long.valueOf(userId), Long.valueOf(userId), Long.valueOf(userId),
                Long.valueOf(userId), Long.valueOf(userId), Long.valueOf(userId));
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
