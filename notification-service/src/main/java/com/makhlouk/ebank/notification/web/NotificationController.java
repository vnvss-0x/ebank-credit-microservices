package com.makhlouk.ebank.notification.web;

import com.makhlouk.ebank.notification.entities.Notification;
import com.makhlouk.ebank.notification.repositories.NotificationRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return notifications.findByClientIdOrderByCreatedAtDesc(jwt.getSubject());
    }
}
