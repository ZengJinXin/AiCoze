package com.aicoze.dto;

/** 自定义机器人 Webhook 自检（不写库） */
public class DingTalkWebhookTestRequest {

    private String webhookUrl;
    /** 加签密钥，与库中配置一致；可选，与 Webhook 联调时一并传入 */
    private String webhookSignSecret;

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public void setWebhookUrl(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public String getWebhookSignSecret() {
        return webhookSignSecret;
    }

    public void setWebhookSignSecret(String webhookSignSecret) {
        this.webhookSignSecret = webhookSignSecret;
    }
}
