package com.example.report.dto;

import com.example.report.util.DateUtils;

import java.sql.Timestamp;

/** 消息中心列表行。 */
public class MessageRow {

    private Long id;
    private String title;
    private String content;
    private int msgType;
    private int isRead;
    private Timestamp createdAt;

    public boolean isUnread() {
        return isRead == 0;
    }

    public String getTypeLabel() {
        return msgType == 1 ? "催报提醒" : "系统通知";
    }

    public String getTimeText() {
        if (createdAt == null) {
            return "";
        }
        return new java.text.SimpleDateFormat("MM-dd HH:mm").format(createdAt);
    }

    /** 顶栏浮层用相对时间，越近越口语。 */
    public String getAgoText() {
        return DateUtils.timeAgo(createdAt);
    }

    public String getTypeClass() {
        return msgType == 2 ? "is-system" : "is-remind";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getMsgType() {
        return msgType;
    }

    public void setMsgType(int msgType) {
        this.msgType = msgType;
    }

    public int getIsRead() {
        return isRead;
    }

    public void setIsRead(int isRead) {
        this.isRead = isRead;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
