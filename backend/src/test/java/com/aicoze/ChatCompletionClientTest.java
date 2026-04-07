package com.aicoze;

import com.aicoze.client.ChatCompletionClient;
import com.aicoze.config.LlmProperties;
import com.aicoze.config.RetryProperties;
import com.aicoze.exception.LlmApiException;
import com.aicoze.service.AppSettingsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChatCompletionClientTest {

    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private ChatCompletionClient client;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        LlmProperties props = new LlmProperties();
        props.setBaseUrl("http://127.0.0.1:19999/v1");
        props.setApiKey("sk-test");
        AppSettingsService appSettings = mock(AppSettingsService.class);
        when(appSettings.getDeepseekApiKeyForUse()).thenReturn(null);
        when(appSettings.getDeepseekBaseUrlForUse()).thenReturn(null);
        RetryProperties retry = new RetryProperties();
        retry.setLlmMaxAttempts(1);
        client = new ChatCompletionClient(restTemplate, props, appSettings, retry, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void parsesSuccess() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"hello\"}}],\"usage\":{\"total_tokens\":1}}";
        server.expect(requestTo("http://127.0.0.1:19999/v1/chat/completions"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        Map<String, String> m = new HashMap<String, String>();
        m.put("role", "user");
        m.put("content", "hi");
        List<Map<String, String>> messages = Collections.singletonList(m);

        ChatCompletionClient.ChatCompletionResult r = client.chatCompletion("deepseek-chat", 0.7, messages);
        assertEquals("hello", r.getContent());
    }

    @Test
    void throwsOnHttpError() {
        server.expect(requestTo("http://127.0.0.1:19999/v1/chat/completions"))
                .andRespond(withBadRequest().body("{\"error\":{\"message\":\"bad\"}}"));

        Map<String, String> m = new HashMap<String, String>();
        m.put("role", "user");
        m.put("content", "hi");
        List<Map<String, String>> messages = Collections.singletonList(m);

        assertThrows(LlmApiException.class, () ->
                client.chatCompletion("deepseek-chat", 0.7, messages));
    }
}
