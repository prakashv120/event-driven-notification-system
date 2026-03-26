package com.example.notification.kafka;

import com.example.notification.dto.NotificationResponse;
import com.example.notification.service.NotificationSenderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationSenderService notificationSenderService;

    @KafkaListener(topics = "notification-events", groupId = "notification-group")
    public void consume(String message) {
        System.out.println("Received message: " + message);
    }
}
