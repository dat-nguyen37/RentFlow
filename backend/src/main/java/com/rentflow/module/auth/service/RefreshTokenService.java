package com.rentflow.module.auth.service;

import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final String KEY_PREFIX = "rentflow:auth:refresh:";

    private final StringRedisTemplate redisTemplate;

    public void store(String tokenId, UUID userId, long ttlMillis) {
        redisTemplate.opsForValue().set(buildKey(tokenId), userId.toString(), Duration.ofMillis(ttlMillis));
    }

    public boolean isActive(String tokenId, UUID expectedUserId) {
        String storedUserId = redisTemplate.opsForValue().get(buildKey(tokenId));
        return storedUserId != null && storedUserId.equals(expectedUserId.toString());
    }

    public void revoke(String tokenId) {
        redisTemplate.delete(buildKey(tokenId));
    }

    private String buildKey(String tokenId) {
        return KEY_PREFIX + tokenId;
    }
}
