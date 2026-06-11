package com.tikphone.integration.tiktok.video.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.integration.tiktok.video.entity.TikTokVideoConfig;
import com.tikphone.integration.tiktok.video.service.TikTokVideoConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * TikTok video config management controller.
 */
@Tag(name = "TikTok Video Config", description = "Manage TikTok video promotion short link configs")
@RestController
@RequestMapping("/api/v1/tiktok/videos")
@RequiredArgsConstructor
public class TikTokVideoConfigController extends BaseController {

    private final TikTokVideoConfigService videoConfigService;

    @Operation(summary = "List video configs for current org")
    @GetMapping
    @PreAuthorize("hasAuthority('integration:tiktok:video')")
    public R<List<TikTokVideoConfig>> list() {
        return R.ok(videoConfigService.listByOrg(getCurrentOrgId()));
    }

    @Operation(summary = "Create a video config")
    @PostMapping
    @PreAuthorize("hasAuthority('integration:tiktok:video')")
    public R<TikTokVideoConfig> create(@RequestBody TikTokVideoConfig config) {
        if (config.getOrgId() == null) {
            config.setOrgId(getCurrentOrgId());
        }
        return R.ok(videoConfigService.create(config));
    }

    @Operation(summary = "Update a video config")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('integration:tiktok:video')")
    public R<TikTokVideoConfig> update(@PathVariable Long id, @RequestBody TikTokVideoConfig config) {
        return R.ok(videoConfigService.update(id, config));
    }

    @Operation(summary = "Delete a video config")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('integration:tiktok:video')")
    public R<Void> delete(@PathVariable Long id) {
        videoConfigService.delete(id);
        return R.ok();
    }

    @Operation(summary = "Toggle video config status")
    @PutMapping("/{id}/toggle")
    @PreAuthorize("hasAuthority('integration:tiktok:video')")
    public R<TikTokVideoConfig> toggleStatus(@PathVariable Long id) {
        return R.ok(videoConfigService.toggleStatus(id));
    }
}
