package com.sample.controllers;

import com.sample.dto.NotificationDto;
import com.sample.entity.User;
import com.sample.service.CurrentUserService;
import com.sample.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationController(NotificationService notificationService, CurrentUserService currentUserService) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationDto>> getMyNotifications() {
        User user = currentUserService.getCurrentUser();
        return ResponseEntity.ok(notificationService.getMyNotifications(user));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationDto> markAsRead(@PathVariable Long id) {
        User user = currentUserService.getCurrentUser();
        return ResponseEntity.ok(notificationService.markAsRead(user, id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() {
        User user = currentUserService.getCurrentUser();
        notificationService.markAllAsRead(user);
        return ResponseEntity.noContent().build();
    }
}
