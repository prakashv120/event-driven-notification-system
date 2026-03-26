package com.example.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {
    public void send(String email, String message) {
        log.info("Sending EMAIL to {}: {}", email, message);
        // Simulate email sending
    }
}
