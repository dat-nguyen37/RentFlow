package com.rentflow.infrastructure.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Lightweight, resilient Redis JSON cache helper using StringRedisTemplate + Jackson ObjectMapper.
 * Gracefully falls back to DB supplier if Redis is temporarily unavailable.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisCacheService {

    public static final String PUBLIC_FILTERS_KEY = "rentflow:cache:public:filters";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public <T> T getOrCompute(String key, Class<T> type, Duration ttl, Supplier<T> loader) {
        try {
            String cached = stringRedisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, type);
            }
        } catch (Exception ex) {
            log.debug("Redis cache read skipped for {}: {}", key, ex.getMessage());
        }

        T fresh = loader.get();
        if (fresh != null) {
            try {
                String json = objectMapper.writeValueAsString(fresh);
                stringRedisTemplate.opsForValue().set(key, json, ttl);
            } catch (Exception ex) {
                log.debug("Redis cache write skipped for {}: {}", key, ex.getMessage());
            }
        }
        return fresh;
    }

    public void evict(String key) {
        try {
            stringRedisTemplate.delete(key);
        } catch (Exception ex) {
            log.debug("Redis cache evict skipped for {}: {}", key, ex.getMessage());
        }
    }
}
