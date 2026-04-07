package com.aicoze;

import com.aicoze.testsupport.LiveTestEnvironment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实调用 DeepSeek OpenAI 兼容接口。需同时设置：<br>
 * {@code AICOZE_LIVE_TEST=true} 与 {@code DEEPSEEK_API_KEY=sk-...}<br>
 * 未设置时本用例会跳过（不会失败）。
 */
@Tag("live-external")
class LiveDeepseekExternalTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void chatCompletionsMinimalRoundTrip() throws Exception {
        Assumptions.assumeTrue(
                LiveTestEnvironment.deepseekLiveEnabled(),
                "跳过：设置 AICOZE_LIVE_TEST=true 且 DEEPSEEK_API_KEY 后执行外网联调"
        );

        String key = System.getenv("DEEPSEEK_API_KEY").trim();
        String base = System.getenv("DEEPSEEK_LIVE_BASE_URL");
        if (base == null || base.trim().isEmpty()) {
            base = "https://api.deepseek.com/v1";
        }
        base = base.trim().replaceAll("/+$", "");

        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", "deepseek-chat");
        root.put("temperature", 0.3);
        root.put("max_tokens", 32);
        ArrayNode messages = root.putArray("messages");
        ObjectNode user = messages.addObject();
        user.put("role", "user");
        user.put("content", "Reply with exactly: pong");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(key);
        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(root), headers);

        RestTemplate rt = new RestTemplate();
        ResponseEntity<String> resp = rt.exchange(
                base + "/chat/completions",
                HttpMethod.POST,
                entity,
                String.class
        );

        assertEquals(200, resp.getStatusCodeValue(), "HTTP 状态应为 200");
        assertNotNull(resp.getBody());
        JsonNode tree = objectMapper.readTree(resp.getBody());
        assertTrue(tree.has("choices"), "响应应含 choices");
        String content = tree.path("choices").path(0).path("message").path("content").asText("");
        assertTrue(content.toLowerCase().contains("pong") || content.length() > 0, "应返回模型文本");
    }
}
