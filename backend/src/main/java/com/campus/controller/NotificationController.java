package com.campus.controller;

import com.campus.model.Notification;
import com.campus.security.SecurityUser;
import com.campus.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<Notification> getMyNotifications(@AuthenticationPrincipal SecurityUser authUser) {
        return notificationService.getUserNotifications(authUser.getUser().getId());
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable("id") Long id) {
        notificationService.markRead(id);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read", "id", id));
    }
}
