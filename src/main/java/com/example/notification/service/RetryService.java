package com.example.notification.service;

import com.example.notification.dto.NotificationResponse;
import com.example.notification.entity.Notification;
import com.example.notification.enums.NotificationStatus;
import com.example.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetryService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final NotificationRepository notificationRepository;
    private static final String RETRY_SET_KEY = "notification:retries";

    // In-memory fallback
    private final Map<String, Long> inMemoryRetries = new ConcurrentHashMap<>();

    public void scheduleRetry(Long notificationId, int currentRetryCount) {
        int nextRetryCount = currentRetryCount + 1;
        if (nextRetryCount > 3) {
            log.error("Max retries reached for notification: {}", notificationId);
            updateStatus(notificationId, NotificationStatus.FAILED);
            return;
        }

        long delayInMinutes = getDelayInMinutes(nextRetryCount);
        long nextRetryTimestamp = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(delayInMinutes);

        log.info("Scheduling retry #{} for notification: {} in {} minutes", nextRetryCount, notificationId,
                delayInMinutes);

        try {
            // Store in Redis Sorted Set (ZSET) with next retry timestamp as score
            redisTemplate.opsForZSet().add(RETRY_SET_KEY, notificationId.toString(), (double) nextRetryTimestamp);
            log.debug("Successfully scheduled retry in Redis for notification: {}", notificationId);
        } catch (Exception e) {
            log.warn("Redis is unavailable, falling back to in-memory retry for notification: {}. Error: {}",
                    notificationId, e.getMessage());
            inMemoryRetries.put(notificationId.toString(), nextRetryTimestamp);
        }

        updateStatus(notificationId, NotificationStatus.RETRYING);
    }

    private long getDelayInMinutes(int retryCount) {
        return switch (retryCount) {
            case 1 -> 1;
            case 2 -> 5;
            case 3 -> 30;
            default -> 0;
        };
    }

    private void updateStatus(Long id, NotificationStatus status) {
        notificationRepository.findById(id).ifPresent(n -> {
            n.setStatus(status);
            notificationRepository.save(n);
        });
    }

    public Set<Object> getPendingRetries() {
        long now = System.currentTimeMillis();
        Set<Object> allRetries = new HashSet<>();

        // Try Redis
        try {
            Set<Object> redisRetries = redisTemplate.opsForZSet().rangeByScore(RETRY_SET_KEY, 0, (double) now);
            if (redisRetries != null) {
                allRetries.addAll(redisRetries);
            }
        } catch (Exception e) {
            log.warn("Redis is unavailable while fetching retries: {}", e.getMessage());
        }

        // Add in-memory retries
        inMemoryRetries.entrySet().stream()
                .filter(entry -> entry.getValue() <= now)
                .forEach(entry -> allRetries.add(entry.getKey()));

        return allRetries;
    }

    public void clearRetry(Long notificationId) {
        String idStr = notificationId.toString();
        try {
            redisTemplate.opsForZSet().remove(RETRY_SET_KEY, idStr);
        } catch (Exception e) {
            log.warn("Redis is unavailable while clearing retry: {}", e.getMessage());
        }
        inMemoryRetries.remove(idStr);
    }
}
