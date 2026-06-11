package com.tikphone.integration.tiktok.marketing.service;

import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.client.TikTokApiClient;
import com.tikphone.integration.tiktok.marketing.dto.AdCreateRequest;
import com.tikphone.integration.tiktok.marketing.dto.AdCreateResponse;
import com.tikphone.integration.tiktok.marketing.dto.VideoUploadRequest;
import com.tikphone.integration.tiktok.marketing.dto.VideoUploadResponse;
import com.tikphone.integration.tiktok.video.entity.TikTokVideoConfig;
import com.tikphone.integration.tiktok.video.service.TikTokVideoConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TikTok Marketing API service.
 * Handles video upload and ad creation workflows.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TikTokMarketingService {

    private final TikTokApiClient apiClient;
    private final TikTokVideoConfigService videoConfigService;
    private final TikTokApiProperties properties;

    /**
     * Upload a video to TikTok Marketing API by URL.
     *
     * <p>Steps:
     * 1. Build request body with advertiser ID, upload type, video URL, and name.
     * 2. Call TikTok API to upload the video.
     * 3. Parse response into VideoUploadResponse.
     * 4. If a videoConfigId is provided, update the existing TikTokVideoConfig with the TikTok video ID.
     *
     * @param request upload parameters
     * @return video upload result including TikTok video ID
     */
    public VideoUploadResponse uploadVideo(VideoUploadRequest request) {
        try {
            // Build request body
            Map<String, Object> body = new HashMap<>();
            body.put("advertiser_id", request.getAdvertiserId());
            body.put("upload_type", "UPLOAD_BY_URL");
            body.put("video_url", request.getVideoUrl());
            body.put("video_name", request.getVideoName());

            // Call TikTok API
            @SuppressWarnings("unchecked")
            Map<String, Object> data = apiClient.post(
                    "/file/video/ad/upload/",
                    request.getAuthConfigId(),
                    body,
                    Map.class
            );

            // Parse response
            VideoUploadResponse response = new VideoUploadResponse();
            if (data != null) {
                response.setVideoId(String.valueOf(data.get("video_id")));
                Object sizeObj = data.get("size");
                response.setSize(sizeObj != null ? Long.valueOf(String.valueOf(sizeObj)) : null);
            }
            response.setVideoName(request.getVideoName());

            // Update existing video config if provided
            if (request.getVideoConfigId() != null) {
                updateVideoConfigWithTikTokId(request.getVideoConfigId(), response.getVideoId());
            }

            log.info("Video uploaded successfully: videoId={}, videoName={}",
                    response.getVideoId(), response.getVideoName());
            return response;

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to upload video to TikTok: {}", e.getMessage(), e);
            throw new BizException(ErrorCode.TIKTOK_VIDEO_UPLOAD_FAILED);
        }
    }

    /**
     * Create a TikTok ad with a video creative and a landing page short link.
     *
     * <p>Steps:
     * 1. Get or create a TikTokVideoConfig (by ID or auto-create with UUID short code).
     * 2. Build the landing page URL from the server's configured domain + /t/ + videoCode.
     * 3. Build the ad creation request body with creative details.
     * 4. Call TikTok API to create the ad.
     * 5. Update the video config with the ad ID and landing page URL.
     * 6. Return the created ad IDs and landing page URL.
     *
     * @param request ad creation parameters
     * @return created ad IDs and the landing page short link URL
     */
    @Transactional
    public AdCreateResponse createAd(AdCreateRequest request) {
        try {
            // 1. Get or create video config
            TikTokVideoConfig config = getOrCreateVideoConfig(request);

            // 2. Build landing page URL using the server's own domain
            String landingPageUrl = buildLandingPageUrl(config.getVideoCode());

            // 3. Build ad creation body
            Map<String, Object> creative = new HashMap<>();
            creative.put("video_id", request.getVideoId());
            creative.put("call_to_action", request.getCallToAction());
            creative.put("landing_page_url", landingPageUrl);
            creative.put("display_name", request.getDisplayName());
            creative.put("ad_text", request.getAdText());
            creative.put("ad_format", "SINGLE_VIDEO");

            List<Map<String, Object>> creatives = new ArrayList<>();
            creatives.add(creative);

            Map<String, Object> body = new HashMap<>();
            body.put("advertiser_id", request.getAdvertiserId());
            body.put("creatives", creatives);

            // 4. Call TikTok API
            @SuppressWarnings("unchecked")
            Map<String, Object> data = apiClient.post(
                    "/ad/create/",
                    request.getAuthConfigId(),
                    body,
                    Map.class
            );

            // 5. Parse response and update video config
            List<String> adIds = new ArrayList<>();
            String firstAdId = null;

            if (data != null) {
                Object adIdsObj = data.get("ad_ids");
                if (adIdsObj instanceof List) {
                    for (Object id : (List<?>) adIdsObj) {
                        adIds.add(String.valueOf(id));
                    }
                }
                if (adIds.isEmpty() && data.get("ad_id") != null) {
                    firstAdId = String.valueOf(data.get("ad_id"));
                    adIds.add(firstAdId);
                }
                if (!adIds.isEmpty()) {
                    firstAdId = adIds.get(0);
                }
            }

            // Update video config with ad info
            if (firstAdId != null) {
                config.setAdId(firstAdId);
                config.setLandingPageUrl(landingPageUrl);
                config.setTiktokVideoId(request.getVideoId());
                videoConfigService.update(config.getId(), config);
            }

            // 6. Build response
            AdCreateResponse response = new AdCreateResponse();
            response.setAdIds(adIds);
            response.setLandingPageUrl(landingPageUrl);

            log.info("Ad created successfully: adIds={}, landingPageUrl={}", adIds, landingPageUrl);
            return response;

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to create TikTok ad: {}", e.getMessage(), e);
            throw new BizException(ErrorCode.TIKTOK_AD_CREATE_FAILED);
        }
    }

    // ========================================================================
    // Internal helpers
    // ========================================================================

    /**
     * Get an existing TikTokVideoConfig by ID, or auto-create a new one.
     */
    private TikTokVideoConfig getOrCreateVideoConfig(AdCreateRequest request) {
        if (request.getVideoConfigId() != null) {
            // Use existing config - fetch via service and verify it exists
            TikTokVideoConfig config = videoConfigService.getById(request.getVideoConfigId());
            if (config == null || config.getIsDeleted() == 1) {
                throw new BizException(ErrorCode.TIKTOK_VIDEO_CONFIG_NOT_FOUND);
            }
            return config;
        }

        // Auto-create a new video config with a UUID short code
        TikTokVideoConfig config = new TikTokVideoConfig();
        config.setVideoTitle(request.getVideoName() != null ? request.getVideoName() : "Ad video");
        config.setTiktokVideoId(request.getVideoId());
        config.setAuthConfigId(request.getAuthConfigId());
        config.setAdAccountId(request.getAdvertiserId());
        config.setStatus(1);
        config.setOrgId(0L);
        return videoConfigService.create(config);
    }

    /**
     * Build the full landing page URL using the server's configured domain.
     */
    private String buildLandingPageUrl(String videoCode) {
        String serverUrl = properties.getServerUrl();
        if (serverUrl.endsWith("/")) {
            serverUrl = serverUrl.substring(0, serverUrl.length() - 1);
        }
        return serverUrl + "/t/" + videoCode;
    }

    /**
     * Update an existing TikTokVideoConfig with the TikTok video ID from upload.
     */
    private void updateVideoConfigWithTikTokId(Long videoConfigId, String tiktokVideoId) {
        try {
            TikTokVideoConfig config = videoConfigService.getById(videoConfigId);
            if (config != null && config.getIsDeleted() == 0) {
                config.setTiktokVideoId(tiktokVideoId);
                videoConfigService.update(videoConfigId, config);
                log.info("Updated video config [{}] with TikTok video ID [{}]", videoConfigId, tiktokVideoId);
            }
        } catch (Exception e) {
            log.warn("Failed to update video config [{}] with TikTok video ID: {}",
                    videoConfigId, e.getMessage());
            // Non-critical: video upload succeeded, config update is best-effort
        }
    }
}
