package com.example.report.dto;

import com.example.report.util.DateUtils;

import java.sql.Date;

/** 日报列表 / 部门汇总 / 明细弹窗共用的展示行（不是表结构）。 */
public class ReportRow {

    private Long id;
    private Long userId;
    private String userName;
    private String deptName;
    private Long projectId;
    private String projectName;
    private Date reportDate;
    private String contentDone;
    private String contentPlan;
    private double hours;
    private int status;

    // ---------------- 展示派生属性（EL 直接取） ----------------

    public String getDateText() {
        return DateUtils.format(reportDate);
    }

    /** 明细卡片第一行：2026-11-15 周六 */
    public String getDateLabel() {
        if (reportDate == null) {
            return "";
        }
        return DateUtils.format(reportDate) + " " + DateUtils.weekdayCN(reportDate.toLocalDate());
    }

    /**
     * 明细卡片正文的别名。
     * 日报的正文落在 content_done（今天做了什么），下钻弹窗统一按 content 取，
     * 这样 JSP 里只写 ${report.content}，不必记两个列名。
     */
    public String getContent() {
        return contentDone;
    }

    public String getWeekday() {
        return reportDate == null ? "" : DateUtils.weekdayCN(reportDate.toLocalDate());
    }

    public boolean isSubmitted() {
        return status == 1;
    }

    /**
     * 能不能自己撤回重填：已提交 + 落在本周（周一 ~ 周日）。
     *
     * 跨周的日报一旦允许随便撤回，上周已经进了汇总和催报名单的数据就会被追溯改掉，
     * 所以窗口只开本周；确实要改，走管理员在审计页的「日报解锁」，那条路径会留痕。
     */
    public boolean isWithdrawable() {
        return status == 1 && reportDate != null && DateUtils.inCurrentWeek(reportDate.toLocalDate());
    }

    public String getStatusLabel() {
        return status == 1 ? "已提交" : "草稿";
    }

    public String getDoneBrief() {
        return brief(contentDone, 60);
    }

    public String getPlanBrief() {
        return brief(contentPlan, 60);
    }

    public String getHoursText() {
        return hours == Math.rint(hours) ? String.valueOf((int) hours) : String.valueOf(hours);
    }

    /** 工作台「我的最近提交」第一行：内容压成一行，最多 40 字 */
    public String getDoneLine() {
        return brief(contentDone, 40);
    }

    /** 工作台「我的最近提交」第二行：11-14 · 已提交 · 8h · 项目名 */
    public String getMetaText() {
        StringBuilder sb = new StringBuilder();
        String day = DateUtils.format(reportDate);
        sb.append(day.length() >= 10 ? day.substring(5) : day);
        sb.append(" · ").append(getStatusLabel());
        if (hours > 0) {
            sb.append(" · ").append(getHoursText()).append("h");
        }
        if (projectName != null && !projectName.isEmpty()) {
            sb.append(" · ").append(projectName);
        }
        return sb.toString();
    }

    private static String brief(String text, int max) {
        if (text == null) {
            return "";
        }
        String one = text.replace("\r", " ").replace("\n", " ").trim();
        return one.length() <= max ? one : one.substring(0, max) + "…";
    }

    // ---------------- getter / setter ----------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Date getReportDate() {
        return reportDate;
    }

    public void setReportDate(Date reportDate) {
        this.reportDate = reportDate;
    }

    public String getContentDone() {
        return contentDone;
    }

    public void setContentDone(String contentDone) {
        this.contentDone = contentDone;
    }

    public String getContentPlan() {
        return contentPlan;
    }

    public void setContentPlan(String contentPlan) {
        this.contentPlan = contentPlan;
    }

    public double getHours() {
        return hours;
    }

    public void setHours(double hours) {
        this.hours = hours;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
}
