package com.rentflow.module.building.dto;

import com.rentflow.module.building.domain.RoomStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record RoomRequest(
        @NotBlank(message = "Số phòng không được để trống")
        @Size(max = 50, message = "Số phòng tối đa 50 ký tự")
        String roomNumber,

        @NotNull(message = "Tầng không được để trống")
        @Min(value = 0, message = "Tầng không hợp lệ")
        Integer floor,

        @NotNull(message = "Diện tích không được để trống")
        @DecimalMin(value = "1.0", message = "Diện tích phải lớn hơn 0 m²")
        BigDecimal areaSqm,

        @NotNull(message = "Giá thuê cơ bản không được để trống")
        @DecimalMin(value = "0", message = "Giá thuê không được âm")
        BigDecimal baseRent,

        @NotNull(message = "Tiền cọc mặc định không được để trống")
        @DecimalMin(value = "0", message = "Tiền cọc không được âm")
        BigDecimal defaultDeposit,

        @NotNull(message = "Số người tối đa không được để trống")
        @Min(value = 1, message = "Số người tối đa ít nhất là 1")
        Integer maxOccupants,

        RoomStatus status,

        Boolean isListed,

        @Size(max = 255, message = "Tiêu đề đăng tin tối đa 255 ký tự")
        String listingTitle,

        String description,

        List<String> amenities
) {}
