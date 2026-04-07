package com.aicoze.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/**
 * 钉钉推送目标：旧版 Webhook，或开放平台 robotCode + openConversationId。
 */
@Entity
@Table(name = "agent_dingtalk_target")
public class AgentDingTalkTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private AgentConfig agent;

    @Column(name = "display_name", length = 128)
    private String displayName;

    @Column(name = "webhook_url", length = 512)
    private String webhookUrl;

    @Column(name = "webhook_sign_secret", length = 512)
    private String webhookSignSecret;

    /** 自定义机器人「关键词」安全设置时，须在正文中包含的词之一；仅 Webhook 模式使用 */
    @Column(name = "webhook_security_keyword", length = 128)
    private String webhookSecurityKeyword;

    @Column(name = "robot_code", length = 64)
    private String robotCode;

    @Column(name = "open_conversation_id", length = 512)
    private String openConversationId;

    @Column(nullable = false)
    private Boolean enabled = Boolean.TRUE;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AgentConfig getAgent() {
        return agent;
    }

    public void setAgent(AgentConfig agent) {
        this.agent = agent;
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
