package com.example.report.dto;

/**
 * 工作台 KPI 卡片（纯展示，不入库）。
 * 四个角色各 4 张卡片，值都在 Servlet 里算好，JSP 只负责 c:forEach 循环。
 */
public class Kpi {

    private String label;
    private String value;
    private String unit;
    private String hint;
    /** 数值配色：空 / warm（暖驼）/ danger（红） */
    private String tone;
    /** 可点击跳转的地址（负责人「待提醒名单」用） */
    private String href;

    public Kpi(String label, String value, String unit, String hint) {
        this.label = label;
        this.value = value;
        this.unit = unit;
        this.hint = hint;
    }

    public Kpi tone(String value) {
        this.tone = value;
        return this;
    }

    public Kpi link(String value) {
        this.href = value;
        return this;
    }

    public String getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }

    public String getHint() {
        return hint;
    }

    public String getTone() {
        return tone;
    }

    public String getHref() {
        return href;
    }
}
