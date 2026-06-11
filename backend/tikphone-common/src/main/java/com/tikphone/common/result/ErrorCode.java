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
    DUPLICATE_REQUEST(6002, "Duplicate request"),

    // ====== Integration - TikTok ======
    TIKTOK_AUTH_CONFIG_NOT_FOUND(7001, "TikTok授权配置不存在"),
    TIKTOK_AUTH_NOT_AUTHORIZED(7002, "TikTok尚未授权或授权已过期"),
    TIKTOK_AUTH_CALLBACK_FAILED(7003, "TikTok授权回调失败"),
    TIKTOK_TOKEN_REFRESH_FAILED(7004, "TikTok Token刷新失败"),
    TIKTOK_API_CALL_FAILED(7005, "TikTok API调用失败"),
    TIKTOK_VIDEO_UPLOAD_FAILED(7006, "TikTok视频上传失败"),
    TIKTOK_AD_CREATE_FAILED(7007, "TikTok广告创建失败"),
    TIKTOK_VIDEO_CONFIG_NOT_FOUND(7008, "视频配置不存在"),
    TIKTOK_VIDEO_CODE_EXISTS(7009, "视频标识码已存在"),
    TIKTOK_STATE_INVALID(7010, "OAuth state验证失败"),
    TIKTOK_STATE_EXPIRED(7011, "OAuth state已过期"),
    TIKTOK_RATE_LIMITED(7012, "TikTok API请求频率超限"),

    // ====== Integration - WhatsApp ======
    WHATSAPP_LINK_NOT_FOUND(7101, "WhatsApp链接不存在"),
    WHATSAPP_NO_AVAILABLE_LINK(7102, "没有可用的WhatsApp客服链接"),
    WHATSAPP_LINK_URL_EXISTS(7103, "WhatsApp链接URL已存在"),

    // ====== Integration - Redirect ======
    REDIRECT_VIDEO_NOT_FOUND(7201, "短链对应的视频不存在或已停用"),
    REDIRECT_VIDEO_CODE_INVALID(7202, "无效的视频标识码");

    private final int code;
    private final String message;
}
