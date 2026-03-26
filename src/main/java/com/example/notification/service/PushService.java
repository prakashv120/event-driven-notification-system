package com.example.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class PushService {
    public void send(String deviceToken, String message) {
        log.info("Sending PUSH to {}: {}", deviceToken, message);
        // Simulate push notification sending
    }
}
