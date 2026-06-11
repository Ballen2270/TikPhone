package com.tikphone.integration.tiktok.auth.controller;

import cn.hutool.core.util.StrUtil;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.integration.tiktok.auth.entity.TikTokAdAccount;
import com.tikphone.integration.tiktok.auth.entity.TikTokAuthConfig;
import com.tikphone.integration.tiktok.auth.service.TikTokAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TikTok OAuth authorization and config management controller.
 *
 * The callback endpoint is public (TikTok calls it directly).
 * All other endpoints require authentication and appropriate permissions.
 */
@Tag(name = "TikTok Auth Management", description = "TikTok OAuth authorization, config CRUD, token refresh")
@RestController
@RequiredArgsConstructor
public class TikTokAuthController {

    private final TikTokAuthService authService;

    // ==================== Public Endpoints ====================

    /**
     * OAuth callback endpoint - called by TikTok after user authorizes.
     * This is a public endpoint, no authentication required.
     */
    @Operation(summary = "TikTok OAuth callback (public)")
    @GetMapping("/api/v1/tiktok/auth/callback")
    public R<TikTokAuthConfig> callback(@RequestParam String code, @RequestParam String state) {
        TikTokAuthConfig config = authService.handleCallback(code, state);
        return R.ok(maskSensitiveFields(config));
    }

    // ==================== Protected Endpoints ====================

    /**
     * Protected controller inner class for authenticated endpoints.
     * Extends BaseController to access getCurrentUserId() / getCurrentOrgId().
     */
    @Tag(name = "TikTok Auth Management", description = "TikTok OAuth authorization, config CRUD, token refresh")
    @RestController
    @RequestMapping("/api/v1/tiktok/auth")
    @RequiredArgsConstructor
    public static class Protected extends BaseController {

        private final TikTokAuthService authService;

        @Operation(summary = "Generate TikTok OAuth authorization URL")
        @GetMapping("/url")
        @PreAuthorize("hasAuthority('integration:tiktok:auth')")
        public R<Map<String, String>> generateAuthUrl(@RequestParam Long configId) {
            String url = authService.generateAuthUrl(configId);
            Map<String, String> result = new HashMap<>();
            result.put("authUrl", url);
            return R.ok(result);
        }

        @Operation(summary = "List all TikTok auth configs")
        @GetMapping("/configs")
        @PreAuthorize("hasAuthority('integration:tiktok:view')")
        public R<List<TikTokAuthConfig>> listConfigs() {
            List<TikTokAuthConfig> configs = authService.findAll();
            configs.forEach(TikTokAuthController::maskSensitiveFields);
            return R.ok(configs);
        }

        @Operation(summary = "Create a new TikTok auth config")
        @PostMapping("/configs")
        @PreAuthorize("hasAuthority('integration:tiktok:auth')")
        public R<TikTokAuthConfig> createConfig(@RequestBody TikTokAuthConfig config) {
            if (config.getOrgId() == null) {
                config.setOrgId(getCurrentOrgId());
            }
            TikTokAuthConfig created = authService.create(config);
            return R.ok(maskSensitiveFields(created));
        }

        @Operation(summary = "Update a TikTok auth config")
        @PutMapping("/configs/{id}")
        @PreAuthorize("hasAuthority('integration:tiktok:auth')")
        public R<TikTokAuthConfig> updateConfig(@PathVariable Long id, @RequestBody TikTokAuthConfig config) {
            TikTokAuthConfig updated = authService.update(id, config);
            return R.ok(maskSensitiveFields(updated));
        }

        @Operation(summary = "Delete a TikTok auth config (logical)")
        @DeleteMapping("/configs/{id}")
        @PreAuthorize("hasAuthority('integration:tiktok:auth')")
        public R<Void> deleteConfig(@PathVariable Long id) {
            authService.delete(id);
            return R.ok();
        }

        @Operation(summary = "Manually refresh TikTok access token")
        @PostMapping("/refresh/{id}")
        @PreAuthorize("hasAuthority('integration:tiktok:auth')")
        public R<Map<String, String>> manualRefresh(@PathVariable Long id) {
            String newToken = authService.manualRefresh(id);
            Map<String, String> result = new HashMap<>();
            result.put("accessToken", maskToken(newToken));
            return R.ok(result);
        }

        @Operation(summary = "Get ad accounts for a TikTok auth config")
        @GetMapping("/accounts/{configId}")
        @PreAuthorize("hasAuthority('integration:tiktok:view')")
        public R<List<TikTokAdAccount>> getAdAccounts(@PathVariable Long configId) {
            List<TikTokAdAccount> accounts = authService.getAdAccounts(configId);
            return R.ok(accounts);
        }
    }

    // ==================== Masking Helpers ====================

    /**
     * Mask sensitive fields in an auth config for API responses.
     */
    private static TikTokAuthConfig maskSensitiveFields(TikTokAuthConfig config) {
        if (config == null) {
            return null;
        }
        config.setAppSecret(maskToken(config.getAppSecret()));
        config.setAccessToken(maskToken(config.getAccessToken()));
        config.setRefreshToken(maskToken(config.getRefreshToken()));
        return config;
    }

    /**
     * Mask a sensitive string, showing only the first 4 and last 4 characters.
     */
    private static String maskToken(String token) {
        if (StrUtil.isBlank(token) || token.length() <= 12) {
            return "****";
        }
        return token.substring(0, 4) + "****" + token.substring(token.length() - 4);
    }
}
