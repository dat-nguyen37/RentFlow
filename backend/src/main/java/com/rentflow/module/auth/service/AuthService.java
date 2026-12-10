package com.rentflow.module.auth.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import com.rentflow.module.auth.dto.AuthResponse;
import com.rentflow.module.auth.dto.LoginRequest;
import com.rentflow.module.auth.dto.LogoutRequest;
import com.rentflow.module.auth.dto.RefreshTokenRequest;
import com.rentflow.module.auth.dto.RegisterOwnerRequest;
import com.rentflow.module.auth.dto.UserProfileResponse;
import com.rentflow.module.auth.mapper.AuthMapper;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuthMapper authMapper;

    @Transactional
    public AuthResponse registerOwner(RegisterOwnerRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String normalizedPhone = request.phone().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new BusinessException(ErrorCode.PHONE_ALREADY_EXISTS);
        }

        User owner = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phone(normalizedPhone)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.OWNER)
                .status(UserStatus.ACTIVE)
                .build();

        User saved = userRepository.save(owner);
        return issueTokens(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        User user = userRepository.findByEmailIgnoreCase(identifier)
                .or(() -> userRepository.findByPhone(identifier))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        ensureActiveAccount(user);
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        Claims claims = parseRefreshClaims(request.refreshToken());
        String tokenId = claims.getId();
        UUID userId = jwtTokenProvider.extractUserId(claims);

        if (tokenId == null || !refreshTokenService.isActive(tokenId, userId)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
        ensureActiveAccount(user);

        // Rotate refresh token: revoke previous jti and issue a fresh pair
        refreshTokenService.revoke(tokenId);
        return issueTokens(user);
    }

    public void logout(LogoutRequest request) {
        try {
            Claims claims = parseRefreshClaims(request.refreshToken());
            if (claims.getId() != null) {
                refreshTokenService.revoke(claims.getId());
            }
        } catch (BusinessException ignored) {
            // Idempotent logout: invalid/expired token is already unusable
        }
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thông tin người dùng"));
        return authMapper.toUserProfile(user);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(user);
        JwtTokenProvider.RefreshTokenPayload refreshPayload = jwtTokenProvider.generateRefreshToken(user);
        refreshTokenService.store(refreshPayload.tokenId(), user.getId(), refreshPayload.ttlMillis());

        return new AuthResponse(
                accessToken,
                refreshPayload.token(),
                "Bearer",
                jwtTokenProvider.getAccessExpirationSeconds(),
                authMapper.toUserProfile(user)
        );
    }

    private Claims parseRefreshClaims(String refreshToken) {
        try {
            Claims claims = jwtTokenProvider.parseClaims(refreshToken);
            String tokenType = claims.get(JwtTokenProvider.CLAIM_TOKEN_TYPE, String.class);
            if (!JwtTokenProvider.TOKEN_TYPE_REFRESH.equals(tokenType)) {
                throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
            }
            return claims;
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
    }

    private void ensureActiveAccount(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }
    }
}
