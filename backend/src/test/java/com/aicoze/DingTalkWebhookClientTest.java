package com.aicoze;

import com.aicoze.client.DingTalkWebhookClient;
import com.aicoze.config.RetryProperties;
import com.aicoze.exception.DingTalkDeliveryException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DingTalkWebhookClientTest {

    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private DingTalkWebhookClient client;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        RetryProperties retry = new RetryProperties();
        retry.setFeishuMaxAttempts(1);
        client = new DingTalkWebhookClient(restTemplate, new ObjectMapper(), retry);
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void postsTextPayloadWhenErrcodeZero() {
        String hook = "http://127.0.0.1:19997/robot/send?access_token=x";
        server.expect(requestTo(hook))
                .andRespond(withSuccess("{\"errcode\":0,\"errmsg\":\"ok\"}", MediaType.APPLICATION_JSON));
        client.sendText(hook, "hello ding");
    }

    @Test
    void buildSignedWebhookUrlAppendsTimestampAndSign() {
        String out = DingTalkWebhookClient.buildSignedWebhookUrl(
                "https://oapi.dingtalk.com/robot/send?access_token=abc", "SECtestsecret");
        assertTrue(out.contains("access_token=abc"));
        assertTrue(out.contains("timestamp="));
        assertTrue(out.contains("sign="));
        int i = out.indexOf("sign=");
        assertTrue(i > 0);
        String rest = out.substring(i + "sign=".length());
        int amp = rest.indexOf('&');
        String signVal = amp < 0 ? rest : rest.substring(0, amp);
        assertFalse(signVal.contains("+"), "sign 须 URLEncode，Base64 中的 + 应为 %2B");
    }

    @Test
    void normalizeStripsBomAndTrim() {
        assertEquals("SECx", DingTalkWebhookClient.normalizeDingTalkSignSecret("\uFEFF SECx \t"));
        assertEquals(null, DingTalkWebhookClient.normalizeDingTalkSignSecret("  "));
    }

    @Test
    void ensureSecurityKeywordPrependsWhenAbsent() {
        assertEquals("告警\n\nhi", DingTalkWebhookClient.ensureSecurityKeywordInText("hi", "告警", null));
        assertEquals("hi 告警", DingTalkWebhookClient.ensureSecurityKeywordInText("hi 告警", "告警", null));
        assertEquals("body", DingTalkWebhookClient.ensureSecurityKeywordInText("body", null, null));
        assertEquals("全局\n\nx", DingTalkWebhookClient.ensureSecurityKeywordInText("x", null, "全局"));
    }

    @Test
    void throwsOnBusinessError() {
        String hook = "http://127.0.0.1:19997/bad";
        server.expect(requestTo(hook))
                .andRespond(withSuccess("{\"errcode\":310000,\"errmsg\":\"invalid\"}", MediaType.APPLICATION_JSON));
        assertThrows(DingTalkDeliveryException.class, () -> client.sendText(hook, "x"));
    }
}
