package com.aicoze;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 黑盒：真实端口 + {@link TestRestTemplate}，不走 MockMvc；验证 HTTP 契约与 JSON 形态。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BlackBoxApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String base() {
        return "http://127.0.0.1:" + port;
    }

    @Test
    void healthIsUpBlackBox() {
        @SuppressWarnings("rawtypes")
        ResponseEntity<Map> response = restTemplate.getForEntity(
                base() + "/api/health",
                Map.class
        );
        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().get("status"));
    }

    @Test
    void agentsListOkBlackBox() {
        @SuppressWarnings("rawtypes")
        ResponseEntity<List> response = restTemplate.getForEntity(base() + "/api/agents", List.class);
        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
    }

    @Test
    void agentNotFoundAndPushPreviewNotFoundReturnJsonBodyBlackBox() {
        ResponseEntity<String> getAgent = restTemplate.getForEntity(
                base() + "/api/agents/999999",
                String.class
        );
        assertEquals(HttpStatus.NOT_FOUND, getAgent.getStatusCode());
        assertNotNull(getAgent.getBody());
        assertTrue(getAgent.getBody().contains("\"message\""));

        ResponseEntity<String> preview = restTemplate.getForEntity(
                base() + "/api/agents/999999/push-preview",
                String.class
        );
        assertEquals(HttpStatus.NOT_FOUND, preview.getStatusCode());
        assertNotNull(preview.getBody());
        assertTrue(preview.getBody().contains("\"message\""));
    }

    @Test
    void createAgentGetPushPreviewDeleteBlackBox() {
        String name = "bb-smoke-" + System.nanoTime();
        String json = "{\"name\":\"" + name + "\",\"systemPrompt\":\"x\",\"model\":\"deepseek-chat\","
                + "\"temperature\":0.5,\"enableThinking\":false,\"feishuTargets\":[]}";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(json, headers);
        @SuppressWarnings("rawtypes")
        ResponseEntity<Map> created = restTemplate.postForEntity(base() + "/api/agents", entity, Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        Object idObj = created.getBody().get("id");
        assertNotNull(idObj);
        long id = ((Number) idObj).longValue();

        try {
            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> preview = restTemplate.getForEntity(
                    base() + "/api/agents/" + id + "/push-preview",
                    Map.class
            );
            assertEquals(HttpStatus.OK, preview.getStatusCode());
            assertNotNull(preview.getBody());
            assertEquals(0, ((Number) preview.getBody().get("totalCount")).intValue());
            assertNotNull(preview.getBody().get("targets"));
        } finally {
            restTemplate.delete(base() + "/api/agents/" + id);
        }
    }
}
