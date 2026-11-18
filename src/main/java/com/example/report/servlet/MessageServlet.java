package com.example.report.servlet;

import com.example.report.dao.MessageDao;
import com.example.report.dao.StatsDao;
import com.example.report.dto.MessageRow;
import com.example.report.dto.PageInfo;
import com.example.report.dto.UserRow;
import com.example.report.entity.SysMessage;
import com.example.report.entity.User;
import com.example.report.util.Web;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 消息中心：看站内信 + 标已读 + 部门负责人催报。
 *
 * 查询参数：
 *   read=unread|read|all   已读状态（默认 all）
 *   type=1|2               消息类型（1 催报 / 2 通知，默认不限）
 *   page / size            分页
 *
 * 催报权限只给部门负责人（高管只看不催，管理员不碰业务），
 * 且一定用 session 里的 deptId 去取待催名单 —— URL 上写别的部门也无效。
 */
public class MessageServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final MessageDao messageDao = new MessageDao();
    private final StatsDao statsDao = new StatsDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        long userId = user.getId().longValue();

        String read = Web.str(req, "read");
        Integer isRead = "unread".equals(read) ? Integer.valueOf(0)
                : ("read".equals(read) ? Integer.valueOf(1) : null);
        Integer msgType = Web.integer(req, "type");

        int page = Web.integer(req, "page", 1);
        int size = Web.integer(req, "size", 10);
        if (size < 5 || size > 100) {
            size = 10;
        }

        List<MessageRow> rows = messageDao.page(userId, isRead, msgType,
                PageInfo.offset(page, size), size);
        long total = messageDao.countFiltered(userId, isRead, msgType);

        req.setAttribute("pageInfo", new PageInfo<MessageRow>(rows, page, size, total));
        req.setAttribute("readFilter", read == null ? "all" : read);
        req.setAttribute("typeFilter", msgType);
        req.setAttribute("unreadCount", Long.valueOf(messageDao.countUnread(userId)));
        forward(req, resp, "message/index.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = me(req);
        long userId = user.getId().longValue();
        String action = Web.str(req, "action");
        if (action == null) {
            action = "read";
        }

        if ("all".equals(action)) {
            int rows = messageDao.markAllRead(userId);
            redirect(req, resp, "/message?msg=allread&n=" + rows);
            return;
        }

        if ("read".equals(action)) {
            Long id = Web.lng(req, "id");
            if (id != null) {
                messageDao.markRead(id.longValue(), userId);
            }
            redirect(req, resp, "/message?msg=read");
            return;
        }

        if ("remind".equals(action)) {
            if (!user.isDeptLeader()) {
                redirect(req, resp, "/message?msg=noperm");
                return;
            }
            // 入口现在有两个：负责人工作台的「今日未交」弹窗、消息中心。
            // 从弹窗发起的，回工作台，别把用户从半路甩到消息中心。
            boolean fromWorkbench = "workbench".equals(Web.str(req, "from"));
            String back = fromWorkbench ? "/workbench" : "/message";
            Long targetId = Web.lng(req, "userId");
            List<UserRow> pending = statsDao.pendingToday(user.getDeptId());
            int sent = 0;
            for (UserRow row : pending) {
                if (targetId != null && row.getId().longValue() != targetId.longValue()) {
                    continue;
                }
                String title = "今日日报待提交";
                if (messageDao.existsToday(row.getId().longValue(), title)) {
                    continue;   // 今天已经催过，不重复打扰
                }
                SysMessage msg = new SysMessage();
                msg.setUserId(row.getId());
                msg.setTitle(title);
                msg.setContent("你今天的日报还未提交，请于 18:30 前完成填报。");
                msg.setMsgType(SysMessage.TYPE_REMIND);
                messageDao.insert(msg);
                sent++;
            }
            redirect(req, resp, back + "?msg=reminded&n=" + sent);
            return;
        }

        redirect(req, resp, "/message");
    }
}
