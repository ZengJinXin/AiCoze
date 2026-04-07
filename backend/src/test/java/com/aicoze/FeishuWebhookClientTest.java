package com.aicoze;

import com.aicoze.client.FeishuWebhookClient;
import com.aicoze.config.RetryProperties;
import com.aicoze.exception.FeishuDeliveryException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FeishuWebhookClientTest {

    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private FeishuWebhookClient client;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        RetryProperties retry = new RetryProperties();
        retry.setFeishuMaxAttempts(1);
        client = new FeishuWebhookClient(restTemplate, new ObjectMapper(), retry);
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void postsTextPayload() {
        String hook = "http://127.0.0.1:19998/hook";
        server.expect(requestTo(hook))
                .andRespond(withSuccess("{\"code\":0}", MediaType.APPLICATION_JSON));
        client.sendText(hook, "hello feishu");
    }

    @Test
    void throwsOnError() {
        String hook = "http://127.0.0.1:19998/bad";
        server.expect(requestTo(hook))
                .andRespond(withBadRequest());
        assertThrows(FeishuDeliveryException.class, () -> client.sendText(hook, "x"));
    }
}
