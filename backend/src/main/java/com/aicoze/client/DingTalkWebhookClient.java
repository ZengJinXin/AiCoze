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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 钉钉自定义机器人 Webhook（文本），文档：https://open.dingtalk.com/document/orgapp/custom-bot-creation-and-installation
 * 重试策略与飞书共用 {@link RetryProperties} 中的 feishu 配置项。
 * 加签说明：https://open.dingtalk.com/document/orgapp/customize-robot-security-settings
 */
@Component
public class DingTalkWebhookClient {

    private static final int MAX_TEXT = 19_000;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RetryProperties retryProperties;

    public DingTalkWebhookClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            RetryProperties retryProperties
    ) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.retryProperties = retryProperties;
    }

    public void sendText(String webhookUrl, String text) {
        sendText(webhookUrl, null, text);
    }

    /**
     * 自定义机器人「关键词」安全：若配置了 keyword 且正文尚未包含，在文首插入一行。
     */
    public static String ensureSecurityKeywordInText(String text, String perTargetKeyword, String globalKeyword) {
        String kw = trimToNullStatic(perTargetKeyword);
        if (kw == null) {
            kw = trimToNullStatic(globalKeyword);
        }
        if (kw == null) {
            return text;
        }
        String t = text == null ? "" : text;
        if (t.contains(kw)) {
            return t;
        }
        return kw + "\n\n" + t;
    }

    private static String trimToNullStatic(String s) {
        if (s == null) {
            return null;
        }
        String x = s.trim();
        return x.isEmpty() ? null : x;
    }

    /**
     * 发送文本。{@code webhookSignSecret} 非空时按钉钉「加签」规则生成 timestamp、sign 并拼入请求 URL。
     *
     * @param webhookSignSecret 机器人安全设置中的 SEC… 密钥，须与「加签」方式一致；勿多空格或隐藏字符
     */
    public void sendText(String webhookUrl, String webhookSignSecret, String text) {
        if (webhookUrl == null || webhookUrl.trim().isEmpty()) {
            throw new DingTalkDeliveryException("钉钉 Webhook 为空");
        }
        String trimmedSecret = normalizeDingTalkSignSecret(webhookSignSecret);
        String body = buildBody(truncate(text, MAX_TEXT));
        int max = retryProperties.getFeishuMaxAttempts();
        long backoff = retryProperties.getFeishuBackoffMs();
        DingTalkDeliveryException last = null;
        for (int attempt = 0; attempt < max; attempt++) {
            try {
                String url = trimmedSecret != null && !trimmedSecret.isEmpty()
                        ? buildSignedWebhookUrl(webhookUrl.trim(), trimmedSecret)
                        : webhookUrl.trim();
                sendOnce(url, body);
                return;
            } catch (DingTalkDeliveryException e) {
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

    /**
     * stringToSign = timestamp + "\n" + secret，HmacSHA256 → Base64 → {@link URLEncoder#encode}（UTF-8），
     * 再与 timestamp 一并拼入请求 URL。钉钉对 sign 的编码与 Spring 默认 query 编码存在差异，sign 必须单独按文档做 URLEncode。
     *
     * @see <a href="https://open.dingtalk.com/document/orgapp/customize-robot-security-settings">自定义机器人安全设置</a>
     */
    public static String buildSignedWebhookUrl(String webhookUrl, String secret) {
        String s = normalizeDingTalkSignSecret(secret);
        if (s == null || s.isEmpty()) {
            return webhookUrl.trim();
        }
        try {
            long ts = System.currentTimeMillis();
            String stringToSign = ts + "\n" + s;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(s.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signBytes = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String sign = Base64.getEncoder().encodeToString(signBytes);
            String encodedSign = URLEncoder.encode(sign, StandardCharsets.UTF_8.name());

            UriComponents parsed = UriComponentsBuilder.fromUriString(webhookUrl.trim()).build();
            LinkedMultiValueMap<String, String> q = new LinkedMultiValueMap<String, String>();
            for (Map.Entry<String, List<String>> e : parsed.getQueryParams().entrySet()) {
                if ("timestamp".equalsIgnoreCase(e.getKey()) || "sign".equalsIgnoreCase(e.getKey())) {
                    continue;
                }
                for (String v : e.getValue()) {
                    q.add(e.getKey(), v);
                }
            }
            UriComponentsBuilder out = UriComponentsBuilder.newInstance()
                    .scheme(parsed.getScheme())
                    .host(parsed.getHost())
                    .port(parsed.getPort())
                    .path(parsed.getPath())
                    .queryParams(q)
                    .queryParam("timestamp", String.valueOf(ts));
            String beforeSign = out.encode(StandardCharsets.UTF_8).build().toUriString();
            return beforeSign + "&sign=" + encodedSign;
        } catch (Exception e) {
            throw new DingTalkDeliveryException("钉钉 Webhook 加签失败: " + e.getMessage(), e);
        }
    }

    /** 去 BOM、首尾空白；复制密钥时易带入不可见字符导致验签失败 */
    public static String normalizeDingTalkSignSecret(String secret) {
        if (secret == null) {
            return null;
        }
        String t = secret.replace("\uFEFF", "").trim();
        return t.isEmpty() ? null : t;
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
                throw new DingTalkDeliveryException("钉钉 HTTP " + resp.getStatusCodeValue());
            }
            assertDingTalkBusinessOk(resp.getBody());
        } catch (HttpStatusCodeException e) {
            throw new DingTalkDeliveryException(
                    "钉钉 HTTP " + e.getRawStatusCode() + ": " + truncate(e.getResponseBodyAsString(), 500),
                    e
            );
        } catch (DingTalkDeliveryException e) {
            throw e;
        } catch (Exception e) {
            throw new DingTalkDeliveryException("钉钉推送异常: " + e.getMessage(), e);
        }
    }

    private void assertDingTalkBusinessOk(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return;
        }
        try {
            JsonNode n = objectMapper.readTree(responseBody);
            if (n.has("errcode") && n.get("errcode").asInt() != 0) {
                String msg = n.has("errmsg") ? n.get("errmsg").asText() : responseBody;
                throw new DingTalkDeliveryException("钉钉业务错误 errcode=" + n.get("errcode").asInt() + ": " + msg);
            }
        } catch (DingTalkDeliveryException e) {
            throw e;
        } catch (Exception e) {
            // 非 JSON 响应时仅依赖 HTTP 状态
        }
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

    private String buildBody(String text) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("msgtype", "text");
            ObjectNode textNode = root.putObject("text");
            textNode.put("content", text);
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new DingTalkDeliveryException("构造钉钉请求体失败", e);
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
