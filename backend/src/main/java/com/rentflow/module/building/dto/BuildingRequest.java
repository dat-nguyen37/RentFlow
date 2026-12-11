package com.rentflow.module.building.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BuildingRequest(
        @NotBlank(message = "Tên khu trọ không được để trống")
        @Size(max = 200, message = "Tên khu trọ tối đa 200 ký tự")
        String name,

        @NotBlank(message = "Mã khu trọ không được để trống")
        @Size(max = 50, message = "Mã khu trọ tối đa 50 ký tự")
        String code,

        @NotBlank(message = "Địa chỉ không được để trống")
        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
        String address,

        @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
        String ward,

        @NotBlank(message = "Quận/Huyện không được để trống")
        @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
        String district,

        @NotBlank(message = "Tỉnh/Thành phố không được để trống")
        @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
        String city,

        @NotNull(message = "Số tầng không được để trống")
        @Min(value = 1, message = "Số tầng phải tối thiểu là 1")
        @Max(value = 100, message = "Số tầng tối đa là 100")
        Integer totalFloors,

        String description,

        @Size(max = 20, message = "Mã ngân hàng tối đa 20 ký tự")
        String bankCode,

        @Size(max = 50, message = "Số tài khoản tối đa 50 ký tự")
        String bankAccountNumber,

        @Size(max = 150, message = "Tên chủ tài khoản tối đa 150 ký tự")
        String bankAccountName,

        @NotNull(message = "Ngày chốt hóa đơn không được để trống")
        @Min(value = 1, message = "Ngày chốt hóa đơn từ 1 đến 28")
        @Max(value = 28, message = "Ngày chốt hóa đơn từ 1 đến 28")
        Integer billingDay,

        @NotNull(message = "Số ngày hạn thanh toán không được để trống")
        @Min(value = 1, message = "Hạn thanh toán từ 1 đến 30 ngày")
        @Max(value = 30, message = "Hạn thanh toán từ 1 đến 30 ngày")
        Integer paymentDueDays
) {}
