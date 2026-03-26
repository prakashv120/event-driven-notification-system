package com.example.notification.repository;

import com.example.notification.entity.Notification;
import com.example.notification.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserId(Long userId);

    List<Notification> findByStatusAndScheduledAtBefore(NotificationStatus status, LocalDateTime time);
}
