package com.rentflow.module.marketplace.dto;

import com.rentflow.module.marketplace.domain.BookingType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CreateBookingRequest(
        @NotNull(message = "Loại yêu cầu (VIEWING hoặc HOLD_DEPOSIT) không được để trống")
        BookingType bookingType,

        @NotBlank(message = "Họ và tên khách không được để trống")
        @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
        String guestName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại Việt Nam không hợp lệ")
        String guestPhone,

        @Email(message = "Email không đúng định dạng")
        @Size(max = 255, message = "Email tối đa 255 ký tự")
        String guestEmail,

        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
        String guestNote,

        OffsetDateTime viewingScheduledAt,

        @DecimalMin(value = "0", message = "Số tiền cọc giữ chỗ không được âm")
        BigDecimal holdDepositAmount,

        @Min(value = 1, message = "Thời gian giữ chỗ tối thiểu 1 giờ")
        @Max(value = 72, message = "Thời gian giữ chỗ tối đa 72 giờ")
        Integer holdHours
) {}
