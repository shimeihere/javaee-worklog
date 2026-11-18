package com.example.report.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/** 站内信：1 催报提醒 / 2 系统通知。 */
public class SysMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int TYPE_REMIND = 1;
    public static final int TYPE_SYSTEM = 2;

    private Long id;
    private Long userId;
    private String title;
    private String content;
    private int msgType;
    private int isRead;
    private Timestamp createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public boolean isUnread() {
        return isRead == 0;
    }
}
