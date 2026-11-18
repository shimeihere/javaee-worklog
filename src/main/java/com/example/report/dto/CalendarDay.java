package com.example.report.dto;

/** 日报日历的一格：status 0 未填 / 1 已提交 / 2 草稿 / 3 逾期未填 / 4 未来或周末。 */
public class CalendarDay {

    public static final int NONE = 0;
    public static final int SUBMITTED = 1;
    public static final int DRAFT = 2;
    public static final int OVERDUE = 3;
    public static final int FUTURE = 4;

    private int day;
    private String dateText;
    private int status;
    private double hours;
    private Long reportId;
    private boolean inMonth = true;

    /** 周几的单字（一/二/…/日），工作台「本周节奏」直接用 */
    private String label;
    /** 本周节奏的状态：done / missing / overdue / today / rest / future */
    private String state;
    /** 是否工作日（周一到周五） */
    private boolean workday = true;
    /** 是否今天 */
    private boolean today;
    /** 是否未来的日期 */
    private boolean future;

    public String getStatusLabel() {
        switch (status) {
            case SUBMITTED: return "已提交";
            case DRAFT: return "草稿";
            case OVERDUE: return "逾期";
            case FUTURE: return "";
            default: return "未填";
        }
    }

    /** 日历页圆点类型：done / draft / overdue / none */
    public String getDotType() {
        switch (status) {
            case SUBMITTED: return "done";
            case DRAFT: return "draft";
            case OVERDUE: return "overdue";
            default: return "none";
        }
    }

    public String getHoursText() {
        if (hours <= 0) {
            return "";
        }
        return hours == Math.rint(hours) ? String.valueOf((int) hours) : String.valueOf(hours);
    }

    public int getDay() {
        return day;
    }

    public void setDay(int day) {
        this.day = day;
    }

    public String getDateText() {
        return dateText;
    }

    public void setDateText(String dateText) {
        this.dateText = dateText;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public double getHours() {
        return hours;
    }

    public void setHours(double hours) {
        this.hours = hours;
    }

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public boolean isInMonth() {
        return inMonth;
    }

    public void setInMonth(boolean inMonth) {
        this.inMonth = inMonth;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public boolean isWorkday() {
        return workday;
    }

    public void setWorkday(boolean workday) {
        this.workday = workday;
    }

    public boolean isToday() {
        return today;
    }

    public void setToday(boolean today) {
        this.today = today;
    }

    public boolean isFuture() {
        return future;
    }

    public void setFuture(boolean future) {
        this.future = future;
    }
}
