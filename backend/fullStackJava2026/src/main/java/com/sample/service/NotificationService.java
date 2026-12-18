package com.sample.service;

import com.sample.dto.NotificationDto;
import com.sample.entity.Notification;
import com.sample.entity.User;
import com.sample.exception.ApiException;
import com.sample.repos.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notify(User recipient, String title, String message, String type) {
        if (recipient == null) return;
        Notification notification = Notification.builder()
                .user(recipient)
                .title(title)
                .message(message)
                .type(type != null ? type : "INFO")
                .readFlag(false)
                .build();
        notificationRepository.save(notification);
    }

    public List<NotificationDto> getMyNotifications(User user) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public NotificationDto markAsRead(User user, Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));
        if (notification.getUser().getId() != user.getId()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cannot modify another user's notification.");
        }
        notification.setReadFlag(true);
        return toDto(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllAsRead(User user) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(user.getId());
        for (Notification n : list) {
            if (!n.isReadFlag()) {
                n.setReadFlag(true);
            }
        }
        notificationRepository.saveAll(list);
    }

    private NotificationDto toDto(Notification n) {
        return NotificationDto.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .read(n.isReadFlag())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
