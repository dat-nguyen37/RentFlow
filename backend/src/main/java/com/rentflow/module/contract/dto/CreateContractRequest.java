package com.rentflow.module.contract.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateContractRequest(
        @NotNull(message = "Phòng trọ không được để trống")
        UUID roomId,

        UUID bookingId,

        @NotBlank(message = "Họ và tên khách thuê không được để trống")
        @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
        String tenantFullName,

        @NotBlank(message = "Số điện thoại khách thuê không được để trống")
        @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại Việt Nam không hợp lệ")
        String tenantPhone,

        @NotBlank(message = "Email khách thuê không được để trống")
        @Email(message = "Email không đúng định dạng")
        String tenantEmail,

        @Size(max = 20, message = "Số CCCD/CMND tối đa 20 ký tự")
        String tenantIdentityNumber,

        @Size(min = 6, max = 100, message = "Mật khẩu tài khoản khách thuê tối thiểu 6 ký tự")
        String tenantInitialPassword,

        @NotNull(message = "Ngày bắt đầu hợp đồng không được để trống")
        LocalDate startDate,

        @NotNull(message = "Ngày kết thúc hợp đồng không được để trống")
        LocalDate endDate,

        @NotNull(message = "Giá thuê hàng tháng không được để trống")
        @DecimalMin(value = "0", message = "Giá thuê không được âm")
        BigDecimal monthlyRent,

        @NotNull(message = "Tiền cọc hợp đồng không được để trống")
        @DecimalMin(value = "0", message = "Tiền cọc không được âm")
        BigDecimal depositAmount,

        @NotNull(message = "Ngày đóng tiền hàng tháng không được để trống")
        @Min(value = 1, message = "Ngày đóng tiền từ 1 đến 28")
        @Max(value = 28, message = "Ngày đóng tiền từ 1 đến 28")
        Integer paymentDay,

        String termsNotes
) {}
