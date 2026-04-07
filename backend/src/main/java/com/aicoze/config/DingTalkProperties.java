package com.aicoze.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 钉钉开放平台「企业内部应用」凭证，用于通过 {@code robotCode} + {@code openConversationId} 发群消息。
 * 与旧版自定义机器人 Webhook（oapi.dingtalk.com/robot/send）互不冲突。
 *
 * @see <a href="https://open.dingtalk.com/document/development/obtain-the-access-token-of-an-internal-app">获取 accessToken</a>
 */
@ConfigurationProperties(prefix = "aicoze.dingtalk")
public class DingTalkProperties {

    /** 应用 Client ID（原 AppKey） */
    private String appKey = "";

    /** 应用 Client Secret（原 AppSecret） */
    private String appSecret = "";

    /**
     * 自定义机器人若启用「关键词」安全设置，正文须包含其一；未在每条目标上单独配置时使用此默认值（可配环境变量）。
     * 留空则不在发送前自动拼接（此时请确保机器人关键词已出现在模板前缀中，如 AiCoze）。
     */
    private String webhookSecurityKeyword = "";

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey == null ? "" : appKey;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret == null ? "" : appSecret;
    }

    public boolean hasAppCredentials() {
        return appKey != null && !appKey.trim().isEmpty()
                && appSecret != null && !appSecret.trim().isEmpty();
    }

    public String getWebhookSecurityKeyword() {
        return webhookSecurityKeyword == null ? "" : webhookSecurityKeyword;
    }

    public void setWebhookSecurityKeyword(String webhookSecurityKeyword) {
        this.webhookSecurityKeyword = webhookSecurityKeyword == null ? "" : webhookSecurityKeyword;
    }

    /** @return 非空 trimmed，否则 null */
    public String resolvedWebhookSecurityKeyword() {
        if (webhookSecurityKeyword == null) {
            return null;
        }
        String t = webhookSecurityKeyword.trim();
        return t.isEmpty() ? null : t;
    }
}
