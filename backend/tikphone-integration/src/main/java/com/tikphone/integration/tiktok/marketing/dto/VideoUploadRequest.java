package com.tikphone.integration.tiktok.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request DTO for uploading a video to TikTok Marketing API.
 */
@Data
public class VideoUploadRequest {

    /** TikTok auth config ID for token lookup */
    @NotNull(message = "authConfigId is required")
    private Long authConfigId;

    /** TikTok advertiser (ad account) ID */
    @NotNull(message = "advertiserId is required")
    private Long advertiserId;

    /** Video URL for URL-based upload */
    private String videoUrl;

    /** Local file path for file-based upload (optional) */
    private String filePath;

    /** Display name for the video */
    @NotBlank(message = "videoName is required")
    private String videoName;

    /** Optional: link to an existing TikTokVideoConfig record */
    private Long videoConfigId;
}
