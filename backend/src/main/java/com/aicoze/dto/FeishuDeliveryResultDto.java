package com.aicoze.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * US-OBS-01：单次 IM 推送结果（飞书 / 钉钉）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FeishuDeliveryResultDto {

    /** feishu 或 dingtalk */
    private String channel;
    private String targetLabel;
    private String webhookUrlMasked;
    private boolean success;
    private String message;

    public String getTargetLabel() {
        return targetLabel;
    }

    public void setTargetLabel(String targetLabel) {
        this.targetLabel = targetLabel;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getWebhookUrlMasked() {
        return webhookUrlMasked;
    }

    public void setWebhookUrlMasked(String webhookUrlMasked) {
        this.webhookUrlMasked = webhookUrlMasked;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
