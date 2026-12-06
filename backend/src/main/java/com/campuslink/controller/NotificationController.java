package com.campuslink.controller;

import com.campuslink.dto.NotificationDtos;
import com.campuslink.service.NotificationService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public List<NotificationDtos.NotificationResponse> myNotifications() {
        return notificationService.myNotifications();
    }

    @GetMapping("/unread-count")
    public NotificationDtos.UnreadCountResponse unreadCount() {
        return notificationService.unreadCount();
    }

    @PutMapping("/{id}/read")
    public NotificationDtos.NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @PutMapping("/read-all")
    public NotificationDtos.UnreadCountResponse markAllRead() {
        return notificationService.markAllRead();
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        notificationService.delete(id);
        return Map.of("message", "Notification was deleted.");
    }
}
