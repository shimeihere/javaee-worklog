package com.example.report.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 批量导入账号的结果（放在 session 里跨一次重定向传给 JSP）。
 *
 * 为什么不用 URL 参数回传：失败行可能很多、原因还是中文，
 * 塞进查询串既超长又要反复编解码；用一个对象挂在 session 上，
 * 页面渲染完立刻 remove，刷新页面不会再看到上一批的结果。
 */
public class BatchImportResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成功写入数据库的行数。 */
    private int okCount;

    /** 失败明细，按行号先后顺序排列。 */
    private final List<Failure> failures = new ArrayList<Failure>();

    public void addOk(int count) {
        this.okCount += count;
    }

    public void addFailure(int line, String raw, String reason) {
        failures.add(new Failure(line, raw, reason));
    }

    public int getOkCount() {
        return okCount;
    }

    public int getFailCount() {
        return failures.size();
    }

    /** 总行数 = 成功 + 失败，页面用来展示「共处理 N 行」。 */
    public int getTotalCount() {
        return okCount + failures.size();
    }

    public List<Failure> getFailures() {
        return failures;
    }

    /**
     * 按行号排序。
     * 校验阶段的失败是按出现顺序收集的，而「账号已存在」是后面统一查库才补上的，
     * 不排一次序，页面上就会出现「行号：2、3、5、4」这种看着像 bug 的顺序。
     */
    public void sortByLine() {
        Collections.sort(failures, new Comparator<Failure>() {
            public int compare(Failure a, Failure b) {
                return a.getLine() - b.getLine();
            }
        });
    }

    /** 形如「4、7、9」，直接放进「（行号：…）」。 */
    public String getFailedLineText() {
        StringBuilder sb = new StringBuilder();
        for (Failure f : failures) {
            if (sb.length() > 0) {
                sb.append('、');
            }
            sb.append(f.getLine());
        }
        return sb.toString();
    }

    /** 一行失败：原始行号、原始文本、中文原因。 */
    public static class Failure implements Serializable {

        private static final long serialVersionUID = 1L;

        private final int line;
        private final String raw;
        private final String reason;

        public Failure(int line, String raw, String reason) {
            this.line = line;
            this.raw = raw;
            this.reason = reason;
        }

        public int getLine() {
            return line;
        }

        public String getRaw() {
            return raw;
        }

        public String getReason() {
            return reason;
        }
    }
}
