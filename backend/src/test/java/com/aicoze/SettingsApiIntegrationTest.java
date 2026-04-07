package com.aicoze;

import com.aicoze.client.ChatCompletionClient;
import com.aicoze.client.DingTalkOpenApiClient;
import com.aicoze.client.DingTalkWebhookClient;
import com.aicoze.client.FeishuWebhookClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SettingsApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatCompletionClient chatCompletionClient;

    @MockBean
    private FeishuWebhookClient feishuWebhookClient;

    @MockBean
    private DingTalkWebhookClient dingTalkWebhookClient;

    @MockBean
    private DingTalkOpenApiClient dingTalkOpenApiClient;

    @Test
    void getSettingsReturnsShape() throws Exception {
        mockMvc.perform(get("/api/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deepseekBaseUrl").exists())
                .andExpect(jsonPath("$.defaultModel").exists())
                .andExpect(jsonPath("$.deepseekApiKeyConfigured").exists())
                .andExpect(jsonPath("$.globalFeishuTargets").isArray())
                .andExpect(jsonPath("$.globalDingTalkTargets").isArray())
                .andExpect(jsonPath("$.dingTalkOpenApiConfigured").exists());
    }

    @Test
    void putSettingsUpdatesDefaultModelAndKeepsGlobalWhenFieldOmitted() throws Exception {
        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"globalFeishuTargets\":["
                                + "{\"displayName\":\"全员\",\"webhookUrl\":\"https://open.feishu.cn/open-apis/bot/v2/hook/persist-test\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.globalFeishuTargets[0].webhookUrl")
                        .value("https://open.feishu.cn/open-apis/bot/v2/hook/persist-test"));

        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"defaultModel\":\"deepseek-reasoner\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultModel").value("deepseek-reasoner"))
                .andExpect(jsonPath("$.globalFeishuTargets[0].webhookUrl")
                        .value("https://open.feishu.cn/open-apis/bot/v2/hook/persist-test"));
    }

    @Test
    void putSettingsEmptyGlobalArrayClearsWebhooks() throws Exception {
        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"globalFeishuTargets\":["
                                + "{\"webhookUrl\":\"https://open.feishu.cn/open-apis/bot/v2/hook/to-clear\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.globalFeishuTargets.length()").value(1));

        mockMvc.perform(put("/api/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"updateDeepseekApiKey\":false,\"globalFeishuTargets\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.globalFeishuTargets.length()").value(0));
    }

    @Test
    void dingTalkTestInvokesOpenApiClient() throws Exception {
        mockMvc.perform(post("/api/settings/dingtalk-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"robotCode\":\"dingx\",\"openConversationId\":\"cidy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.message").exists());

        verify(dingTalkOpenApiClient).sendMarkdown(eq("dingx"), eq("cidy"), anyString(), anyString());
    }

    @Test
    void dingTalkTestRejectsMissingIds() throws Exception {
        mockMvc.perform(post("/api/settings/dingtalk-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"robotCode\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dingTalkWebhookTestInvokesWebhookClient() throws Exception {
        String hook = "https://oapi.dingtalk.com/robot/send?access_token=testtok";
        mockMvc.perform(post("/api/settings/dingtalk-webhook-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"webhookUrl\":\"" + hook + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        verify(dingTalkWebhookClient, times(1)).sendText(eq(hook), isNull(), anyString());
    }
}
