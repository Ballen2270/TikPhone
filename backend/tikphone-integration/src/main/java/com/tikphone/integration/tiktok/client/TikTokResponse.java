package com.tikphone.integration.tiktok.client;

import lombok.Data;

/**
 * Generic response wrapper for TikTok Business API calls.
 * TikTok API returns: { "code": 0, "message": "OK", "data": {...}, "request_id": "..." }
 *
 * @param <T> type of the data payload
 */
@Data
public class TikTokResponse<T> {

    /** TikTok API error code. 0 means success. */
    private int code;

    /** Human-readable message */
    private String message;

    /** Response payload */
    private T data;

    /** Request tracking info */
    private RequestInfo request_id;

    /**
     * @return true if the TikTok API call succeeded (code == 0)
     */
    public boolean isSuccess() {
        return code == 0;
    }

    /**
     * TikTok API request tracking information
     */
    @Data
    public static class RequestInfo {
        private String request_id;
    }
}
