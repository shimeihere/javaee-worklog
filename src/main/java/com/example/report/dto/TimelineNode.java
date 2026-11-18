package com.example.report.dto;

import com.example.report.entity.Project;

/**
 * 「我的项目时间线」上的一个节点（纯展示，不入库）。
 *
 * 坐标在 Servlet 里算完（x / left / lane），页面只把数字拼进 style，
 * 和看板里折线图的处理方式一致：渲染逻辑留在 Java，JSP 保持干瘪。
 */
public class TimelineNode {

    private Project project;

    /** 节点圆心相对轴左端的像素 */
    private int x;
    /** 卡片左边界像素（= x - 卡片宽/2，已做边界收敛） */
    private int left;
    /** 0 = 卡片在轴上方，1 = 卡片在轴下方（相邻节点交错，避免互相压住） */
    private int lane;

    /** 距今天的天数：正数还有几天，负数已超期 */
    private int dayOffset;
    /** 节点旁那行日期，形如 12-30；没设计划完成日就是「未定」 */
    private String markText = "—";

    public TimelineNode(Project project) {
        this.project = project;
    }

    public Project getProject() {
        return project;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getLeft() {
        return left;
    }

    public void setLeft(int left) {
        this.left = left;
    }

    public int getLane() {
        return lane;
    }

    public void setLane(int lane) {
        this.lane = lane;
    }

    public int getDayOffset() {
        return dayOffset;
    }

    public void setDayOffset(int dayOffset) {
        this.dayOffset = dayOffset;
    }

    public String getMarkText() {
        return markText;
    }

    public void setMarkText(String markText) {
        this.markText = markText;
    }

    /** 时间进度的三种语气，直接拼成 class 后缀 */
    public String getTone() {
        if (project.isOverdue()) {
            return "late";
        }
        if (project.getPlannedEndDate() != null && project.getRemainingDays() <= 7) {
            return "soon";
        }
        return "";
    }
}
