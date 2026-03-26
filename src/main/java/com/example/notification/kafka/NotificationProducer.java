package com.example.notification.kafka;

import com.example.notification.config.KafkaConfig;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.service.NotificationSenderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final org.springframework.context.ApplicationContext applicationContext;

    public void sendNotificationEvent(NotificationResponse notification) {
        log.info("Attempting to publish notification event to Kafka: {}", notification.getId());
        try {
            // Use a short timeout to check if Kafka is available
            kafkaTemplate.send(KafkaConfig.NOTIFICATION_TOPIC, String.valueOf(notification.getId()), notification)
                    .get(5, java.util.concurrent.TimeUnit.SECONDS);
            log.info("Successfully published notification event to Kafka: {}", notification.getId());
        } catch (Exception e) {
            log.error("Kafka is unavailable, falling back to direct processing for notification: {}. Error: {}",
                    notification.getId(), e.getMessage());

            // Fallback: trigger processing directly if Kafka fails
            applicationContext.getBean(NotificationSenderService.class).processNotification(notification.getId());
        }
    }
}
