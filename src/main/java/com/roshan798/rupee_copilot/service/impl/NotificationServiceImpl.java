package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.dto.NotificationResponse;
import com.roshan798.rupee_copilot.entity.Notification;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.repository.NotificationRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepo notificationRepo;
    private final UserRepo userRepo;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(boolean unreadOnly) {
        Long userId = getCurrentUserId();
        List<Notification> notifications = unreadOnly
                ? notificationRepo.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId)
                : notificationRepo.findByUserIdOrderByCreatedAtDesc(userId);

        return notifications.stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return notificationRepo.countByUserIdAndReadFalse(getCurrentUserId());
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long id) {
        Long userId = getCurrentUserId();
        Notification notification = notificationRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));

        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepo.save(notification);
        }
        return toResponse(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        notificationRepo.markAllAsReadByUserId(getCurrentUserId());
    }

    private Long getCurrentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return user.getUserId();
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}