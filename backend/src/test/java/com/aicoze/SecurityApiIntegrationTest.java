package com.aicoze;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * US-SEC-01：开启 aicoze.security 后须 API Key。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestPropertySource(
        properties = {
                "aicoze.security.enabled=true",
                "aicoze.security.api-key=integration-test-secret",
        }
)
class SecurityApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthPermittedWithoutKey() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void agentsForbiddenWithoutKey() throws Exception {
        mockMvc.perform(get("/api/agents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void agentsOkWithHeaderKey() throws Exception {
        mockMvc.perform(get("/api/agents").header("X-Api-Key", "integration-test-secret"))
                .andExpect(status().isOk());
    }

    @Test
    void agentsOkWithBearerToken() throws Exception {
        mockMvc.perform(
                        get("/api/agents")
                                .header("Authorization", "Bearer integration-test-secret")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk());
    }
}
