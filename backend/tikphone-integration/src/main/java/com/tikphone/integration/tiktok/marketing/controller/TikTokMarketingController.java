package com.tikphone.integration.tiktok.marketing.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.integration.tiktok.marketing.dto.AdCreateRequest;
import com.tikphone.integration.tiktok.marketing.dto.AdCreateResponse;
import com.tikphone.integration.tiktok.marketing.dto.VideoUploadRequest;
import com.tikphone.integration.tiktok.marketing.dto.VideoUploadResponse;
import com.tikphone.integration.tiktok.marketing.service.TikTokMarketingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * TikTok Marketing API controller.
 * Handles video upload and ad creation via the TikTok Marketing API.
 */
@Tag(name = "TikTok Marketing API", description = "TikTok video upload and ad creation")
@RestController
@RequestMapping("/api/v1/tiktok/marketing")
@RequiredArgsConstructor
public class TikTokMarketingController extends BaseController {

    private final TikTokMarketingService marketingService;

    @Operation(summary = "Upload a video to TikTok Marketing API")
    @PostMapping("/upload-video")
    @PreAuthorize("hasAuthority('integration:tiktok:upload')")
    public R<VideoUploadResponse> uploadVideo(@RequestBody @Valid VideoUploadRequest request) {
        VideoUploadResponse response = marketingService.uploadVideo(request);
        return R.ok(response);
    }

    @Operation(summary = "Create a TikTok ad with video creative")
    @PostMapping("/create-ad")
    @PreAuthorize("hasAuthority('integration:tiktok:ad')")
    public R<AdCreateResponse> createAd(@RequestBody @Valid AdCreateRequest request) {
        AdCreateResponse response = marketingService.createAd(request);
        return R.ok(response);
    }
}
