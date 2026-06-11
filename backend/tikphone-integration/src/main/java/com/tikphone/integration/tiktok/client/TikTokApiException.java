package com.tikphone.integration.tiktok.client;

import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import lombok.Getter;

/**
 * Exception thrown when a TikTok API call fails.
 * Extends BizException so it is automatically handled by the global exception handler.
 */
@Getter
public class TikTokApiException extends BizException {

    /** TikTok-specific error code returned by the API */
    private final int tiktokErrorCode;

    /** HTTP status code from the TikTok API response */
    private final int httpStatus;

    /**
     * Construct with TikTok API error details.
     *
     * @param tiktokErrorCode the error code from TikTok API
     * @param httpStatus      the HTTP status code
     * @param message         descriptive error message
     */
    public TikTokApiException(int tiktokErrorCode, int httpStatus, String message) {
        super(ErrorCode.TIKTOK_API_CALL_FAILED.getCode(),
                ErrorCode.TIKTOK_API_CALL_FAILED.getMessage() + ": " + message);
        this.tiktokErrorCode = tiktokErrorCode;
        this.httpStatus = httpStatus;
    }

    /**
     * Construct with only a message (uses default TIKTOK_API_CALL_FAILED error code).
     *
     * @param message descriptive error message
     */
    public TikTokApiException(String message) {
        super(ErrorCode.TIKTOK_API_CALL_FAILED.getCode(),
                ErrorCode.TIKTOK_API_CALL_FAILED.getMessage() + ": " + message);
        this.tiktokErrorCode = -1;
        this.httpStatus = -1;
    }
}
