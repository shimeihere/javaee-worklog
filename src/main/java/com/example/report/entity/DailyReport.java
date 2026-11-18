package com.example.report.entity;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;

/** 日报：一人一天一份（uk_user_date 保证）。 */
public class DailyReport implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_SUBMITTED = 1;

    private Long id;
    private Long userId;
    private Long projectId;
    private Date reportDate;
    private String contentDone;
    private String contentPlan;
    private double hours;
    private int status;
    private Timestamp createdAt;
    private Timestamp updatedAt;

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

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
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

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isSubmitted() {
        return status == STATUS_SUBMITTED;
    }
}
