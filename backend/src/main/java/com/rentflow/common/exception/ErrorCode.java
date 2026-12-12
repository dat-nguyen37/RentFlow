package com.rentflow.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Dữ liệu đầu vào không hợp lệ"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Yêu cầu không hợp lệ"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email/Số điện thoại hoặc mật khẩu không đúng"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token không hợp lệ hoặc đã bị thu hồi"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Tài khoản đã bị khóa hoặc tạm ngừng hoạt động"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Không tìm thấy dữ liệu yêu cầu"),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email đã được đăng ký trong hệ thống"),
    PHONE_ALREADY_EXISTS(HttpStatus.CONFLICT, "PHONE_ALREADY_EXISTS", "Số điện thoại đã được đăng ký trong hệ thống"),
    BUILDING_CODE_ALREADY_EXISTS(HttpStatus.CONFLICT, "BUILDING_CODE_ALREADY_EXISTS", "Mã khu trọ đã tồn tại"),
    ROOM_NUMBER_ALREADY_EXISTS(HttpStatus.CONFLICT, "ROOM_NUMBER_ALREADY_EXISTS", "Số phòng đã tồn tại trong khu trọ này"),
    STAFF_ALREADY_ASSIGNED(HttpStatus.CONFLICT, "STAFF_ALREADY_ASSIGNED", "Nhân sự này đã được phân công quản lý khu trọ"),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Định dạng tệp không được hỗ trợ"),
    INVALID_TIER_RULES(HttpStatus.BAD_REQUEST, "INVALID_TIER_RULES", "Cấu hình bậc thang đơn giá không hợp lệ"),
    ROOM_NOT_AVAILABLE(HttpStatus.CONFLICT, "ROOM_NOT_AVAILABLE", "Phòng hiện không còn trống để đặt giữ chỗ"),
    BOOKING_INVALID_STATE(HttpStatus.BAD_REQUEST, "BOOKING_INVALID_STATE", "Trạng thái yêu cầu đặt phòng không hợp lệ"),
    CONTRACT_INVALID_STATE(HttpStatus.BAD_REQUEST, "CONTRACT_INVALID_STATE", "Trạng thái hợp đồng không hợp lệ cho thao tác này"),
    CONCURRENCY_CONFLICT(HttpStatus.CONFLICT, "CONCURRENCY_CONFLICT", "Dữ liệu đã được cập nhật bởi thao tác khác, vui lòng tải lại"),
    STORAGE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR", "Lỗi thao tác với hệ thống lưu trữ tệp"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau");

    private final HttpStatus status;
    private final String code;
    private final String defaultMessage;
}
