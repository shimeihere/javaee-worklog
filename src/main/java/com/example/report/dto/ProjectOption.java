package com.example.report.dto;

/**
 * 记录区「项目」筛选胶囊的一个候选项（纯展示，不入库）。
 *
 * 为什么不直接用 Project：筛选下拉要的是「这个项目我写过几份、还在不在进行中」，
 * 这两个数都是按当前用户算出来的，挂在实体上会把 Project 变成一个半查询结果的混合体。
 *
 * 候选口径 = 我参与的项目（进行中）∪ 我写过的项目（含已归档）——
 * 只列"写过的"会让下拉里只剩一两个项目，看着像系统漏数据；
 * 只列"参与的"又会让归档项目的历史记录查不到。两者都要，并且标明身份。
 */
public class ProjectOption {

    private final long id;
    private final String name;
    /** 项目已归档：不在时间线上，但历史记录仍然可查 */
    private final boolean archived;
    /** 当前用户在这个项目下写过多少份日报 + 周报 */
    private final int count;

    public ProjectOption(long id, String name, boolean archived, int count) {
        this.id = id;
        this.name = name;
        this.archived = archived;
        this.count = count;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isArchived() {
        return archived;
    }

    public int getCount() {
        return count;
    }

    /**
     * 下拉里显示的整串文字，如「周览 Worklog 平台建设（6 份）」。
     *
     * 份数不藏在别处：它是"这个选项选下去能看到几条"的预告，也解释了为什么
     * 一个项目会出现在下拉里却没出现在时间线上（已归档，只剩历史记录）。
     */
    public String getLabel() {
        StringBuilder sb = new StringBuilder(name);
        if (archived && count > 0) {
            sb.append("（已归档 · ").append(count).append(" 份）");
        } else if (archived) {
            sb.append("（已归档）");
        } else if (count > 0) {
            sb.append("（").append(count).append(" 份）");
        }
        return sb.toString();
    }
}
