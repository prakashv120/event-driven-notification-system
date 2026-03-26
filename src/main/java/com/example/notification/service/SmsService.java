package com.example.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SmsService {
    public void send(String phoneNumber, String message) {
        log.info("Sending SMS to {}: {}", phoneNumber, message);
        // Simulate SMS sending
    }
}
