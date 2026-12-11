package com.rentflow.module.building.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record AssignStaffRequest(
        @NotBlank(message = "Email quản lý không được để trống")
        @Email(message = "Email không đúng định dạng")
        String email,

        @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
        String fullName,

        @Pattern(regexp = "^$|^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại Việt Nam không hợp lệ")
        String phone,

        @Size(min = 8, max = 100, message = "Mật khẩu tạo mới phải có ít nhất 8 ký tự")
        String password,

        Map<String, Object> permissions
) {}
