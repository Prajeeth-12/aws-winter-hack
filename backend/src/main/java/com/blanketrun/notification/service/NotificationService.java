package com.blanketrun.notification.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.notification.dto.NotificationResponse;
import com.blanketrun.user.entity.User;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    void notifyUser(
            User user,
            String type,
            String title,
            String message,
            String referenceType,
            UUID referenceId
    );

    PageResponse<NotificationResponse> listForUser(String userEmail, boolean unreadOnly, Pageable pageable);

    long countUnread(String userEmail);

    NotificationResponse markRead(UUID notificationId, String userEmail);

    void markAllRead(String userEmail);
}
