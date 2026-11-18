package com.example.report.entity;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 项目：数据权限核心字段 leaderId / deptId。 */
public class Project implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String projectName;
    private Long leaderId;
    private Long deptId;
    private String description;
    private Date plannedEndDate;
    private int status;
    /** 立项时间（表字段 created_at），用于算「立项第几天 / 剩余天数」 */
    private Timestamp createdAt;
    /** 联表带出的负责人姓名 / 部门名 / 成员数，非表字段。 */
    private String leaderName;
    private String deptName;
    private int memberCount;

    // ---------------- 周期派生属性（EL 直接用，口径写在注释里） ----------------

    /** 立项日期：created_at 是 Timestamp，转成日期再算天数 */
    private LocalDate startDate() {
        return new java.sql.Date(createdAt.getTime()).toLocalDate();
    }

    /** 立项天数：立项当天算第 1 天 */
    public int getElapsedDays() {
        if (createdAt == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(startDate(), LocalDate.now()) + 1;
        return (int) Math.max(days, 1);
    }

    /** 计划总天数：立项日到计划完成日（含首尾） */
    public int getPlannedDays() {
        if (createdAt == null || plannedEndDate == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(startDate(), plannedEndDate.toLocalDate()) + 1;
        return (int) Math.max(days, 1);
    }

    /** 剩余天数：计划完成日 - 今天，负数代表已超期 */
    public int getRemainingDays() {
        if (plannedEndDate == null) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(LocalDate.now(), plannedEndDate.toLocalDate());
    }

    public boolean isOverdue() {
        return plannedEndDate != null && getRemainingDays() < 0;
    }

    /** 「剩 14 天 / 超期 3 天 / 未设完成日」 */
    public String getRemainText() {
        if (plannedEndDate == null) {
            return "未设完成日";
        }
        return isOverdue() ? "超期 " + Math.abs(getRemainingDays()) + " 天"
                : "剩 " + getRemainingDays() + " 天";
    }

    /** 时间进度（%）：已过天数 / 计划总天数，用于周期追踪条。未设计划日返回 -1（不画条）。 */
    public int getTimeProgress() {
        int planned = getPlannedDays();
        if (planned <= 0) {
            return -1;
        }
        int percent = (int) Math.round(getElapsedDays() * 100.0 / planned);
        return Math.max(0, Math.min(percent, 100));
    }

    /** 周期条的三种状态：超期 / 快到期（≤7 天）/ 正常 */
    public String getTrackTone() {
        if (isOverdue()) {
            return "is-late";
        }
        return plannedEndDate != null && getRemainingDays() <= 7 ? "is-soon" : "";
    }

    /** 立项日 MM-dd */
    public String getStartText() {
        return createdAt == null ? "—" : createdAt.toString().substring(5, 10);
    }

    /** 计划完成日 MM-dd；没设就返回「未设截止」 */
    public String getEndText() {
        return plannedEndDate == null ? "未设截止" : plannedEndDate.toString().substring(5, 10);
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Long getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(Long leaderId) {
        this.leaderId = leaderId;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Date getPlannedEndDate() {
        return plannedEndDate;
    }

    public void setPlannedEndDate(Date plannedEndDate) {
        this.plannedEndDate = plannedEndDate;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getLeaderName() {
        return leaderName;
    }

    public void setLeaderName(String leaderName) {
        this.leaderName = leaderName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public String getStatusLabel() {
        return status == 0 ? "进行中" : "已归档";
    }
}
