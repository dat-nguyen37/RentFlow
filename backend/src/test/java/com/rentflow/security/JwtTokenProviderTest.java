package com.rentflow.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import io.jsonwebtoken.Claims;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("cmVudGZsb3ctdGVzdC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMjU2LWJpdHMtbG9uZw==");
        properties.setAccessExpirationMs(900_000L);
        properties.setRefreshExpirationMs(604_800_000L);

        jwtTokenProvider = new JwtTokenProvider(properties);

        sampleUser = User.builder()
                .fullName("Nguyễn Văn Chủ")
                .email("owner@rentflow.vn")
                .phone("0901234567")
                .passwordHash("hashed")
                .role(UserRole.OWNER)
                .status(UserStatus.ACTIVE)
                .build();
        sampleUser.setId(UUID.randomUUID());
    }

    @Test
    void shouldGenerateAndValidateAccessToken() {
        String token = jwtTokenProvider.generateAccessToken(sampleUser);

        assertThat(jwtTokenProvider.isValidAccessToken(token)).isTrue();
        Claims claims = jwtTokenProvider.parseClaims(token);
        assertThat(jwtTokenProvider.extractUserId(claims)).isEqualTo(sampleUser.getId());
        assertThat(jwtTokenProvider.extractRole(claims)).isEqualTo(UserRole.OWNER);
    }

    @Test
    void shouldRejectRefreshTokenAsAccessToken() {
        JwtTokenProvider.RefreshTokenPayload refreshPayload = jwtTokenProvider.generateRefreshToken(sampleUser);

        assertThat(jwtTokenProvider.isValidAccessToken(refreshPayload.token())).isFalse();
        Claims claims = jwtTokenProvider.parseClaims(refreshPayload.token());
        assertThat(claims.getId()).isEqualTo(refreshPayload.tokenId());
        assertThat(claims.get(JwtTokenProvider.CLAIM_TOKEN_TYPE, String.class))
                .isEqualTo(JwtTokenProvider.TOKEN_TYPE_REFRESH);
    }
}
