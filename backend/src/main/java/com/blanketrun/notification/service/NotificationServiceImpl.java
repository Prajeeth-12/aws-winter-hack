package com.blanketrun.notification.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.notification.dto.NotificationResponse;
import com.blanketrun.notification.entity.Notification;
import com.blanketrun.notification.mapper.NotificationMapper;
import com.blanketrun.notification.repository.NotificationRepository;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper mapper;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            NotificationMapper mapper
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void notifyUser(
            User user,
            String type,
            String title,
            String message,
            String referenceType,
            UUID referenceId
    ) {
        if (user == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listForUser(String userEmail, boolean unreadOnly, Pageable pageable) {
        User user = findUser(userEmail);
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDesc(user.getId(), pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(String userEmail) {
        return notificationRepository.countByUserIdAndReadFalse(findUser(userEmail).getId());
    }

    @Override
    @Transactional
    public NotificationResponse markRead(UUID notificationId, String userEmail) {
        User user = findUser(userEmail);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You cannot access another user's notification");
        }

        notification.setRead(true);
        return mapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public void markAllRead(String userEmail) {
        notificationRepository.markAllReadByUserId(findUser(userEmail).getId());
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
