package com.example.report.dto;

/**
 * 图表数据点：name + value 直接喂给 ECharts（fastjson 序列化 getter 即可）。
 * extra 放 tooltip 需要的附加信息，例如「12 人 / 96.0 h」。
 */
public class StatItem {

    private String name;
    private double value;
    private String extra;
    private long count;

    public StatItem() {
    }

    public StatItem(String name, double value) {
        this.name = name;
        this.value = value;
    }

    public StatItem(String name, double value, String extra) {
        this.name = name;
        this.value = value;
        this.extra = extra;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public String getExtra() {
        return extra;
    }

    public void setExtra(String extra) {
        this.extra = extra;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
