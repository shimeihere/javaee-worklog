package com.example.report.servlet;

import com.example.report.dao.DailyReportDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.WeeklyReportDao;
import com.example.report.dto.ReportRow;
import com.example.report.dto.TimelineNode;
import com.example.report.dto.WeeklyRow;
import com.example.report.entity.DailyReport;
import com.example.report.entity.Project;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

/**
 * 我的看板（/mine）：员工视角的个人数据页。
 *
 * 和 /board 的分工是本页存在的理由：
 *   /board 看「组织」——全公司或本部门的提交率、排行，越权口径由 deptScope 控制；
 *   /mine  看「自己」——我参与的项目还剩几天、我自己的日报周报。
 *
 * 页面只有两块：项目时间线 + 我的日报周报。KPI 四卡、本周七格、近 8 周柱状
 * 已按"信息冗余"的反馈撤掉 —— 要看汇总去 /board；这一页只回答「我的项目还有
 * 多久」和「我的日报周报写了什么」，后者就地展开，不跳页、不弹窗。
 *
 * 第三轮调整：独立菜单「日报记录」与这一块内容重复，已撤掉，列表并入本页；
 * 它原有的「按状态看草稿 / 查某段时间 / 按项目查」变成这一块头部的三个筛选胶囊，
 * 草稿的「继续填写 / 删除」收进展开后的正文下方 —— 查、看、改在同一条动线上。
 */
public class MyBoardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 时间轴卡片宽度，与 pages.css 里 .mtl-card 的 width 保持一致 */
    private static final int CARD_W = 268;
    /** 相邻节点的最小水平间距：卡片之间至少空 26px，不然上下交错也会顶到一起 */
    private static final int NODE_GAP = CARD_W + 26;
    /** 一天折算多少像素，跨度大的项目自然会拉得更开 */
    private static final int PX_PER_DAY = 3;
    /** 轴左端留白，保证「今天」节点不贴着容器边缘 */
    private static final int PAD_LEFT = 150;
    /** 项目节点离「今天」的最小距离：再近，节点旁那行日期就会被「今天」两个字压住 */
    private static final int MIN_FROM_TODAY = 92;
    /** 记录一次取多少条：再多就让人用筛选缩小范围。这一页是"回看"，不是台账，不做分页 */
    private static final int REPORT_LIMIT = 60;
    private static final int WEEKLY_LIMIT = 40;

    private final ProjectDao projectDao = new ProjectDao();
    private final DailyReportDao reportDao = new DailyReportDao();
    private final WeeklyReportDao weeklyDao = new WeeklyReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        // AuthFilter 的矩阵已经挡住高管与管理员，这里是兜底：
        // 不填日报的人进这一页只会看到一条空轴，不如回工作台
        if (!user.isFiller()) {
            redirect(req, resp, "/workbench");
            return;
        }

        long userId = user.getId().longValue();
        req.setAttribute("dateText", Web.todayLabel());
        req.setAttribute("todayDate", DateUtils.today().toString());
        // 撤回窗口（本周一 ~ 本周日）：跨周的日报只能查看，行内按钮置灰并说明原因
        req.setAttribute("weekStart", DateUtils.mondayOf(DateUtils.today()).toString());
        req.setAttribute("weekEnd", DateUtils.sundayOf(DateUtils.today()).toString());

        // ---------- 我的项目与时间线 ----------
        List<Project> mine = projectDao.listMine(userId);
        Timeline layout = layout(mine);
        req.setAttribute("nodes", layout.nodes);
        req.setAttribute("axisWidth", Integer.valueOf(layout.width));
        req.setAttribute("todayX", Integer.valueOf(layout.todayX));

        // ---------- 我的日报 / 周报：正文随列表一次带回，前端就地展开 ----------
        // 「日报记录」页撤掉后，查询（状态 / 时间 / 项目）并到这一块，参数走 GET，
        // 刷新、收藏、从工作台 KPI 跳进来都只是带不同参数的同一个地址。
        Integer status = "draft".equals(Web.str(req, "st")) ? Integer.valueOf(DailyReport.STATUS_DRAFT)
                : ("done".equals(Web.str(req, "st")) ? Integer.valueOf(DailyReport.STATUS_SUBMITTED) : null);
        String range = Web.str(req, "range");
        if (!"30".equals(range) && !"90".equals(range)) {
            range = "all";   // 默认不缩范围：新用户进来能一次看到自己全部记录
        }
        Date from = "30".equals(range) ? DateUtils.toSqlDate(DateUtils.today().minusDays(29))
                : ("90".equals(range) ? DateUtils.toSqlDate(DateUtils.today().minusDays(89)) : null);
        Long projectId = Web.lng(req, "pid");

        List<ReportRow> reports = reportDao.listByUserFiltered(userId, status, from, projectId, REPORT_LIMIT);
        List<WeeklyRow> weeklies = weeklyDao.listByUserFiltered(userId, status, from, projectId, WEEKLY_LIMIT);

        req.setAttribute("reports", reports);
        req.setAttribute("weeklies", weeklies);
        req.setAttribute("projectOptions", projectDao.listFilterOptions(userId));
        req.setAttribute("st", Web.str(req, "st") == null ? "" : Web.str(req, "st"));
        req.setAttribute("range", range);
        req.setAttribute("pid", projectId);
        req.setAttribute("tabWeekly", Boolean.valueOf("weekly".equals(Web.str(req, "tab"))));
        req.setAttribute("filtered", Boolean.valueOf(status != null || from != null || projectId != null));
        req.setAttribute("truncated",
                Boolean.valueOf(reports.size() >= REPORT_LIMIT || weeklies.size() >= WEEKLY_LIMIT));

        forward(req, resp, "mine/index.jsp");
    }

    /** layout() 的产物：轴宽、今天节点位置、所有项目节点。 */
    private static final class Timeline {
        private final List<TimelineNode> nodes = new ArrayList<TimelineNode>();
        /** 轴宽只由最后一个节点算出；项目少时靠 CSS 的 min-width:100% 铺满容器，
         *  否则会凭空多出一截"看起来能滚、滚过去却是空的"的轴 */
        private int width = 0;
        private int todayX = PAD_LEFT;
    }

    /**
     * 时间轴布局：把「还剩几天」翻译成像素。
     *
     * 三条规则，缺一不可：
     *   1. 今天固定在 PAD_LEFT，未来的项目往右、超期的项目往左 —— 超期是真的"已经过去了"，
     *      画到右边会误导；
     *   2. 相邻节点至少隔 NODE_GAP：两个项目同期截止时按真实天数算会完全重叠，
     *      这里做一次「向右推挤」，保证卡片永远可读（轴因此不是严格等比，但趋势是对的）；
     *   3. 推挤后最左可能为负，整体平移回 PAD_LEFT 以内。
     */
    private Timeline layout(List<Project> projects) {
        Timeline t = new Timeline();
        int n = projects.size();
        if (n == 0) {
            return t;
        }

        // 以「今天」为界分两段排：超期项目从右往左推，未到期项目从左往右推。
        // 两条游标各自独立，跨过今天的那个节点还要额外让开 MIN_FROM_TODAY，
        // 否则最近的节点会贴在「今天」上，日期标签糊成一团。
        int[] x = new int[n];
        int overdue = 0;
        for (int i = 0; i < n; i++) {
            if (projects.get(i).getPlannedEndDate() != null && projects.get(i).getRemainingDays() < 0) {
                overdue++;
            }
        }

        // 超期段：从最靠右的一个开始往左排
        int cursor = -MIN_FROM_TODAY;
        for (int i = overdue - 1; i >= 0; i--) {
            int natural = projects.get(i).getRemainingDays() * PX_PER_DAY;
            x[i] = Math.min(natural, cursor);
            cursor = x[i] - NODE_GAP;
        }

        // 未到期段：从今天的右侧开始往右排
        int rightCursor = overdue > 0 ? Math.max(x[overdue - 1] + NODE_GAP, MIN_FROM_TODAY)
                : MIN_FROM_TODAY;
        for (int i = overdue; i < n; i++) {
            Project p = projects.get(i);
            // 没设计划完成日的排最后：不参与天数换算，跟着游标走
            int natural = p.getPlannedEndDate() == null ? rightCursor
                    : p.getRemainingDays() * PX_PER_DAY;
            x[i] = Math.max(natural, rightCursor);
            rightCursor = x[i] + NODE_GAP;
        }

        // 整体右移，让最靠左的节点也落在 PAD_LEFT 右边
        int min = 0;
        for (int i = 0; i < n; i++) {
            min = Math.min(min, x[i]);
        }
        int shift = PAD_LEFT - min;
        t.todayX = shift;

        int maxRight = 0;
        for (int i = 0; i < n; i++) {
            Project p = projects.get(i);
            TimelineNode node = new TimelineNode(p);
            node.setX(x[i] + shift);
            node.setLane(i % 2);
            node.setDayOffset(p.getPlannedEndDate() == null ? 0 : p.getRemainingDays());
            node.setMarkText(p.getPlannedEndDate() == null ? "未定"
                    : p.getPlannedEndDate().toString().substring(5));
            // 首尾卡片的左边界收敛在轴内，否则会被横向滚动容器裁掉
            node.setLeft(Math.max(node.getX() - CARD_W / 2, 8));
            t.nodes.add(node);
            maxRight = Math.max(maxRight, node.getX() + CARD_W / 2);
        }
        t.width = maxRight + 40;
        return t;
    }
}