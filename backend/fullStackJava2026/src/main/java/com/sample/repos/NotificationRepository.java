package com.sample.repos;

import com.sample.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrderByCreatedAtDesc(int userId);
    long countByUserIdAndReadFlagFalse(int userId);
}
