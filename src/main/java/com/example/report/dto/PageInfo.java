package com.example.report.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用分页结果。项目里所有列表页（消息中心、用户、项目、审计日志）共用同一个分页口径，
 * 免得每个 Servlet 各算一遍页码。
 */
public class PageInfo<T> {

    private List<T> rows = new ArrayList<T>();
    private int page = 1;
    private int size = 10;
    private long total;

    public PageInfo() {
    }

    public PageInfo(List<T> rows, int page, int size, long total) {
        this.rows = rows == null ? new ArrayList<T>() : rows;
        this.page = page < 1 ? 1 : page;
        this.size = size < 1 ? 10 : size;
        this.total = total;
    }

    public static int offset(int page, int size) {
        int p = page < 1 ? 1 : page;
        int s = size < 1 ? 10 : size;
        return (p - 1) * s;
    }

    public List<T> getRows() {
        return rows;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }

    /** 总页数，至少 1 页（空列表也显示「第 1 / 1 页」）。 */
    public int getPages() {
        int pages = (int) ((total + size - 1) / size);
        return pages < 1 ? 1 : pages;
    }

    public boolean isHasPrev() {
        return page > 1;
    }

    public boolean isHasNext() {
        return page < getPages();
    }

    public int getPrev() {
        return isHasPrev() ? page - 1 : 1;
    }

    public int getNext() {
        return isHasNext() ? page + 1 : getPages();
    }

    /** 页码窗口：当前页居中，最多 5 个，避免页数多了把导航撑破。 */
    public List<Integer> getNumbers() {
        int pages = getPages();
        int start = Math.max(1, page - 2);
        int end = Math.min(pages, start + 4);
        start = Math.max(1, end - 4);
        List<Integer> list = new ArrayList<Integer>();
        for (int i = start; i <= end; i++) {
            list.add(Integer.valueOf(i));
        }
        return list;
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }
}
