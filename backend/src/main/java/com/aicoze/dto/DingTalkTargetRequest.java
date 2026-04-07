package com.aicoze.dto;

import javax.validation.constraints.Size;

/**
 * 钉钉目标：二选一 —— 填 Webhook URL，或填 robotCode + openConversationId（需配置企业应用凭证）。
 */
public class DingTalkTargetRequest {

    @Size(max = 128)
    private String displayName;

    @Size(max = 512)
    private String webhookUrl;

    /** 加签密钥 SEC…；不传则同 URL 下保留库中旧值；与 clearWebhookSignSecret 互斥 */
    @Size(max = 512)
    private String webhookSignSecret;

    /** 机器人「关键词」安全模式：须出现在 Webhook 正文中的词之一 */
    @Size(max = 128)
    private String webhookSecurityKeyword;

    private Boolean clearWebhookSignSecret;

    @Size(max = 64)
    private String robotCode;

    @Size(max = 512)
    private String openConversationId;

    private Boolean enabled;

    private Integer sortOrder;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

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

    public String getWebhookSecurityKeyword() {
        return webhookSecurityKeyword;
    }

    public void setWebhookSecurityKeyword(String webhookSecurityKeyword) {
        this.webhookSecurityKeyword = webhookSecurityKeyword;
    }

    public Boolean getClearWebhookSignSecret() {
        return clearWebhookSignSecret;
    }

    public void setClearWebhookSignSecret(Boolean clearWebhookSignSecret) {
        this.clearWebhookSignSecret = clearWebhookSignSecret;
    }

    public String getRobotCode() {
        return robotCode;
    }

    public void setRobotCode(String robotCode) {
        this.robotCode = robotCode;
    }

    public String getOpenConversationId() {
        return openConversationId;
    }

    public void setOpenConversationId(String openConversationId) {
        this.openConversationId = openConversationId;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
