package com.example.report.servlet.admin;

import com.example.report.dao.DepartmentDao;
import com.example.report.dao.UserDao;
import com.example.report.dto.BatchImportResult;
import com.example.report.entity.Department;
import com.example.report.entity.User;
import com.example.report.servlet.BaseServlet;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 批量新增账号（仅 ADMIN，路由 /admin/users/batch）。
 *
 * 整个链路都是原生实现，没有 POI、没有 CSV 库：
 *   1. 前端把 textarea 里的整段文本 POST 过来；
 *   2. 这里 String.split("\n") 拆行、String.split(",") 拆字段；
 *   3. 先做「逐行校验 + 一次性去重」，把能写的行挑出来；
 *   4. 再交给 UserDao.batchInsert()，用 PreparedStatement.addBatch()/executeBatch() 一次性写入；
 *   5. 校验不过的行不阻断其它行，最后汇总「成功 X 条，失败 Y 条（行号：…）」。
 *
 * 为什么先校验再批量写，而不是边插边 catch：
 * 一次 executeBatch 是一批原子操作，某一行违反唯一键会让整批回滚，
 * 前面的好行也跟着白写。所以把「格式/存在性」这类可预判的错误提前挡掉，
 * 让 batch 只承接确定合法的数据；真遇到并发抢占账号这种意外，
 * 才退化到逐条写入并把具体行挑出来（见 importRows 的 catch 分支）。
 */
public class BatchCreateUserServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 一次最多处理的非空行数：防止误贴几万行把请求和数据库拖死。 */
    private static final int MAX_LINES = 500;

    private static final Set<String> ROLES = new HashSet<String>();

    static {
        ROLES.add(User.ROLE_ADMIN);
        ROLES.add(User.ROLE_DEPT_LEADER);
        ROLES.add(User.ROLE_EXECUTIVE);
        ROLES.add(User.ROLE_EMPLOYEE);
    }

    private final UserDao userDao = new UserDao();
    private final DepartmentDao deptDao = new DepartmentDao();

    /** 直接敲地址进来没有意义，回到列表页。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        redirect(req, resp, "/admin/users");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String block = Web.str(req, "rows");
        if (Web.blank(block)) {
            redirect(req, resp, "/admin/users?msg=batch_empty");
            return;
        }

        // 1. 按行拆：Windows 的 \r\n 在 split("\n") 后每行末尾会留一个 \r，下面 trim 掉
        String[] lines = block.split("\n");
        if (lines.length > MAX_LINES) {
            redirect(req, resp, "/admin/users?msg=batch_too_many");
            return;
        }

        BatchImportResult result = new BatchImportResult();
        List<Pending> pending = new ArrayList<Pending>();
        // 同一批里的账号也要去重，否则两行同账号会一起撞唯一键
        Map<String, Integer> seenInBatch = new LinkedHashMap<String, Integer>();
        Set<Long> deptIds = loadDeptIds();

        // 2. 逐行校验：格式错 / 角色错 / 部门不存在，就地记失败，不影响别的行
        for (int i = 0; i < lines.length; i++) {
            int lineNo = i + 1;
            String raw = lines[i].trim();
            if (raw.isEmpty()) {
                continue;   // 空行不算失败，粘贴时常带着空行
            }
            Pending row = parseLine(lineNo, raw, deptIds, result);
            if (row == null) {
                continue;   // parseLine 已经把原因记进 result
            }
            Integer firstLine = seenInBatch.get(row.user.getUsername());
            if (firstLine != null) {
                result.addFailure(lineNo, raw, "与本批次第 " + firstLine + " 行的账号重复");
                continue;
            }
            seenInBatch.put(row.user.getUsername(), Integer.valueOf(lineNo));
            pending.add(row);
        }

        // 3. 一次性查出库里已存在的账号，命中就跳过
        List<Pending> ready = new ArrayList<Pending>();
        if (!pending.isEmpty()) {
            Set<String> exists = userDao.existingUsernames(seenInBatch.keySet());
            for (Pending row : pending) {
                if (containsIgnoreCase(exists, row.user.getUsername())) {
                    result.addFailure(row.line, row.raw, "账号「" + row.user.getUsername() + "」已存在");
                } else {
                    ready.add(row);
                }
            }
        }

        // 4. 批量写入
        int inserted = importRows(ready, result);
        result.addOk(inserted);
        result.sortByLine();   // 失败明细按行号归位，页面上「行号：…」才是升序

        audit(req, "BATCH_CREATE_USER", "USER", null,
                "批量导入账号：成功 " + result.getOkCount() + " 条，失败 " + result.getFailCount()
                        + " 条" + (result.getFailCount() > 0 ? "（行号：" + result.getFailedLineText() + "）" : ""));

        // 5. PRG：结果挂 session 跨一次重定向，页面渲染后即丢弃
        req.getSession().setAttribute("batchResult", result);
        redirect(req, resp, "/admin/users?msg=batch");
    }

    /**
     * 写库：正常情况下一条 executeBatch 搞定；
     * 若整批因意外失败（并发下账号刚被别人建走），退化成逐条写，把坏行挑出来、好行照样落库。
     */
    private int importRows(List<Pending> rows, BatchImportResult result) {
        if (rows.isEmpty()) {
            return 0;
        }
        List<User> users = new ArrayList<User>(rows.size());
        for (Pending row : rows) {
            users.add(row.user);
        }
        try {
            return userDao.batchInsert(users);
        } catch (RuntimeException batchError) {
            int ok = 0;
            for (Pending row : rows) {
                try {
                    userDao.insert(row.user);
                    ok++;
                } catch (RuntimeException e) {
                    result.addFailure(row.line, row.raw, "写入失败：" + Web.brief(rootMessage(e), 60));
                }
            }
            return ok;
        }
    }

    /**
     * 校验一行并组装成 User。
     *
     * @return 校验通过的行；不通过时把失败原因写进 result 并返回 null
     */
    private Pending parseLine(int lineNo, String raw, Set<Long> deptIds, BatchImportResult result) {
        String[] f = raw.split(",");
        if (f.length < 3) {
            result.addFailure(lineNo, raw, "字段不足：需要 账号,姓名,角色,部门ID（部门ID 可留空）");
            return null;
        }
        String username = f[0].trim();
        String realName = f[1].trim();
        String role = f[2].trim().toUpperCase(java.util.Locale.ENGLISH);
        String deptText = f.length >= 4 ? f[3].trim() : "";

        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            result.addFailure(lineNo, raw, "账号不合法：只能是 3~20 位字母、数字或下划线");
            return null;
        }
        if (realName.isEmpty()) {
            result.addFailure(lineNo, raw, "姓名为空");
            return null;
        }
        if (realName.length() > 32) {
            result.addFailure(lineNo, raw, "姓名超过 32 个字符");
            return null;
        }
        if (!ROLES.contains(role)) {
            result.addFailure(lineNo, raw, "角色不合法：只能是 ADMIN / DEPT_LEADER / EXECUTIVE / EMPLOYEE");
            return null;
        }

        Long deptId = null;
        if (!deptText.isEmpty()) {
            try {
                deptId = Long.valueOf(deptText);
            } catch (NumberFormatException e) {
                result.addFailure(lineNo, raw, "部门 ID 必须是数字");
                return null;
            }
            if (!deptIds.contains(deptId)) {
                result.addFailure(lineNo, raw, "部门 ID " + deptText + " 不存在");
                return null;
            }
        }
        if (deptId == null
                && (User.ROLE_EMPLOYEE.equals(role) || User.ROLE_DEPT_LEADER.equals(role))) {
            result.addFailure(lineNo, raw, "员工与部门负责人必须指定部门 ID");
            return null;
        }

        User user = new User();
        user.setUsername(username);
        user.setRealName(realName);
        user.setRole(role);
        user.setDeptId(deptId);
        user.setStatus(User.STATUS_NORMAL);
        user.setPassword(User.DEFAULT_PASSWORD);   // 批量导入不单独设密码，统一初始密码
        return new Pending(lineNo, raw, user);
    }

    private Set<Long> loadDeptIds() {
        Set<Long> ids = new HashSet<Long>();
        for (Department d : deptDao.listAll()) {
            ids.add(d.getId());
        }
        return ids;
    }

    /** 库里的账号大小写可能不一致（排序规则不区分大小写），这里也按不区分比较。 */
    private boolean containsIgnoreCase(Set<String> values, String target) {
        for (String v : values) {
            if (v.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        String msg = t.getMessage();
        return msg == null ? t.getClass().getSimpleName() : msg;
    }

    /** 一行待写入的账号：原始行号与原文留着报错用，user 是校验通过后的实体。 */
    private static class Pending {

        private final int line;
        private final String raw;
        private final User user;

        private Pending(int line, String raw, User user) {
            this.line = line;
            this.raw = raw;
            this.user = user;
        }
    }
}
