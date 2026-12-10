package com.rentflow.module.auth.controller;

import com.rentflow.common.dto.ApiResponse;
import com.rentflow.module.auth.dto.AuthResponse;
import com.rentflow.module.auth.dto.LoginRequest;
import com.rentflow.module.auth.dto.LogoutRequest;
import com.rentflow.module.auth.dto.RefreshTokenRequest;
import com.rentflow.module.auth.dto.RegisterOwnerRequest;
import com.rentflow.module.auth.dto.UserProfileResponse;
import com.rentflow.module.auth.service.AuthService;
import com.rentflow.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Đăng ký Chủ trọ, Đăng nhập JWT và quản lý phiên")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register-owner")
    @Operation(summary = "Đăng ký tài khoản Chủ trọ (OWNER)")
    public ResponseEntity<ApiResponse<AuthResponse>> registerOwner(@Valid @RequestBody RegisterOwnerRequest request) {
        AuthResponse response = authService.registerOwner(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Đăng ký tài khoản Chủ trọ thành công"));
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập bằng Email hoặc Số điện thoại (OWNER / MANAGER / TENANT)")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Đăng nhập thành công"));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Cấp lại cặp Access/Refresh Token mới (Refresh Token Rotation)")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Làm mới phiên đăng nhập thành công"));
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất và thu hồi Refresh Token trên Redis")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.okMessage("Đăng xuất thành công"));
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản hiện tại")
    public ResponseEntity<ApiResponse<UserProfileResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserProfileResponse profile = authService.getProfile(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(profile));
    }
}
