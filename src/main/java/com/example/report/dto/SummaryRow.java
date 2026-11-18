package com.example.report.dto;

/** 汇总中心一行：按人 / 按部门 / 按项目 / 按日 四个维度共用。 */
public class SummaryRow {

    private Long id;
    private String name;
    private String sub;
    /** 第二附加列：项目维度放部门名，其它维度留空。 */
    private String extra;
    /** 人维度：EMPLOYEE / DEPT_LEADER，用来给负责人加徽章。 */
    private String roleCode;
    private int memberCount;
    private int expect;
    private int submitted;
    private int rate;
    private double hours;
    private double avgHours;

    public String getExtra() {
        return extra == null ? "—" : extra;
    }

    public void setExtra(String extra) {
        this.extra = extra;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public boolean isLeader() {
        return "DEPT_LEADER".equals(roleCode);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRateText() {
        return rate + "%";
    }

    public String getHoursText() {
        return String.format("%.1f", hours);
    }

    public String getAvgText() {
        return String.format("%.1f", avgHours);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSub() {
        return sub;
    }

    public void setSub(String sub) {
        this.sub = sub;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public int getExpect() {
        return expect;
    }

    public void setExpect(int expect) {
        this.expect = expect;
    }

    public int getSubmitted() {
        return submitted;
    }

    public void setSubmitted(int submitted) {
        this.submitted = submitted;
    }

    public int getRate() {
        return rate;
    }

    public void setRate(int rate) {
        this.rate = rate;
    }

    public double getHours() {
        return hours;
    }

    public void setHours(double hours) {
        this.hours = hours;
    }

    public double getAvgHours() {
        return avgHours;
    }

    public void setAvgHours(double avgHours) {
        this.avgHours = avgHours;
    }
}
