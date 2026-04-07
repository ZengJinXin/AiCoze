package com.aicoze.client;

import com.aicoze.config.LlmProperties;
import com.aicoze.config.RetryProperties;
import com.aicoze.service.AppSettingsService;
import com.aicoze.exception.LlmApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容 Chat Completions（DeepSeek 官方），文档：https://api-docs.deepseek.com/zh-cn/
 */
@Component
public class ChatCompletionClient {

    private final RestTemplate restTemplate;
    private final LlmProperties properties;
    private final AppSettingsService appSettingsService;
    private final RetryProperties retryProperties;
    private final ObjectMapper objectMapper;

    public ChatCompletionClient(
            RestTemplate restTemplate,
            LlmProperties properties,
            AppSettingsService appSettingsService,
            RetryProperties retryProperties,
            ObjectMapper objectMapper
    ) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.appSettingsService = appSettingsService;
        this.retryProperties = retryProperties;
        this.objectMapper = objectMapper;
    }

    public ChatCompletionResult chatCompletion(
            String model,
            double temperature,
            List<Map<String, String>> messages
    ) {
        String key = firstNonBlank(appSettingsService.getDeepseekApiKeyForUse(), properties.getApiKey());
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalStateException(
                    "未配置 DeepSeek API Key：请在「系统配置」页保存到数据库，或设置环境变量 DEEPSEEK_API_KEY"
            );
        }

        String baseRaw = firstNonBlank(appSettingsService.getDeepseekBaseUrlForUse(), properties.getBaseUrl());
        String base =
                baseRaw != null && !baseRaw.trim().isEmpty()
                        ? baseRaw.trim().replaceAll("/+$", "")
                        : "https://api.deepseek.com/v1";
        String url = base + "/chat/completions";

        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("temperature", temperature);
        body.put("stream", false);
        ArrayNode arr = body.putArray("messages");
        for (Map<String, String> m : messages) {
            ObjectNode one = arr.addObject();
            one.put("role", m.get("role"));
            one.put("content", m.get("content"));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(key.trim());

        String rawJson;
        int max = retryProperties.getLlmMaxAttempts();
        long backoff = retryProperties.getLlmBackoffMs();
        HttpStatusCodeException lastHttp = null;
        try {
            HttpEntity<String> entity = new HttpEntity<>(body.toString(), headers);
            rawJson = null;
            for (int attempt = 0; attempt < max; attempt++) {
                try {
                    ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
                    rawJson = response.getBody();
                    lastHttp = null;
                    break;
                } catch (HttpStatusCodeException e) {
                    lastHttp = e;
                    int code = e.getRawStatusCode();
                    if (isRetriableLlm(code) && attempt < max - 1) {
                        sleepQuiet(backoff * (attempt + 1));
                        continue;
                    }
                    String hint = truncate(e.getResponseBodyAsString(), 2000);
                    throw new LlmApiException("DeepSeek HTTP " + code + ": " + hint, e);
                }
            }
            if (rawJson == null && lastHttp != null) {
                String hint = truncate(lastHttp.getResponseBodyAsString(), 2000);
                throw new LlmApiException("DeepSeek HTTP " + lastHttp.getRawStatusCode() + ": " + hint, lastHttp);
            }
        } catch (LlmApiException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmApiException("DeepSeek 调用异常: " + e.getMessage(), e);
        }

        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.size() == 0) {
                throw new LlmApiException("DeepSeek 响应缺少 choices: " + truncate(rawJson, 500));
            }
            JsonNode message = choices.get(0).get("message");
            if (message == null) {
                throw new LlmApiException("DeepSeek 响应缺少 message: " + truncate(rawJson, 500));
            }
            JsonNode contentNode = message.get("content");
            String content = contentNode == null || contentNode.isNull() ? "" : contentNode.asText("");
            JsonNode usage = root.get("usage");
            return new ChatCompletionResult(content, usage);
        } catch (LlmApiException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmApiException("解析 DeepSeek 响应失败", e);
        }
    }

    private static boolean isRetriableLlm(int code) {
        return code == 429 || code == 502 || code == 503 || code == 504;
    }

    private static void sleepQuiet(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.trim().isEmpty()) {
            return a.trim();
        }
        if (b != null && !b.trim().isEmpty()) {
            return b.trim();
        }
        return null;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "...";
    }

    public static final class ChatCompletionResult {
        private final String content;
        private final JsonNode usage;

        public ChatCompletionResult(String content, JsonNode usage) {
            this.content = content;
            this.usage = usage;
        }

        public String getContent() {
            return content;
        }

        public JsonNode getUsage() {
            return usage;
        }
    }
}
