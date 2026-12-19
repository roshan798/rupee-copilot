package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.NotificationResponse;

import java.util.List;

public interface NotificationService {
    List<NotificationResponse> getMyNotifications(boolean unreadOnly);

    long getUnreadCount();

    NotificationResponse markAsRead(Long id);

    void markAllAsRead();
}