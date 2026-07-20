package com.expensetracker.dto;

import com.expensetracker.entity.Notification;
import com.expensetracker.entity.NotificationType;

import java.time.Instant;

public class NotificationResponse {

    private Long id;
    private String message;
    private NotificationType type;
    private boolean read;
    private Instant createdAt;

    public static NotificationResponse from(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.id = n.getId();
        r.message = n.getMessage();
        r.type = n.getType();
        r.read = n.isReadFlag();
        r.createdAt = n.getCreatedAt();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
