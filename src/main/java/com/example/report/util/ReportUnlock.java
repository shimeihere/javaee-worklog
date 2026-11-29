package com.example.report.util;

import com.example.report.dao.AuditDao;
import com.example.report.dao.DailyReportDao;
import com.example.report.dao.MessageDao;
import com.example.report.entity.AuditLog;
import com.example.report.entity.DailyReport;
import com.example.report.entity.SysMessage;
import com.example.report.entity.User;

import java.sql.Date;

/**
 * 跨周日报的「解锁」：把一条已提交、且不在本周窗口内的日报退回草稿。
 *
 * 为什么放在 util 而不是某个 Servlet 里：
 * 负责人（/summary/unlock）和管理员兜底（/admin/audit）是两个入口、两套权限范围，
 * 但「能不能解锁 / 解锁后写什么审计 / 要不要通知本人」必须是同一份实现，
 * 否则两个入口迟早在口径上分叉。
 *
 * 权限范围由调用方先判断好（负责人限本部门、管理员不限），这里只管业务与留痕。
 * 返回的是 msg 码，直接拼在跳转地址上，文案统一由 flash.jspf 出。
 */
public final class ReportUnlock {

    private ReportUnlock() {
    }

    public static final String OK = "unlocked";
    public static final String NOT_FOUND = "unlock_none";
    public static final String ALREADY_DRAFT = "unlock_draft";
    public static final String IN_WEEK = "unlock_week";
    public static final String FAILED = "unlock_fail";

    /**
     * @param operator 操作人（负责人或管理员），用于审计的操作人字段
     * @param target   日报的填写人
     * @param day      日报日期
     * @return msg 码
     */
    public static String unlock(User operator, User target, Date day) {
        if (target == null || day == null) {
            return NOT_FOUND;
        }
        DailyReportDao reportDao = new DailyReportDao();
        DailyReport report = reportDao.findByUserAndDate(target.getId().longValue(), day);
        if (report == null) {
            return NOT_FOUND;
        }
        if (!report.isSubmitted()) {
            return ALREADY_DRAFT;
        }
        // 本周内的日报本人就能撤回，不需要谁来放行
        if (DateUtils.inCurrentWeek(day.toLocalDate())) {
            return IN_WEEK;
        }

        long userId = target.getId().longValue();
        int rows = reportDao.withdraw(report.getId().longValue(), userId);
        if (rows <= 0) {
            // 并发：对方刚好自己改过状态，按失败返回，不硬写
            return FAILED;
        }

        String dayText = DateUtils.format(day);
        AuditLog log = new AuditLog();
        log.setOperatorId(operator == null ? null : operator.getId());
        log.setOperatorName(operator == null ? "系统" : operator.getRealName());
        log.setAction("UNLOCK_REPORT");
        log.setTargetType("USER");
        log.setTargetId(Long.valueOf(userId));
        log.setDetail("解锁「" + target.getRealName() + "」" + dayText + " 的日报，退回草稿待重新提交");
        new AuditDao().insert(log);

        // 解锁后本人必须知道，否则记录就静静躺在草稿里没人管
        SysMessage msg = new SysMessage();
        msg.setUserId(Long.valueOf(userId));
        msg.setTitle("日报已解锁，可重新编辑");
        msg.setContent("你 " + dayText + " 的日报已被"
                + (operator == null ? "系统" : operator.getRealName())
                + "解锁（跨周修改），改完请尽快重新提交。");
        msg.setMsgType(SysMessage.TYPE_SYSTEM);
        msg.setIsRead(0);
        new MessageDao().insert(msg);

        return OK;
    }
}
