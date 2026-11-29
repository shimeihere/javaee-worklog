package com.example.report.dto;

import com.example.report.util.DateUtils;

import java.sql.Date;

/** 周报列表展示行。 */
public class WeeklyRow {

    private Long id;
    private Long userId;
    private String userName;
    private String deptName;
    private String projectName;
    private Date startDate;
    private Date endDate;
    private String summary;
    private String plan;
    private int status;

    public String getRangeText() {
        return DateUtils.format(startDate) + " ~ " + DateUtils.format(endDate);
    }

    /** 明细卡片第一行：11.10 - 11.16 这一周 */
    public String getRangeLabel() {
        if (startDate == null || endDate == null) {
            return "";
        }
        return DateUtils.format(startDate) + " ~ " + DateUtils.format(endDate);
    }

    /** 明细卡片正文的别名：周报正文是 summary。 */
    public String getContent() {
        return summary;
    }

    public boolean isSubmitted() {
        return status == 1;
    }

    /**
     * 周报撤回窗口 = 本周 + 上周（start_date &gt;= 上周一）。
     *
     * <p>比日报宽一周：周报天然在周末写，窗口只开「该周本身」的话，周日提交、周一发现错字就改不了。
     * 窗口外只能查看，要改由负责人在汇总下钻里放行（与日报同一条路径）。</p>
     */
    public boolean isWithdrawable() {
        if (status != 1 || startDate == null) {
            return false;
        }
        return !startDate.toLocalDate().isBefore(DateUtils.weeklyWithdrawFrom());
    }

    public String getStatusLabel() {
        return status == 1 ? "已提交" : "草稿";
    }

    public String getSummaryBrief() {
        if (summary == null) {
            return "";
        }
        String one = summary.replace("\r", " ").replace("\n", " ").trim();
        return one.length() <= 70 ? one : one.substring(0, 70) + "…";
    }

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

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getPlan() {
        return plan;
    }

    public void setPlan(String plan) {
        this.plan = plan;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
}
