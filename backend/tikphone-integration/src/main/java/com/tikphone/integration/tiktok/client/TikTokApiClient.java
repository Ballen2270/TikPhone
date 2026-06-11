package com.tikphone.integration.tiktok.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.token.TikTokTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.util.Map;

/**
 * Pure HTTP client for TikTok Business API calls.
 *
 * Features:
 * - Auto token injection via TikTokTokenProvider
 * - 401 handling: automatic token refresh and single retry
 * - 429 rate limit handling: exponential backoff retry (max 3 attempts, 1s/2s/4s)
 * - Generic GET/POST methods with typed response parsing
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TikTokApiClient {

    private final WebClient tikTokWebClient;
    private final TikTokTokenProvider tokenProvider;
    private final TikTokApiProperties properties;
    private final ObjectMapper objectMapper;

    private static final int MAX_RETRIES = 3;
    private static final int[] BACKOFF_SECONDS = {1, 2, 4};

    /**
     * Perform a GET request to the TikTok API.
     *
     * @param path         API path (appended to baseUrl)
     * @param authConfigId auth config ID for token lookup
     * @param responseType expected response data type
     * @param params       query parameters (nullable)
     * @param <T>          response data type
     * @return parsed response data
     */
    public <T> T get(String path, Long authConfigId, Class<T> responseType, Map<String, String> params) {
        return executeWithRetry(() -> doGet(path, authConfigId, responseType, params), authConfigId);
    }

    /**
     * Perform a POST request to the TikTok API.
     *
     * @param path         API path (appended to baseUrl)
     * @param authConfigId auth config ID for token lookup
     * @param body         request body
     * @param responseType expected response data type
     * @param <T>          response data type
     * @return parsed response data
     */
    public <T> T post(String path, Long authConfigId, Object body, Class<T> responseType) {
        return executeWithRetry(() -> doPost(path, authConfigId, body, responseType), authConfigId);
    }

    /**
     * Execute an API call with retry logic for 401 and 429 responses.
     */
    private <T> T executeWithRetry(ApiCallSupplier<T> action, Long authConfigId) {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                return action.get();
            } catch (TikTokApiException e) {
                int httpStatus = e.getHttpStatus();

                // Handle 401 Unauthorized: refresh token and retry once
                if (httpStatus == 401 && attempt == 1) {
                    log.info("Received 401 from TikTok API, refreshing token for configId={}", authConfigId);
                    try {
                        tokenProvider.onTokenExpired(authConfigId);
                        continue;
                    } catch (Exception refreshEx) {
                        log.error("Token refresh failed for configId={}: {}", authConfigId, refreshEx.getMessage());
                        throw new BizException(ErrorCode.TIKTOK_TOKEN_REFRESH_FAILED);
                    }
                }

                // Handle 429 Rate Limited: exponential backoff
                if (httpStatus == 429 && attempt <= MAX_RETRIES) {
                    int waitSeconds = BACKOFF_SECONDS[Math.min(attempt - 1, BACKOFF_SECONDS.length - 1)];
                    log.warn("Rate limited by TikTok API (attempt {}/{}), retrying in {}s",
                            attempt, MAX_RETRIES, waitSeconds);
                    try {
                        Thread.sleep(waitSeconds * 1000L);
                        continue;
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw e;
                    }
                }

                // Non-retryable or exhausted retries
                throw e;
            }
        }
    }

    @FunctionalInterface
    private interface ApiCallSupplier<T> {
        T get() throws TikTokApiException;
    }

    /**
     * Execute GET request.
     */
    private <T> T doGet(String path, Long authConfigId, Class<T> responseType, Map<String, String> params) {
        String token = tokenProvider.getAccessToken(authConfigId);
        String fullUrl = buildFullUrl(properties.getBaseUrl() + path, params);

        String responseBody;
        try {
            responseBody = tikTokWebClient.get()
                    .uri(URI.create(fullUrl))
                    .header("Access-Token", token)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (WebClientResponseException e) {
            throw mapHttpException(e);
        }

        return parseResponse(responseBody, responseType);
    }

    /**
     * Execute POST request.
     */
    private <T> T doPost(String path, Long authConfigId, Object body, Class<T> responseType) {
        String token = tokenProvider.getAccessToken(authConfigId);
        String fullUrl = properties.getBaseUrl() + path;

        String responseBody;
        try {
            responseBody = tikTokWebClient.post()
                    .uri(URI.create(fullUrl))
                    .header("Access-Token", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (WebClientResponseException e) {
            throw mapHttpException(e);
        }

        return parseResponse(responseBody, responseType);
    }

    /**
     * Map WebClient HTTP exceptions to TikTokApiException for retry logic.
     */
    private TikTokApiException mapHttpException(WebClientResponseException e) {
        int statusCode = e.getStatusCode().value();
        if (statusCode == 401) {
            return new TikTokApiException(0, 401, "Unauthorized");
        }
        if (statusCode == 429) {
            return new TikTokApiException(0, 429, "Rate limited");
        }
        return new TikTokApiException(0, statusCode, e.getResponseBodyAsString());
    }

    /**
     * Build full URL with query parameters appended.
     */
    private String buildFullUrl(String baseUrl, Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return baseUrl;
        }
        StringBuilder sb = new StringBuilder(baseUrl);
        boolean first = !baseUrl.contains("?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            sb.append(first ? "?" : "&");
            sb.append(entry.getKey()).append("=").append(entry.getValue());
            first = false;
        }
        return sb.toString();
    }

    /**
     * Parse TikTok API response and extract data field.
     */
    private <T> T parseResponse(String responseBody, Class<T> responseType) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            int code = root.path("code").asInt(-1);

            if (code != 0) {
                String message = root.path("message").asText("Unknown TikTok API error");
                throw new TikTokApiException(code, 200, message);
            }

            JsonNode dataNode = root.path("data");
            if (dataNode.isMissingNode() || dataNode.isNull()) {
                return null;
            }

            return objectMapper.treeToValue(dataNode, responseType);
        } catch (TikTokApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse TikTok API response: {}", e.getMessage(), e);
            throw new TikTokApiException("Failed to parse API response: " + e.getMessage());
        }
    }
}
