package com.example.report.dto;

/**
 * 记录区「项目」筛选胶囊的一个候选项（纯展示，不入库）。
 *
 * 为什么不直接用 Project：筛选下拉要知道「这个项目还在不在进行中」，
 * 这个判断是跟着当前口径走的（时间线只画进行中），挂在实体上会把 Project
 * 变成一个半查询结果的混合体。
 *
 * 候选口径 = 我参与的项目（进行中）∪ 我写过的项目（含已归档）——
 * 只列"写过的"会让下拉里只剩一两个项目，看着像系统漏数据；
 * 只列"参与的"又会让归档项目的历史记录查不到。两者都要，并且标明身份。
 *
 * 选项文字里不带"几份"：份数是日报 + 周报的合计，放在下拉里，
 * 切到周报页签时会显示成"客户数据中台重构（5 份）"而下面只有 1 条 ——
 * 数字和列表对不上。份数统一放到列表底部，按当前页签口径写清楚。
 */
public class ProjectOption {

    private final long id;
    private final String name;
    /** 项目已归档：不在时间线上，但历史记录仍然可查 */
    private final boolean archived;

    public ProjectOption(long id, String name, boolean archived) {
        this.id = id;
        this.name = name;
        this.archived = archived;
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

    /**
     * 下拉里显示的文字：项目名，归档的补一句。
     *
     * 「已归档」必须留在选项上：它解释了"为什么这个项目在筛选里、却不在时间线上"，
     * 否则归档过的项目出现在下拉里会像数据没同步。
     */
    public String getLabel() {
        return archived ? name + "（已归档）" : name;
    }
}
