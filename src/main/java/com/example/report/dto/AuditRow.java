package com.example.report.dto;

import com.example.report.util.DateUtils;

import java.sql.Timestamp;

/** 审计日志列表行。 */
public class AuditRow {

    private Long id;
    private String operatorName;
    private String action;
    private String targetType;
    private Long targetId;
    private String detail;
    private Timestamp createdAt;

    /**
     * 动作码 → 中文动词。只按下划线前的动词段匹配：
     *   CREATE_USER → 新建、BATCH_CREATE_USER → 批量导入、DISABLE_USER → 禁用 …
     * 顺序上 BATCH_ 必须排在 CREATE 前面判断（"BATCH_CREATE_USER" 并不以 "CREATE" 开头，
     * 但将来若出现 "BATCH_UPDATE" 之类，先判 BATCH_ 才不会漏）。
     */
    public String getActionLabel() {
        if (action == null) {
            return "";
        }
        if (action.startsWith("BATCH_")) {
            return "批量导入";
        }
        if (action.startsWith("CREATE")) {
            return "新建";
        }
        if (action.startsWith("UPDATE")) {
            return "修改";
        }
        if (action.startsWith("DELETE")) {
            return "删除";
        }
        if (action.startsWith("RESET")) {
            return "重置密码";
        }
        if (action.startsWith("DISABLE")) {
            return "禁用";
        }
        if (action.startsWith("ENABLE")) {
            return "启用";
        }
        if (action.startsWith("UNLOCK")) {
            return "解锁日报";
        }
        return action;
    }

    public String getTargetLabel() {
        if ("USER".equals(targetType)) {
            return "用户";
        }
        if ("DEPT".equals(targetType)) {
            return "部门";
        }
        if ("PROJECT".equals(targetType)) {
            return "项目";
        }
        return targetType == null ? "—" : targetType;
    }

    public String getTimeText() {
        return DateUtils.formatTime(createdAt);
    }

    /** 左侧竖条的颜色：项目=紫 / 部门与状态=暖驼 / 其它=主色。 */
    public String getTone() {
        if (action == null) {
            return "plain";
        }
        if (action.contains("PROJECT")) {
            return "violet";
        }
        if (action.contains("DEPT") || action.contains("USER_STATUS")
                || action.contains("DISABLE") || action.contains("ENABLE")) {
            return "camel";
        }
        return "primary";
    }

    /** 工作台日志一行：动作 + 目标（明细另外渲染） */
    public String getActionLine() {
        return getActionLabel() + getTargetLabel();
    }

    /** 明细截断到 30 个字，超出加省略号 */
    public String getDetailBrief() {
        if (detail == null) {
            return "—";
        }
        String one = detail.replace("\r", " ").replace("\n", " ").trim();
        return one.length() <= 30 ? one : one.substring(0, 30) + "…";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
