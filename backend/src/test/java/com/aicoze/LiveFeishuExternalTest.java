package com.aicoze;

import com.aicoze.client.FeishuWebhookClient;
import com.aicoze.config.RetryProperties;
import com.aicoze.testsupport.LiveTestEnvironment;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

/**
 * 真实 POST 飞书机器人 Webhook。需设置：<br>
 * {@code AICOZE_LIVE_TEST=true} 与 {@code FEISHU_LIVE_WEBHOOK_URL=https://open.feishu.cn/...}<br>
 * 未设置时跳过。
 */
@Tag("live-external")
class LiveFeishuExternalTest {

    @Test
    void sendTextToConfiguredWebhook() {
        Assumptions.assumeTrue(
                LiveTestEnvironment.feishuLiveEnabled(),
                "跳过：设置 AICOZE_LIVE_TEST=true 且 FEISHU_LIVE_WEBHOOK_URL 后执行飞书联调"
        );

        String url = System.getenv("FEISHU_LIVE_WEBHOOK_URL").trim();
        RetryProperties retry = new RetryProperties();
        retry.setFeishuMaxAttempts(3);
        FeishuWebhookClient client = new FeishuWebhookClient(new RestTemplate(), new ObjectMapper(), retry);
        client.sendText(url, "AiCoze 自动化联调消息 " + Instant.now() + "（可忽略）");
    }
}
