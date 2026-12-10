package com.rentflow.module.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.auth.domain.User;
import com.rentflow.module.auth.domain.UserRole;
import com.rentflow.module.auth.domain.UserStatus;
import com.rentflow.module.auth.dto.AuthResponse;
import com.rentflow.module.auth.dto.LoginRequest;
import com.rentflow.module.auth.dto.RegisterOwnerRequest;
import com.rentflow.module.auth.dto.UserProfileResponse;
import com.rentflow.module.auth.mapper.AuthMapper;
import com.rentflow.module.auth.repository.UserRepository;
import com.rentflow.security.JwtTokenProvider;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private AuthMapper authMapper;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerOwnerShouldCreateOwnerAndIssueTokens() {
        RegisterOwnerRequest request = new RegisterOwnerRequest(
                "Trần Thị Mai",
                "Mai@RentFlow.vn",
                "0912345678",
                "Password@123"
        );
        UUID userId = UUID.randomUUID();
        User savedUser = User.builder()
                .fullName("Trần Thị Mai")
                .email("mai@rentflow.vn")
                .phone("0912345678")
                .passwordHash("encoded-password")
                .role(UserRole.OWNER)
                .status(UserStatus.ACTIVE)
                .build();
        savedUser.setId(userId);

        when(userRepository.existsByEmailIgnoreCase("mai@rentflow.vn")).thenReturn(false);
        when(userRepository.existsByPhone("0912345678")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtTokenProvider.generateAccessToken(savedUser)).thenReturn("access-jwt");
        when(jwtTokenProvider.generateRefreshToken(savedUser))
                .thenReturn(new JwtTokenProvider.RefreshTokenPayload("refresh-jwt", "jti-123", 604800000L));
        when(jwtTokenProvider.getAccessExpirationSeconds()).thenReturn(900L);
        when(authMapper.toUserProfile(savedUser)).thenReturn(new UserProfileResponse(
                userId, "Trần Thị Mai", "mai@rentflow.vn", "0912345678",
                UserRole.OWNER, UserStatus.ACTIVE, null, null, null, OffsetDateTime.now()
        ));

        AuthResponse response = authService.registerOwner(request);

        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh-jwt");
        assertThat(response.user().role()).isEqualTo(UserRole.OWNER);
        verify(refreshTokenService).store(eq("jti-123"), eq(userId), anyLong());
    }

    @Test
    void registerOwnerShouldRejectDuplicateEmail() {
        RegisterOwnerRequest request = new RegisterOwnerRequest(
                "Trần Thị Mai", "mai@rentflow.vn", "0912345678", "Password@123"
        );
        when(userRepository.existsByEmailIgnoreCase("mai@rentflow.vn")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerOwner(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);
    }

    @Test
    void loginShouldRejectInvalidPassword() {
        User user = User.builder()
                .email("tenant@rentflow.vn")
                .phone("0988777666")
                .passwordHash("hashed")
                .role(UserRole.TENANT)
                .status(UserStatus.ACTIVE)
                .build();
        when(userRepository.findByEmailIgnoreCase("tenant@rentflow.vn")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("tenant@rentflow.vn", "wrong")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }
}
