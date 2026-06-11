package com.tikphone.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Business error codes
 */
@Getter
@AllArgsConstructor
public enum ErrorCode {

    // ====== Common ======
    SUCCESS(200, "success"),
    BAD_REQUEST(400, "Bad request"),
    UNAUTHORIZED(401, "Unauthorized"),
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Resource not found"),
    INTERNAL_ERROR(500, "Internal server error"),

    // ====== Auth ======
    AUTH_LOGIN_FAILED(1001, "Invalid username or password"),
    AUTH_TOKEN_EXPIRED(1002, "Token expired"),
    AUTH_TOKEN_INVALID(1003, "Invalid token"),
    AUTH_ACCOUNT_DISABLED(1004, "Account is disabled"),
    AUTH_PASSWORD_MISMATCH(1005, "Old password is incorrect"),

    // ====== Customer ======
    CUSTOMER_NOT_FOUND(2001, "Customer not found"),
    CUSTOMER_PHONE_EXISTS(2002, "Customer phone number already exists"),
    CUSTOMER_STATUS_INVALID(2003, "Invalid customer status transition"),
    CUSTOMER_ALREADY_ASSIGNED(2004, "Customer is already assigned"),
    CUSTOMER_NOT_IN_POOL(2005, "Customer is not in public pool"),

    // ====== Inventory ======
    STOCK_NOT_FOUND(3001, "Phone stock not found"),
    STOCK_ALREADY_SOLD(3002, "Phone is already sold"),
    STOCK_IMEI_EXISTS(3003, "IMEI already exists"),

    // ====== Order ======
    ORDER_NOT_FOUND(4001, "Order not found"),
    ORDER_CREATE_FAILED(4002, "Failed to create order"),

    // ====== Installment ======
    INSTALLMENT_NOT_FOUND(5001, "Installment contract not found"),
    INSTALLMENT_ALREADY_SETTLED(5002, "Installment already settled"),

    // ====== Validation ======
    VALIDATION_ERROR(6001, "Validation error"),
    DUPLICATE_REQUEST(6002, "Duplicate request");

    private final int code;
    private final String message;
}
