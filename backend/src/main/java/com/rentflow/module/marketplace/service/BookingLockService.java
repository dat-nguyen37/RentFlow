package com.rentflow.module.marketplace.service;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Distributed lock helper backed by Redis to serialize concurrent room hold-deposit attempts
 * and deduplicate scheduled cron executions across multiple instances.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingLockService {

    private static final String ROOM_HOLD_LOCK_PREFIX = "rentflow:lock:room-hold:";
    private static final String CRON_LOCK_KEY = "rentflow:lock:cron:booking-expiration";

    private final StringRedisTemplate stringRedisTemplate;

    public boolean tryAcquireRoomHoldLock(UUID roomId, String token, Duration ttl) {
        String key = ROOM_HOLD_LOCK_PREFIX + roomId;
        try {
            Boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(key, token, ttl);
            return Boolean.TRUE.equals(acquired);
        } catch (Exception ex) {
            // Fall back to database @Version optimistic locking if Redis is momentarily unreachable.
            log.warn("Redis lock unavailable for room {}, falling back to JPA @Version lock: {}", roomId, ex.getMessage());
            return true;
        }
    }

    public void releaseRoomHoldLock(UUID roomId, String token) {
        String key = ROOM_HOLD_LOCK_PREFIX + roomId;
        try {
            String current = stringRedisTemplate.opsForValue().get(key);
            if (Objects.equals(current, token)) {
                stringRedisTemplate.delete(key);
            }
        } catch (Exception ex) {
            log.warn("Failed to release Redis lock for room {}: {}", roomId, ex.getMessage());
        }
    }

    public boolean tryAcquireCronLock(String token, Duration ttl) {
        try {
            Boolean acquired = stringRedisTemplate.opsForValue().setIfAbsent(CRON_LOCK_KEY, token, ttl);
            return Boolean.TRUE.equals(acquired);
        } catch (Exception ex) {
            log.warn("Redis cron lock unavailable, running expiration check locally: {}", ex.getMessage());
            return true;
        }
    }

    public void releaseCronLock(String token) {
        try {
            String current = stringRedisTemplate.opsForValue().get(CRON_LOCK_KEY);
            if (Objects.equals(current, token)) {
                stringRedisTemplate.delete(CRON_LOCK_KEY);
            }
        } catch (Exception ex) {
            log.warn("Failed to release Redis cron lock: {}", ex.getMessage());
        }
    }
}
