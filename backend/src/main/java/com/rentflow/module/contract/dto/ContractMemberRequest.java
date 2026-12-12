package com.rentflow.module.contract.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ContractMemberRequest(
        @NotBlank(message = "Họ và tên thành viên không được để trống")
        @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
        String fullName,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone,

        @Size(max = 20, message = "Số CCCD/CMND tối đa 20 ký tự")
        String identityNumber,

        LocalDate dateOfBirth,

        Boolean isPrimaryTenant,

        String idCardFrontKey,

        String idCardBackKey,

        @NotNull(message = "Ngày dọn vào không được để trống")
        LocalDate moveInDate,

        LocalDate moveOutDate,

        Boolean isActive
) {}
