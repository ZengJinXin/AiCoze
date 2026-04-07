package com.aicoze;

import com.aicoze.client.ChatCompletionClient;
import com.aicoze.client.DingTalkOpenApiClient;
import com.aicoze.client.DingTalkWebhookClient;
import com.aicoze.client.FeishuWebhookClient;
import com.aicoze.exception.FeishuDeliveryException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AgentApiIntegrationTest {

    private static final String EMPTY_FS = "\"feishuTargets\":[]";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ChatCompletionClient chatCompletionClient;

    @MockBean
    private FeishuWebhookClient feishuWebhookClient;

    @MockBean
    private DingTalkWebhookClient dingTalkWebhookClient;

    @MockBean
    private DingTalkOpenApiClient dingTalkOpenApiClient;

    @Test
    void listInitiallyEmpty() throws Exception {
        mockMvc.perform(get("/api/agents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createGetUpdateDeleteTry() throws Exception {
        String body = "{\"name\":\"t-agent-1\",\"systemPrompt\":\"你是测试助手\",\"model\":\"deepseek-chat\",\"temperature\":0.3,\"enableThinking\":false,"
                + EMPTY_FS + "}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("t-agent-1"))
                .andReturn().getResponse().getContentAsString();

        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/agents/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("t-agent-1"));

        mockMvc.perform(get("/api/agents/" + id + "/push-preview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.targets").isArray());

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        String put = "{\"name\":\"t-agent-1b\",\"systemPrompt\":\"更新\",\"model\":\"deepseek-chat\",\"temperature\":0.5,\"enableThinking\":true,"
                + EMPTY_FS + "}";
        mockMvc.perform(put("/api/agents/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(put))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("t-agent-1b"));

        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("mock-reply", null));

        mockMvc.perform(post("/api/agents/" + id + "/try")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userMessage\":\"hi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("mock-reply"))
                .andExpect(jsonPath("$.delivered").value(false))
                .andExpect(jsonPath("$.deliveredCount").value(0));

        mockMvc.perform(post("/api/agents/" + id + "/try")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userMessage\":\"hi\",\"deliverToFeishu\":true}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/agents/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/agents/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void getNotFound() throws Exception {
        mockMvc.perform(get("/api/agents/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
        mockMvc.perform(get("/api/agents/999999/push-preview"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void healthOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void newsDigestUsesMockLlm() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("mock-digest", null));

        String body = "{\"name\":\"t-news-1\",\"systemPrompt\":\"x\",\"newsKeyword\":\"大模型\",\"newsKeyword2\":\"信贷\"," + EMPTY_FS + "}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.digest").value("mock-digest"))
                .andExpect(jsonPath("$.delivered").value(false))
                .andExpect(jsonPath("$.deliveredCount").value(0))
                .andExpect(jsonPath("$.deliveryResults.length()").value(0));
    }

    @Test
    void newsDigestDeliversToFeishuWhenRequested() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-body", null));

        String hook = "https://open.feishu.cn/open-apis/bot/v2/hook/test-hook";
        String body = "{\"name\":\"t-feishu\",\"systemPrompt\":\"x\",\"feishuTargets\":["
                + "{\"displayName\":\"群A\",\"webhookUrl\":\"" + hook + "\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(true))
                .andExpect(jsonPath("$.deliveredCount").value(1));

        verify(feishuWebhookClient, times(1)).sendText(eq(hook), anyString());
    }

    @Test
    void newsDigestDeliversToDingTalkWhenRequested() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-ding", null));

        String hook = "https://oapi.dingtalk.com/robot/send?access_token=testtoken";
        String body = "{\"name\":\"t-ding\",\"systemPrompt\":\"x\",\"feishuTargets\":[],\"dingTalkTargets\":["
                + "{\"displayName\":\"钉群\",\"webhookUrl\":\"" + hook + "\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(true))
                .andExpect(jsonPath("$.deliveredCount").value(1))
                .andExpect(jsonPath("$.deliveryResults[0].channel").value("dingtalk"));

        verify(dingTalkWebhookClient, times(1)).sendText(eq(hook), isNull(), anyString());
        verify(feishuWebhookClient, times(0)).sendText(anyString(), anyString());
        verify(dingTalkOpenApiClient, times(0)).sendMarkdown(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void newsDigestDeliversViaDingTalkOpenApiWhenRobotCodeConfigured() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-open", null));

        String body = "{\"name\":\"t-ding-open\",\"systemPrompt\":\"x\",\"feishuTargets\":[],\"dingTalkTargets\":["
                + "{\"displayName\":\"开放群\",\"robotCode\":\"dingdna4g2ahonkoibcb\",\"openConversationId\":\"cidOpenTest123\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveredCount").value(1))
                .andExpect(jsonPath("$.deliveryResults[0].channel").value("dingtalk"));

        verify(dingTalkOpenApiClient, times(1)).sendMarkdown(
                eq("dingdna4g2ahonkoibcb"),
                eq("cidOpenTest123"),
                anyString(),
                anyString()
        );
        verify(dingTalkWebhookClient, times(0)).sendText(anyString(), any(), anyString());
    }

    @Test
    void newsDigestDeliversToMultipleWebhooks() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-multi", null));

        String h1 = "https://open.feishu.cn/open-apis/bot/v2/hook/aaa";
        String h2 = "https://open.feishu.cn/open-apis/bot/v2/hook/bbb";
        String body = "{\"name\":\"t-multi\",\"systemPrompt\":\"x\",\"feishuTargets\":["
                + "{\"displayName\":\"运营\",\"webhookUrl\":\"" + h1 + "\"},"
                + "{\"displayName\":\"信贷\",\"webhookUrl\":\"" + h2 + "\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveredCount").value(2));

        verify(feishuWebhookClient, times(1)).sendText(eq(h1), anyString());
        verify(feishuWebhookClient, times(1)).sendText(eq(h2), anyString());
    }

    @Test
    void newsDigestDeliversToGlobalWebhookFromSettings() throws Exception {
        String globalHook = "https://open.feishu.cn/open-apis/bot/v2/hook/global-only";
        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"globalFeishuTargets\":["
                                + "{\"displayName\":\"全员\",\"webhookUrl\":\"" + globalHook + "\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.globalFeishuTargets[0].webhookUrl").value(globalHook));

        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-global", null));

        String body = "{\"name\":\"t-global-hook\",\"systemPrompt\":\"x\"," + EMPTY_FS + "}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveredCount").value(1));

        verify(feishuWebhookClient, times(1)).sendText(eq(globalHook), anyString());
    }

    @Test
    void newsDigestDeliversGlobalAndAgentWebhooksTogether() throws Exception {
        String globalHook = "https://open.feishu.cn/open-apis/bot/v2/hook/merge-global";
        String agentHook = "https://open.feishu.cn/open-apis/bot/v2/hook/merge-agent";
        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"globalFeishuTargets\":["
                                + "{\"displayName\":\"全局\",\"webhookUrl\":\"" + globalHook + "\"}]}"))
                .andExpect(status().isOk());

        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-merge", null));

        String body = "{\"name\":\"t-merge-fs\",\"systemPrompt\":\"x\",\"feishuTargets\":["
                + "{\"displayName\":\"智能体群\",\"webhookUrl\":\"" + agentHook + "\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveredCount").value(2));

        verify(feishuWebhookClient, times(1)).sendText(eq(globalHook), anyString());
        verify(feishuWebhookClient, times(1)).sendText(eq(agentHook), anyString());
    }

    @Test
    void newsDigestPartialFeishuDeliveryReturnsPerTargetResults() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-partial", null));

        String hBad = "https://open.feishu.cn/open-apis/bot/v2/hook/partial-bad";
        String hGood = "https://open.feishu.cn/open-apis/bot/v2/hook/partial-good";
        String body = "{\"name\":\"t-partial-fs\",\"systemPrompt\":\"x\",\"feishuTargets\":["
                + "{\"displayName\":\"失败群\",\"webhookUrl\":\"" + hBad + "\"},"
                + "{\"displayName\":\"成功群\",\"webhookUrl\":\"" + hGood + "\"}]}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        doThrow(new FeishuDeliveryException("飞书 HTTP 500: err")).when(feishuWebhookClient).sendText(eq(hBad), anyString());
        doNothing().when(feishuWebhookClient).sendText(eq(hGood), anyString());

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliverToFeishu\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.digest").value("digest-partial"))
                .andExpect(jsonPath("$.deliveredCount").value(1))
                .andExpect(jsonPath("$.deliveryResults.length()").value(2))
                .andExpect(jsonPath("$.deliveryResults[0].success").value(false))
                .andExpect(jsonPath("$.deliveryResults[1].success").value(true));
    }

    @Test
    void newsDigestWritesJobExecutionLog() throws Exception {
        when(chatCompletionClient.chatCompletion(anyString(), anyDouble(), anyList()))
                .thenReturn(new ChatCompletionClient.ChatCompletionResult("digest-joblog", null));

        String body = "{\"name\":\"t-joblog\",\"systemPrompt\":\"x\"," + EMPTY_FS + "}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/agents/" + id + "/news-digest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/job-logs?agentId=" + id + "&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].agentId").value((int) id))
                .andExpect(jsonPath("$.content[0].jobType").value("NEWS_DIGEST"))
                .andExpect(jsonPath("$.content[0].status").value("SUCCESS"));
    }

    @Test
    void createAgentWritesAuditLog() throws Exception {
        String body = "{\"name\":\"t-audit-agent\",\"systemPrompt\":\"x\",\"model\":\"deepseek-chat\",\"temperature\":0.3,\"enableThinking\":false,"
                + EMPTY_FS + "}";
        String created = mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(created).get("id").asText();

        MvcResult res = mockMvc.perform(get("/api/audit-logs?page=0&size=50"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        boolean found = false;
        for (JsonNode row : root.path("content")) {
            if ("AGENT_CREATE".equals(row.path("action").asText())
                    && "Agent".equals(row.path("resourceType").asText())
                    && agentId.equals(row.path("resourceId").asText())) {
                found = true;
                break;
            }
        }
        assertTrue(found, "审计表中应有本次创建的 AGENT_CREATE 记录");
    }
}
