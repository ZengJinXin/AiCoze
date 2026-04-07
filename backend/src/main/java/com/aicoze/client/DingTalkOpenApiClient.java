package com.aicoze.client;

import com.aicoze.config.RetryProperties;
import com.aicoze.exception.DingTalkDeliveryException;
import com.fasterxml.jackson.databind.JsonNode;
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
 * 钉钉开放平台：使用 robotCode + openConversationId 发送群消息（非 Webhook）。
 *
 * @see <a href="https://open.dingtalk.com/document/orgapp/robot-sends-a-group-message">机器人发送群聊消息</a>
 */
@Component
public class DingTalkOpenApiClient {

    private static final String SEND_URL = "https://api.dingtalk.com/v1.0/robot/groupMessages/send";
    private static final int MAX_MARKDOWN = 15_000;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final DingTalkOAuthService oauthService;
    private final RetryProperties retryProperties;

    public DingTalkOpenApiClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            DingTalkOAuthService oauthService,
            RetryProperties retryProperties
    ) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.oauthService = oauthService;
        this.retryProperties = retryProperties;
    }

    /**
     * 使用模板 sampleMarkdown 发送（简报为 Markdown 更合适）。
     */
    public void sendMarkdown(String robotCode, String openConversationId, String title, String markdownText) {
        if (robotCode == null || robotCode.trim().isEmpty()) {
            throw new DingTalkDeliveryException("robotCode 为空");
        }
        if (openConversationId == null || openConversationId.trim().isEmpty()) {
            throw new DingTalkDeliveryException("openConversationId 为空");
        }
        String t = truncate(title, 128);
        String md = truncate(markdownText, MAX_MARKDOWN);
        int max = retryProperties.getFeishuMaxAttempts();
        long backoff = retryProperties.getFeishuBackoffMs();
        DingTalkDeliveryException last = null;
        for (int attempt = 0; attempt < max; attempt++) {
            try {
                sendOnce(robotCode.trim(), openConversationId.trim(), t, md);
                return;
            } catch (DingTalkDeliveryException e) {
                last = e;
                if (isUnauthorized(e)) {
                    oauthService.invalidate();
                }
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

    private void sendOnce(String robotCode, String openConversationId, String title, String markdownText) {
        String token = oauthService.requireAccessToken();
        try {
            ObjectNode param = objectMapper.createObjectNode();
            param.put("title", title);
            param.put("text", markdownText);
            String msgParam = objectMapper.writeValueAsString(param);

            ObjectNode root = objectMapper.createObjectNode();
            root.put("robotCode", robotCode);
            root.put("openConversationId", openConversationId);
            root.put("msgKey", "sampleMarkdown");
            root.put("msgParam", msgParam);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-acs-dingtalk-access-token", token);
            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(root), headers);
            ResponseEntity<String> resp = restTemplate.exchange(SEND_URL, HttpMethod.POST, entity, String.class);
            if (!resp.getStatusCode().is2xxSuccessful()) {
                throw new DingTalkDeliveryException("钉钉发群消息 HTTP " + resp.getStatusCodeValue());
            }
            assertApiOk(resp.getBody(), objectMapper);
        } catch (HttpStatusCodeException e) {
            if (e.getRawStatusCode() == 401) {
                oauthService.invalidate();
            }
            throw new DingTalkDeliveryException(
                    "钉钉发群消息 HTTP " + e.getRawStatusCode() + ": " + truncate(e.getResponseBodyAsString(), 500),
                    e
            );
        } catch (DingTalkDeliveryException e) {
            throw e;
        } catch (Exception e) {
            throw new DingTalkDeliveryException("钉钉发群消息异常: " + e.getMessage(), e);
        }
    }

    private static void assertApiOk(String responseBody, ObjectMapper mapper) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return;
        }
        try {
            JsonNode n = mapper.readTree(responseBody);
            if (n.has("errcode") && n.get("errcode").asInt(0) != 0) {
                String msg = n.has("errmsg") ? n.get("errmsg").asText() : responseBody;
                throw new DingTalkDeliveryException("钉钉业务错误 errcode=" + n.get("errcode").asInt() + ": " + msg);
            }
            if (n.has("success") && n.get("success").isBoolean() && !n.get("success").asBoolean()) {
                String msg = n.has("message") ? n.get("message").asText() : responseBody;
                throw new DingTalkDeliveryException("钉钉 API 返回失败: " + msg);
            }
            JsonNode codeNode = n.get("code");
            if (codeNode != null && !codeNode.isNull()) {
                if (codeNode.isNumber()) {
                    int v = codeNode.asInt();
                    if (v != 0 && v != 200) {
                        String msg = n.has("message") ? n.get("message").asText() : responseBody;
                        throw new DingTalkDeliveryException("钉钉 API 错误 code=" + v + ": " + msg);
                    }
                } else if (codeNode.isTextual()) {
                    String cs = codeNode.asText().trim();
                    if (!cs.isEmpty()
                            && !"0".equals(cs)
                            && !"200".equals(cs)
                            && !"ok".equalsIgnoreCase(cs)) {
                        String msg = n.has("message") ? n.get("message").asText() : responseBody;
                        throw new DingTalkDeliveryException("钉钉 API 错误 code=" + cs + ": " + msg);
                    }
                }
            }
        } catch (DingTalkDeliveryException e) {
            throw e;
        } catch (Exception ignored) {
        }
    }

    private static boolean isUnauthorized(DingTalkDeliveryException e) {
        String m = e.getMessage();
        return m != null && m.contains(" 401 ");
    }

    private static boolean isRetriable(DingTalkDeliveryException e) {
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
