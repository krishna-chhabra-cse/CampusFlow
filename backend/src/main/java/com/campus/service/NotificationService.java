package com.campus.service;

import com.campus.model.Notification;
import com.campus.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notifyUser(Long userId, String title, String message) {
        Notification n = new Notification(userId, title, message);
        try {
            notificationRepository.save(n);
            log.info("Notification sent to User ID={}: {}", userId, title);
        } catch (Exception ex) {
            log.error("Failed to persist notification for user {}: {}", userId, ex.getMessage());
        }
    }

    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserId(userId);
    }

    public void markRead(Long notificationId) {
        notificationRepository.markAsRead(notificationId);
    }
}
