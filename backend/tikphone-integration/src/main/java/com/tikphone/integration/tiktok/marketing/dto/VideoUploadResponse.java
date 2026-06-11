package com.tikphone.integration.tiktok.marketing.dto;

import lombok.Data;

/**
 * Response DTO returned after a successful TikTok video upload.
 */
@Data
public class VideoUploadResponse {

    /** TikTok video ID assigned by the platform */
    private String videoId;

    /** Video file size in bytes */
    private Long size;

    /** Video display name */
    private String videoName;
}
