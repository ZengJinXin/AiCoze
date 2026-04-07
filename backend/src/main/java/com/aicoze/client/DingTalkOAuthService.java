package com.aicoze.client;

import com.aicoze.config.DingTalkProperties;
import com.aicoze.service.AppSettingsService;
import com.aicoze.exception.DingTalkDeliveryException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

/**
 * 缓存企业内部应用 accessToken，供 OpenAPI（如机器人发群消息）使用。
 */
@Service
public class DingTalkOAuthService {

    private static final String TOKEN_URL = "https://api.dingtalk.com/v1.0/oauth2/accessToken";

    private final DingTalkProperties properties;
    private final AppSettingsService appSettingsService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private final Object lock = new Object();
    private volatile String cachedToken;
    private volatile long expireAtEpochMs;

    public DingTalkOAuthService(
            DingTalkProperties properties,
            AppSettingsService appSettingsService,
            RestTemplate restTemplate,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.appSettingsService = appSettingsService;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * @throws DingTalkDeliveryException 未配置 appKey/appSecret 或换取失败
     */
    public String requireAccessToken() {
        if (!hasEffectiveAppCredentials()) {
            throw new DingTalkDeliveryException(
                    "使用钉钉 robotCode 发消息需配置企业内部应用凭证：在「系统配置」保存 Client ID/Secret，或设置环境变量 DINGTALK_APP_KEY / DINGTALK_APP_SECRET（或 aicoze.dingtalk.app-key / app-secret）"
            );
        }
        long now = System.currentTimeMillis();
        if (cachedToken != null && now < expireAtEpochMs - 60_000L) {
            return cachedToken;
        }
        synchronized (lock) {
            if (cachedToken != null && now < expireAtEpochMs - 60_000L) {
                return cachedToken;
            }
            fetchNewToken();
            return cachedToken;
        }
    }

    /** 401 等场景下清除缓存，便于下次重试换票 */
    public void invalidate() {
        synchronized (lock) {
            cachedToken = null;
            expireAtEpochMs = 0L;
        }
    }

    private boolean hasEffectiveAppCredentials() {
        if (properties.hasAppCredentials()) {
            return true;
        }
        String k = appSettingsService.getDingtalkAppKeyForUse();
        String s = appSettingsService.getDingtalkAppSecretForUse();
        return k != null && s != null;
    }

    private String resolveAppKey() {
        if (properties.hasAppCredentials()) {
            return properties.getAppKey().trim();
        }
        String k = appSettingsService.getDingtalkAppKeyForUse();
        return k != null ? k : "";
    }

    private String resolveAppSecret() {
        if (properties.hasAppCredentials()) {
            return properties.getAppSecret().trim();
        }
        String s = appSettingsService.getDingtalkAppSecretForUse();
        return s != null ? s : "";
    }

    private void fetchNewToken() {
        try {
            String appKey = resolveAppKey();
            String appSecret = resolveAppSecret();
            if (appKey.isEmpty() || appSecret.isEmpty()) {
                throw new DingTalkDeliveryException("钉钉应用 Client ID 或 Secret 为空");
            }
            ObjectNode body = objectMapper.createObjectNode();
            body.put("appKey", appKey);
            body.put("appSecret", appSecret);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(body), headers);
            ResponseEntity<String> resp = restTemplate.exchange(TOKEN_URL, HttpMethod.POST, entity, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                throw new DingTalkDeliveryException("钉钉换取 accessToken HTTP " + resp.getStatusCodeValue());
            }
            JsonNode n = objectMapper.readTree(resp.getBody());
            if (!n.has("accessToken") || n.get("accessToken").asText().isEmpty()) {
                throw new DingTalkDeliveryException("钉钉换取 accessToken 响应异常: " + resp.getBody());
            }
            cachedToken = n.get("accessToken").asText();
            long expireSec = 7200L;
            if (n.has("expireIn")) {
                expireSec = n.get("expireIn").asLong(7200L);
            } else if (n.has("expiresIn")) {
                expireSec = n.get("expiresIn").asLong(7200L);
            } else if (n.has("expireTime")) {
                long expMs = n.get("expireTime").asLong(0L);
                if (expMs > System.currentTimeMillis()) {
                    expireSec = Math.max(60L, (expMs - System.currentTimeMillis()) / 1000L);
                }
            }
            expireAtEpochMs = System.currentTimeMillis() + expireSec * 1000L;
        } catch (HttpStatusCodeException e) {
            throw new DingTalkDeliveryException(
                    "钉钉换取 accessToken HTTP " + e.getRawStatusCode() + ": " + truncate(e.getResponseBodyAsString(), 400),
                    e
            );
        } catch (DingTalkDeliveryException e) {
            throw e;
        } catch (Exception e) {
            throw new DingTalkDeliveryException("钉钉换取 accessToken 失败: " + e.getMessage(), e);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
