package com.aicoze.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 钉钉推送目标：支持旧版 Webhook，或开放平台 robotCode + 群 openConversationId。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DingTalkTargetDto {

    private Long id;
    private String displayName;
    /** 旧版自定义机器人 Webhook（oapi.dingtalk.com/robot/send?access_token=...） */
    private String webhookUrl;
    private boolean webhookSignSecretConfigured;
    private String webhookSignSecretHint;
    /** Webhook 关键词安全模式：须在正文中包含的词（与机器人后台配置一致） */
    private String webhookSecurityKeyword;
    /** 开放平台机器人编码（开发者后台可见） */
    private String robotCode;
    /** 目标群的会话 ID，需将机器人安装到该群后取得 */
    private String openConversationId;
    private Boolean enabled;
    private Integer sortOrder;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public boolean isWebhookSignSecretConfigured() {
        return webhookSignSecretConfigured;
    }

    public void setWebhookSignSecretConfigured(boolean webhookSignSecretConfigured) {
        this.webhookSignSecretConfigured = webhookSignSecretConfigured;
    }

    public String getWebhookSignSecretHint() {
        return webhookSignSecretHint;
    }

    public void setWebhookSignSecretHint(String webhookSignSecretHint) {
        this.webhookSignSecretHint = webhookSignSecretHint;
    }

    public String getWebhookSecurityKeyword() {
        return webhookSecurityKeyword;
    }

    public void setWebhookSecurityKeyword(String webhookSecurityKeyword) {
        this.webhookSecurityKeyword = webhookSecurityKeyword;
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
