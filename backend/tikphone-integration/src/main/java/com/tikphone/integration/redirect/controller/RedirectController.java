package com.tikphone.integration.redirect.controller;

import com.tikphone.integration.redirect.service.RedirectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * Public short link redirect endpoint.
 * <p>
 * This controller does NOT extend BaseController and does NOT require authentication.
 * It is accessed by end users clicking TikTok short links.
 */
@RestController
@Tag(name = "Short Link Redirect", description = "Public redirect endpoint")
@RequiredArgsConstructor
public class RedirectController {

    private final RedirectService redirectService;

    @GetMapping("/t/{videoCode}")
    @Operation(summary = "Redirect short link to WhatsApp")
    public ResponseEntity<Void> redirect(
            @PathVariable String videoCode,
            HttpServletRequest request,
            @RequestParam(required = false) String ttclid,
            @RequestHeader(value = "Referer", required = false) String referrer,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {

        String ip = getClientIp(request);
        String whatsappUrl = redirectService.processClick(videoCode, ip, userAgent, ttclid, referrer);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(whatsappUrl))
                .build();
    }

    /**
     * Extract the real client IP from proxy headers or fall back to remote address.
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            // X-Forwarded-For may contain multiple IPs; take the first one
            int commaIndex = ip.indexOf(',');
            if (commaIndex > 0) {
                ip = ip.substring(0, commaIndex).trim();
            }
            return ip;
        }

        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }

        return request.getRemoteAddr();
    }
}
