package com.aicoze.client;

import com.aicoze.config.RetryProperties;
import com.aicoze.exception.FeishuDeliveryException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

/**
 * 飞书自定义机器人 Webhook（文本），文档：https://open.feishu.cn/document/client-docs/bot-v3/add-custom-bot
 * US-OBS-03：5xx/429 可配置重试。
 */
@Component
public class FeishuWebhookClient {

    private static final int MAX_TEXT = 18000;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RetryProperties retryProperties;

    public FeishuWebhookClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            RetryProperties retryProperties
    ) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.retryProperties = retryProperties;
    }

    public void sendText(String webhookUrl, String text) {
        if (webhookUrl == null || webhookUrl.trim().isEmpty()) {
            throw new FeishuDeliveryException("飞书 Webhook 为空");
        }
        String body = buildBody(truncate(text, MAX_TEXT));
        int max = retryProperties.getFeishuMaxAttempts();
        long backoff = retryProperties.getFeishuBackoffMs();
        FeishuDeliveryException last = null;
        for (int attempt = 0; attempt < max; attempt++) {
            try {
                sendOnce(webhookUrl.trim(), body);
                return;
            } catch (FeishuDeliveryException e) {
                last = e;
                if (!isRetriable(e) || attempt == max - 1) {
                    throw e;
                }
                sleepQuiet(backoff * (attempt + 1));
            }
        }
        if (last != null) {
            throw last;
        }
    }

    private void sendOnce(String webhookUrl, String jsonBody) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(jsonBody, headers);
        try {
            ResponseEntity<String> resp = restTemplate.exchange(
                    webhookUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );
            if (!resp.getStatusCode().is2xxSuccessful()) {
                throw new FeishuDeliveryException("飞书 HTTP " + resp.getStatusCodeValue());
            }
        } catch (HttpStatusCodeException e) {
            throw new FeishuDeliveryException(
                    "飞书 HTTP " + e.getRawStatusCode() + ": " + truncate(e.getResponseBodyAsString(), 500),
                    e
            );
        } catch (FeishuDeliveryException e) {
            throw e;
        } catch (Exception e) {
            throw new FeishuDeliveryException("飞书推送异常: " + e.getMessage(), e);
        }
    }

    private static boolean isRetriable(FeishuDeliveryException e) {
        String m = e.getMessage();
        if (m == null) {
            return false;
        }
        return m.contains(" 429 ")
                || m.contains(" 502 ")
                || m.contains(" 503 ")
                || m.contains(" 504 ");
    }

    private static void sleepQuiet(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private String buildBody(String text) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("msg_type", "text");
            ObjectNode content = root.putObject("content");
            content.put("text", text);
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new FeishuDeliveryException("构造飞书请求体失败", e);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "\n...(truncated)";
    }
}
