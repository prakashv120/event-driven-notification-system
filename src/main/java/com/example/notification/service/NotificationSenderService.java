package com.example.notification.service;

import com.example.notification.dto.NotificationResponse;
import com.example.notification.entity.Notification;
import com.example.notification.entity.NotificationLog;
import com.example.notification.enums.NotificationStatus;
import com.example.notification.enums.NotificationType;
import com.example.notification.repository.NotificationLogRepository;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.kafka.NotificationProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationSenderService {

    private final NotificationRepository notificationRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final PushService pushService;
    private final RateLimiterService rateLimiterService;
    private final RetryService retryService;

    @Transactional
    public void processNotification(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + notificationId));

        if (!rateLimiterService.tryConsume(notification.getUser().getId())) {
            log.warn("Rate limit exceeded for user: {}. Re-queueing notification: {}",
                    notification.getUser().getId(), notificationId);
            // Re-queue to Kafka or schedule a retry
            retryService.scheduleRetry(notificationId, notification.getRetryCount());
            return;
        }

        try {
            send(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            retryService.clearRetry(notificationId);
            logInfo(notification, "Successfully sent");
        } catch (Exception e) {
            log.error("Failed to send notification: {}. Error: {}", notificationId, e.getMessage());
            notification.setRetryCount(notification.getRetryCount() + 1);
            notification.setStatus(NotificationStatus.RETRYING);
            retryService.scheduleRetry(notificationId, notification.getRetryCount() - 1); // scheduleRetry uses current
                                                                                          // count
            logError(notification, e.getMessage());
        }

        notificationRepository.save(notification);
    }

    private void send(Notification notification) {
        NotificationType type = notification.getType();
        String message = notification.getMessage();

        switch (type) {
            case EMAIL -> emailService.send(notification.getUser().getEmail(), message);
            case SMS -> smsService.send(notification.getUser().getPhoneNumber(), message);
            case PUSH -> pushService.send(notification.getUser().getDeviceToken(), message);
        }
    }

    private void logInfo(Notification notification, String details) {
        NotificationLog logEntry = NotificationLog.builder()
                .notification(notification)
                .status(NotificationStatus.SENT)
                .details(details)
                .processAt(LocalDateTime.now())
                .build();
        notificationLogRepository.save(logEntry);
    }

    private void logError(Notification notification, String error) {
        NotificationLog logEntry = NotificationLog.builder()
                .notification(notification)
                .status(NotificationStatus.FAILED)
                .details(error)
                .processAt(LocalDateTime.now())
                .build();
        notificationLogRepository.save(logEntry);
    }
}
