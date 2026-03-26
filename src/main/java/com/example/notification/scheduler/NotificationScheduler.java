package com.example.notification.scheduler;

import com.example.notification.entity.Notification;
import com.example.notification.enums.NotificationStatus;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.service.NotificationSenderService;
import com.example.notification.service.RetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final NotificationRepository notificationRepository;
    private final NotificationSenderService notificationSenderService;
    private final RetryService retryService;

    @Scheduled(fixedRate = 60000) // Every minute
    public void processScheduledNotifications() {
        log.info("Checking for scheduled notifications...");
        List<Notification> scheduled = notificationRepository.findByStatusAndScheduledAtBefore(
                NotificationStatus.PENDING, LocalDateTime.now());

        for (Notification notification : scheduled) {
            log.info("Processing scheduled notification: {}", notification.getId());
            notificationSenderService.processNotification(notification.getId());
        }
    }

    @Scheduled(fixedRate = 30000) // Every 30 seconds
    public void processRetries() {
        Set<Object> pendingRetryIds = retryService.getPendingRetries();
        if (pendingRetryIds.isEmpty())
            return;

        log.info("Found {} notifications pending retry in Redis", pendingRetryIds.size());
        for (Object idObj : pendingRetryIds) {
            Long id = Long.valueOf(idObj.toString());
            log.info("Retrying notification: {}", id);
            notificationSenderService.processNotification(id);
        }
    }
}
