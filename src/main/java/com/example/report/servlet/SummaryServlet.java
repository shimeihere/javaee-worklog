package com.example.report.servlet;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.ProjectDao;
import com.example.report.dao.StatsDao;
import com.example.report.dto.PageInfo;
import com.example.report.dto.SummaryRow;
import com.example.report.entity.User;
import com.example.report.util.DateUtils;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 汇总中心：四个维度（按项目 / 按部门 / 按人 / 按时间）+ 日期区间 + 部门/项目/关键字筛选
 * + 成员明细下钻 + CSV 导出。
 *
 * 数据范围（DataScope）：
 *   高管   —— 全公司（deptScope 返回 null），可以选部门
 *   负责人 —— 只能看本部门（deptScope 返回自己的 deptId），部门下拉不出现
 * 范围由服务端从 session 取，URL 上带 deptId 也只在高管时生效 —— 改 URL 看不到别人的部门。
 *
 * 分页在内存里做：四维度聚合结果最多几百行，SQL 分页反而要跑两遍聚合，不值得。
 */
public class SummaryServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final StatsDao statsDao = new StatsDao();
    private final DepartmentDao deptDao = new DepartmentDao();
    private final ProjectDao projectDao = new ProjectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = me(req);
        Long scope = deptScope(user);
        boolean executive = user.isExecutive();

        String dim = Web.str(req, "dim");
        if (dim == null) {
            dim = "user";
        }

        LocalDate today = DateUtils.today();
        LocalDate[] range = range(req, today);
        LocalDate from = range[0];
        LocalDate to = range[1];

        Date sqlFrom = DateUtils.toSqlDate(from);
        Date sqlTo = DateUtils.toSqlDate(to);
        int workdays = DateUtils.workdays(from, to);

        // 部门筛选：只有高管能选，负责人被强制锁在自己部门
        Long deptFilter = scope;
        if (executive) {
            deptFilter = Web.lng(req, "deptId");
        }
        Long projectFilter = Web.lng(req, "projectId");
        String keyword = Web.str(req, "keyword");

        long fillers = deptFilter == null
                ? statsDao.countFillers(null)
                : statsDao.countFillers(deptFilter);

        List<SummaryRow> rows;
        if ("dept".equals(dim)) {
            rows = statsDao.byDept(sqlFrom, sqlTo, workdays, scope, projectFilter);
        } else if ("project".equals(dim)) {
            rows = statsDao.byProject(sqlFrom, sqlTo, workdays, scope, projectFilter);
        } else if ("date".equals(dim)) {
            rows = statsDao.byDate(sqlFrom, sqlTo, deptFilter, (int) fillers, projectFilter);
        } else {
            dim = "user";
            rows = statsDao.byUser(sqlFrom, sqlTo, deptFilter, workdays, projectFilter);
        }

        // 关键字：姓名 / 项目名 / 部门名 一起搜，模糊不分大小写
        if (keyword != null) {
            String kw = keyword.toLowerCase();
            java.util.Iterator<SummaryRow> it = rows.iterator();
            while (it.hasNext()) {
                SummaryRow row = it.next();
                String hay = (nz(row.getName()) + " " + nz(row.getSub()) + " " + nz(row.getExtra())
                        + " " + nz(row.getRoleCode())).toLowerCase();
                if (!hay.contains(kw)) {
                    it.remove();
                }
            }
        }

        Map<String, Object> overview = statsDao.overview(sqlFrom, sqlTo, scope);

        // 明细导出（CSV）：老师要求"数据可核对"，导出的是聚合结果，不带筛选后的当前页
        if ("csv".equals(Web.str(req, "export"))) {
            writeCsv(resp, dim, from, to, rows);
            return;
        }

        int page = Web.integer(req, "page", 1);
        int size = Web.integer(req, "size", 10);
        if (size < 5 || size > 100) {
            size = 10;
        }
        int total = rows.size();
        int fromIdx = Math.min(PageInfo.offset(page, size), total);
        int toIdx = Math.min(fromIdx + size, total);
        List<SummaryRow> pageRows = new ArrayList<SummaryRow>(rows.subList(fromIdx, toIdx));

        // ---------- 下钻弹窗改成 AJAX 片段，见 SummaryRosterServlet / SummaryDetailServlet ----------
        // 页面本身只负责渲染四维度表格；点开名单/明细由 /summary/roster、/summary/detail 单独出片段，
        // 好处是弹窗不再依赖整页刷新，越权也能直接拿到 403 状态码在前端提示。

        req.setAttribute("dim", dim);
        req.setAttribute("pageInfo", new PageInfo<SummaryRow>(pageRows, page, size, total));
        req.setAttribute("overview", overview);
        req.setAttribute("fromText", from.toString());
        req.setAttribute("toText", to.toString());
        req.setAttribute("workdays", Integer.valueOf(workdays));
        req.setAttribute("fillers", Long.valueOf(fillers));
        req.setAttribute("scopeName", scope == null ? "全公司" : user.getDeptName());
        req.setAttribute("keyword", keyword);
        req.setAttribute("deptFilter", deptFilter);
        req.setAttribute("projectFilter", projectFilter);
        req.setAttribute("isExecutive", Boolean.valueOf(executive));
        req.setAttribute("depts", executive ? deptDao.listAll() : null);
        req.setAttribute("projects", scope == null ? projectDao.listAll() : projectDao.listByDept(scope.longValue()));
        req.setAttribute("rate", Integer.valueOf(DateUtils.rate(
                ((Long) overview.get("submitted")).longValue(),
                ((Long) overview.get("total")).longValue())));
        forward(req, resp, "summary/index.jsp");
    }

    /** 默认区间：本月 1 号 ~ 今天；from > to 时自动交换，不报错。 */
    private LocalDate[] range(HttpServletRequest req, LocalDate today) {
        LocalDate from = DateUtils.parse(Web.str(req, "from")) != null
                ? DateUtils.parse(Web.str(req, "from")).toLocalDate()
                : today.withDayOfMonth(1);
        LocalDate to = DateUtils.parse(Web.str(req, "to")) != null
                ? DateUtils.parse(Web.str(req, "to")).toLocalDate()
                : today;
        if (from.isAfter(to)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        return new LocalDate[]{from, to};
    }

    private String nz(String value) {
        return value == null ? "" : value;
    }

    private void writeCsv(HttpServletResponse resp, String dim, LocalDate from, LocalDate to,
                          List<SummaryRow> rows) throws IOException {
        resp.setContentType("text/csv;charset=UTF-8");
        String fileName = "summary-" + dim + "-" + from + "_" + to + ".csv";
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        PrintWriter out = resp.getWriter();
        out.write('\ufeff');   // BOM：Excel 打开中文不乱码
        String dimLabel = "dept".equals(dim) ? "按部门" : ("project".equals(dim) ? "按项目"
                : ("date".equals(dim) ? "按时间" : "按人"));
        out.println("维度,名称,说明,人数,应提交,已提交,提交率,总工时,人均工时");
        for (SummaryRow row : rows) {
            out.println(csv(dimLabel) + "," + csv(row.getName()) + "," + csv(row.getSub()) + ","
                    + row.getMemberCount() + "," + row.getExpect() + "," + row.getSubmitted() + ","
                    + row.getRate() + "%," + row.getHoursText() + "," + row.getAvgText());
        }
        out.flush();
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
